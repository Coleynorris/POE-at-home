package Exile.audio;

// A plain Vorbis I audio decoder (the Xiph specification, floor 1, residues 0-2), for the music
// extraction (S02): FMOD's FSB5 banks hold bare Vorbis packets, and Java has no Vorbis decoder.
// It is given the channels, rate and block sizes (FMOD leaves the identification header out), the
// setup header, then each audio packet; it returns the samples each packet completes.
public final class VorbisDecoder {
    private final int channels;
    private final int[] blockSizes;
    private Codebook[] codebooks;
    private Floor[] floors;
    private Residue[] residues;
    private Mapping[] mappings;
    private Mode[] modes;
    // The previous block, windowed, per channel, its size and its right window's start.
    private float[][] previous;
    private int previousSize;
    private int previousRightStart;
    private final java.util.Map<Integer, Fft> ffts = new java.util.HashMap<>();
    // Whether the last packet's data ended in its last byte (a wrong setup header reads past the
    // end or leaves bytes unread).
    private boolean lastPacketFit;
    private static final float[] INVERSE_DB = new float[256];

    static {
        // floor1_inverse_dB_table of the specification: 256 steps from 1.0649863e-07 to 1.0.
        double first = 1.0649863e-07;
        for (int i = 0; i < 256; i++) {
            INVERSE_DB[i] = (float) (first * Math.pow(1 / first, i / 255.0));
        }
    }

    public VorbisDecoder(int channels, int shortBlock, int longBlock, byte[] setup) {
        this.channels = channels;
        this.blockSizes = new int[]{shortBlock, longBlock};
        readSetup(new Bits(setup, 0, setup.length));
    }

    // Bits read least significant first, as Vorbis packs them.
    static final class Bits {
        private final byte[] data;
        private final int end;
        private long position;

        Bits(byte[] data, int offset, int length) {
            this.data = data;
            this.position = (long) offset * 8;
            this.end = offset + length;
        }

        int read(int count) {
            int value = 0;
            for (int i = 0; i < count; i++) {
                value |= readBit() << i;
            }
            return value;
        }

        int readBit() {
            int index = (int) (position >> 3);
            if (index >= end) {
                throw new EndOfPacket();
            }
            int bit = (data[index] >> (int) (position & 7)) & 1;
            position++;
            return bit;
        }

        long read32() {
            return (read(16) & 0xFFFFL) | ((long) (read(16) & 0xFFFF) << 16);
        }

        long bitsLeft() {
            return (long) end * 8 - position;
        }

        // Bytes taken so far (rounded up).
        int bytesUsed(int offset) {
            return (int) ((position + 7) / 8) - offset;
        }
    }

    // A packet ended before all it announced was read: the specification says to treat the rest as zero.
    static final class EndOfPacket extends RuntimeException {
        EndOfPacket() {
            super(null, null, false, false);
        }
    }

    static int ilog(long value) {
        int bits = 0;
        while (value > 0) {
            bits++;
            value >>>= 1;
        }
        return bits;
    }

    // --- setup ------------------------------------------------------------------------------------

    private void readSetup(Bits bits) {
        if (bits.read(8) != 5) {
            throw new IllegalArgumentException("not a Vorbis setup header");
        }
        for (char c : "vorbis".toCharArray()) {
            if (bits.read(8) != c) {
                throw new IllegalArgumentException("not a Vorbis setup header");
            }
        }
        readSetupBody(bits);
    }

    // The setup header after its "\x05vorbis" start (FMOD keeps its headers without it).
    private void readSetupBody(Bits bits) {
        codebooks = new Codebook[bits.read(8) + 1];
        for (int i = 0; i < codebooks.length; i++) {
            codebooks[i] = new Codebook(bits);
        }
        int times = bits.read(6) + 1;
        for (int i = 0; i < times; i++) {
            if (bits.read(16) != 0) {
                throw new IllegalArgumentException("bad time domain value");
            }
        }
        floors = new Floor[bits.read(6) + 1];
        for (int i = 0; i < floors.length; i++) {
            int type = bits.read(16);
            if (type != 1) {
                throw new IllegalArgumentException("floor type " + type + " is not supported");
            }
            floors[i] = new Floor(bits);
        }
        residues = new Residue[bits.read(6) + 1];
        for (int i = 0; i < residues.length; i++) {
            residues[i] = new Residue(bits);
        }
        mappings = new Mapping[bits.read(6) + 1];
        for (int i = 0; i < mappings.length; i++) {
            mappings[i] = new Mapping(bits);
        }
        modes = new Mode[bits.read(6) + 1];
        for (int i = 0; i < modes.length; i++) {
            Mode mode = new Mode();
            mode.blockFlag = bits.read(1);
            bits.read(16);
            bits.read(16);
            mode.mapping = bits.read(8);
            modes[i] = mode;
        }
        if (bits.read(1) != 1) {
            throw new IllegalArgumentException("setup header framing bit missing");
        }
    }

    // Bytes the setup header takes (to find where it ends inside a larger file); withStart: it begins
    // with "\x05vorbis", else straight with its codebook count.
    public static int setupLength(byte[] data, int offset, int channels, boolean withStart) {
        Bits bits = new Bits(data, offset, Math.min(data.length - offset, 1 << 20));
        new VorbisDecoder(channels, bits, withStart);
        return bits.bytesUsed(offset);
    }

    private VorbisDecoder(int channels, Bits bits, boolean withStart) {
        this.channels = channels;
        this.blockSizes = new int[]{256, 2048};
        if (withStart) {
            readSetup(bits);
        } else {
            readSetupBody(bits);
        }
    }

    // Each residue's type and range of coded values ("type 2 0-240"), for the log.
    public String residueRanges() {
        StringBuilder text = new StringBuilder();
        for (Residue residue : residues) {
            text.append(text.length() == 0 ? "" : ", ").append("type ").append(residue.type).append(' ')
                    .append(residue.begin).append('-').append(residue.end);
        }
        return text.toString();
    }

    // Each residue's {bit of its end value in the setup header, end value, partition size}: FMOD's
    // copies of a header in fmod.dll differ from the banks' only there (see MusicExtractor.findSetup).
    public int[][] residueEnds() {
        int[][] ends = new int[residues.length][];
        for (int i = 0; i < residues.length; i++) {
            ends[i] = new int[]{(int) residues[i].endBit, residues[i].end, residues[i].partitionSize};
        }
        return ends;
    }

    public boolean didLastPacketFit() {
        return lastPacketFit;
    }

    // Bits the last packet left unread, or -1 when it ran out before its data ended.
    private long lastBitsLeft;

    public long getLastBitsLeft() {
        return lastBitsLeft;
    }

    private static final class Mode {
        int blockFlag;
        int mapping;
    }

    private static float unpackFloat(long x) {
        long mantissa = x & 0x1FFFFF;
        long sign = x & 0x80000000L;
        long exponent = (x & 0x7FE00000L) >> 21;
        double value = sign != 0 ? -mantissa : mantissa;
        return (float) (value * Math.pow(2, exponent - 788));
    }

    final class Codebook {
        final int dimensions;
        final int entries;
        final int[] lengths;
        // The Huffman tree: children of each node (-1 none), and the entry at a leaf.
        private int[] zero;
        private int[] one;
        private int[] leaf;
        private int nodes;
        // Each entry's vector (entries x dimensions), or null when the book has none.
        float[] vectors;

        Codebook(Bits bits) {
            if (bits.read(24) != 0x564342) {
                throw new IllegalArgumentException("codebook sync pattern missing");
            }
            dimensions = bits.read(16);
            entries = bits.read(24);
            // Real codebooks stay far under these; bytes that only look like one don't.
            if (dimensions == 0 || dimensions > 64 || entries == 0 || entries > 65536
                    || (long) entries * dimensions > 1 << 21) {
                throw new IllegalArgumentException("codebook size out of range");
            }
            lengths = new int[entries];
            boolean ordered = bits.read(1) == 1;
            if (ordered) {
                int entry = 0;
                int length = bits.read(5) + 1;
                while (entry < entries) {
                    int number = bits.read(ilog(entries - entry));
                    for (int i = 0; i < number && entry < entries; i++) {
                        lengths[entry++] = length;
                    }
                    length++;
                }
            } else {
                boolean sparse = bits.read(1) == 1;
                for (int i = 0; i < entries; i++) {
                    if (!sparse || bits.read(1) == 1) {
                        lengths[i] = bits.read(5) + 1;
                    }
                }
            }
            buildTree();
            int lookup = bits.read(4);
            if (lookup == 1 || lookup == 2) {
                float minimum = unpackFloat(bits.read32());
                float delta = unpackFloat(bits.read32());
                int valueBits = bits.read(4) + 1;
                boolean sequence = bits.read(1) == 1;
                int values = lookup == 1 ? lookup1Values(entries, dimensions) : entries * dimensions;
                int[] multiplicands = new int[values];
                for (int i = 0; i < values; i++) {
                    multiplicands[i] = bits.read(valueBits);
                }
                vectors = new float[entries * dimensions];
                for (int e = 0; e < entries; e++) {
                    float last = 0;
                    int divisor = 1;
                    for (int d = 0; d < dimensions; d++) {
                        int offset = lookup == 1 ? (e / divisor) % values : e * dimensions + d;
                        float value = multiplicands[offset] * delta + minimum + last;
                        if (sequence) {
                            last = value;
                        }
                        vectors[e * dimensions + d] = value;
                        if (lookup == 1) {
                            divisor *= values;
                        }
                    }
                }
            } else if (lookup != 0) {
                throw new IllegalArgumentException("codebook lookup type " + lookup);
            }
        }

        private int lookup1Values(int entries, int dimensions) {
            int r = (int) Math.floor(Math.exp(Math.log(entries) / dimensions));
            while (Math.pow(r + 1, dimensions) <= entries) {
                r++;
            }
            while (r > 0 && Math.pow(r, dimensions) > entries) {
                r--;
            }
            return r;
        }

        // Each used entry takes the lowest free codeword of its length, in entry order.
        private void buildTree() {
            int capacity = 2;
            for (int length : lengths) {
                capacity += length;
            }
            zero = new int[capacity];
            one = new int[capacity];
            leaf = new int[capacity];
            boolean[] full = new boolean[capacity];
            java.util.Arrays.fill(zero, -1);
            java.util.Arrays.fill(one, -1);
            java.util.Arrays.fill(leaf, -1);
            nodes = 1;
            int used = 0;
            int only = -1;
            for (int e = 0; e < entries; e++) {
                if (lengths[e] > 0) {
                    used++;
                    only = e;
                    if (!insert(0, 0, lengths[e], e, full)) {
                        throw new IllegalArgumentException("codebook lengths overfill the tree");
                    }
                }
            }
            singleEntry = used == 1 ? only : -1;
        }

        private int singleEntry = -1;

        private boolean insert(int node, int depth, int length, int entry, boolean[] full) {
            if (full[node] || leaf[node] >= 0) {
                return false;
            }
            if (depth == length) {
                if (zero[node] >= 0 || one[node] >= 0) {
                    return false;
                }
                leaf[node] = entry;
                full[node] = true;
                return true;
            }
            for (int branch = 0; branch < 2; branch++) {
                int[] children = branch == 0 ? zero : one;
                if (children[node] < 0) {
                    children[node] = nodes++;
                }
                if (insert(children[node], depth + 1, length, entry, full)) {
                    full[node] = zero[node] >= 0 && one[node] >= 0 && full[zero[node]] && full[one[node]];
                    return true;
                }
            }
            return false;
        }

        int decode(Bits bits) {
            if (singleEntry >= 0) {
                bits.read(lengths[singleEntry]);
                return singleEntry;
            }
            int node = 0;
            while (leaf[node] < 0) {
                node = bits.readBit() == 0 ? zero[node] : one[node];
                if (node < 0) {
                    throw new IllegalStateException("invalid Huffman code");
                }
            }
            return leaf[node];
        }
    }

    final class Floor {
        final int[] partitionClass;
        final int[] classDimensions;
        final int[] classSubclasses;
        final int[] classMasterbooks;
        final int[][] subclassBooks;
        final int multiplier;
        final int[] xList;
        final int[] sorted;
        final int[] low;
        final int[] high;

        Floor(Bits bits) {
            int partitions = bits.read(5);
            partitionClass = new int[partitions];
            int maximumClass = -1;
            for (int i = 0; i < partitions; i++) {
                partitionClass[i] = bits.read(4);
                maximumClass = Math.max(maximumClass, partitionClass[i]);
            }
            classDimensions = new int[maximumClass + 1];
            classSubclasses = new int[maximumClass + 1];
            classMasterbooks = new int[maximumClass + 1];
            subclassBooks = new int[maximumClass + 1][];
            for (int c = 0; c <= maximumClass; c++) {
                classDimensions[c] = bits.read(3) + 1;
                classSubclasses[c] = bits.read(2);
                if (classSubclasses[c] > 0) {
                    classMasterbooks[c] = bits.read(8);
                }
                subclassBooks[c] = new int[1 << classSubclasses[c]];
                for (int j = 0; j < subclassBooks[c].length; j++) {
                    subclassBooks[c][j] = bits.read(8) - 1;
                }
            }
            multiplier = bits.read(2) + 1;
            int rangeBits = bits.read(4);
            java.util.List<Integer> xs = new java.util.ArrayList<>();
            xs.add(0);
            xs.add(1 << rangeBits);
            for (int i = 0; i < partitions; i++) {
                for (int j = 0; j < classDimensions[partitionClass[i]]; j++) {
                    xs.add(bits.read(rangeBits));
                }
            }
            xList = new int[xs.size()];
            for (int i = 0; i < xList.length; i++) {
                xList[i] = xs.get(i);
            }
            Integer[] order = new Integer[xList.length];
            for (int i = 0; i < order.length; i++) {
                order[i] = i;
            }
            java.util.Arrays.sort(order, (a, b) -> Integer.compare(xList[a], xList[b]));
            sorted = new int[order.length];
            for (int i = 0; i < order.length; i++) {
                sorted[i] = order[i];
            }
            low = new int[xList.length];
            high = new int[xList.length];
            for (int i = 2; i < xList.length; i++) {
                int lowBest = -1;
                int highBest = -1;
                for (int j = 0; j < i; j++) {
                    if (xList[j] < xList[i] && (lowBest < 0 || xList[j] > xList[lowBest])) {
                        lowBest = j;
                    }
                    if (xList[j] > xList[i] && (highBest < 0 || xList[j] < xList[highBest])) {
                        highBest = j;
                    }
                }
                low[i] = lowBest;
                high[i] = highBest;
            }
        }

        // The floor curve for a block of n/2 values, or null when the channel is unused.
        float[] decode(Bits bits, int half) {
            if (bits.read(1) == 0) {
                return null;
            }
            int range = new int[]{256, 128, 86, 64}[multiplier - 1];
            int[] y = new int[xList.length];
            y[0] = bits.read(ilog(range - 1));
            y[1] = bits.read(ilog(range - 1));
            int offset = 2;
            for (int cls : partitionClass) {
                int dimensions = classDimensions[cls];
                int subBits = classSubclasses[cls];
                int mask = (1 << subBits) - 1;
                int value = subBits > 0 ? codebooks[classMasterbooks[cls]].decode(bits) : 0;
                for (int j = 0; j < dimensions; j++) {
                    int book = subclassBooks[cls][value & mask];
                    value >>= subBits;
                    y[offset + j] = book >= 0 ? codebooks[book].decode(bits) : 0;
                }
                offset += dimensions;
            }
            // Amplitude values to positions (step 2 of the specification).
            boolean[] used = new boolean[xList.length];
            int[] finalY = new int[xList.length];
            used[0] = true;
            used[1] = true;
            finalY[0] = y[0];
            finalY[1] = y[1];
            for (int i = 2; i < xList.length; i++) {
                int lo = low[i];
                int hi = high[i];
                int predicted = renderPoint(xList[lo], finalY[lo], xList[hi], finalY[hi], xList[i]);
                int value = y[i];
                int highRoom = range - predicted;
                int lowRoom = predicted;
                int room = (Math.min(highRoom, lowRoom)) * 2;
                if (value != 0) {
                    used[lo] = true;
                    used[hi] = true;
                    used[i] = true;
                    if (value >= room) {
                        finalY[i] = highRoom > lowRoom ? value - lowRoom + predicted : predicted - value + highRoom - 1;
                    } else {
                        finalY[i] = (value & 1) == 1 ? predicted - (value + 1) / 2 : predicted + value / 2;
                    }
                } else {
                    used[i] = false;
                    finalY[i] = predicted;
                }
            }
            int[] curve = new int[half];
            int lx = 0;
            int ly = finalY[sorted[0]] * multiplier;
            int hx = 0;
            int hy = ly;
            for (int k = 1; k < sorted.length; k++) {
                int i = sorted[k];
                if (used[i]) {
                    hy = finalY[i] * multiplier;
                    hx = xList[i];
                    renderLine(lx, ly, hx, hy, curve);
                    lx = hx;
                    ly = hy;
                }
            }
            if (hx < half) {
                renderLine(hx, hy, half, hy, curve);
            }
            float[] floor = new float[half];
            for (int i = 0; i < half; i++) {
                floor[i] = INVERSE_DB[Math.max(0, Math.min(255, curve[i]))];
            }
            return floor;
        }
    }

    private static int renderPoint(int x0, int y0, int x1, int y1, int x) {
        int dy = y1 - y0;
        int adx = x1 - x0;
        int ady = Math.abs(dy);
        int err = ady * (x - x0);
        int off = err / adx;
        return dy < 0 ? y0 - off : y0 + off;
    }

    private static void renderLine(int x0, int y0, int x1, int y1, int[] v) {
        int dy = y1 - y0;
        int adx = x1 - x0;
        if (adx <= 0) {
            return;
        }
        int ady = Math.abs(dy);
        int base = dy / adx;
        int x = x0;
        int y = y0;
        int err = 0;
        int sy = dy < 0 ? base - 1 : base + 1;
        ady = ady - Math.abs(base) * adx;
        if (x < v.length) {
            v[x] = y;
        }
        for (x = x0 + 1; x < x1 && x < v.length; x++) {
            err += ady;
            if (err >= adx) {
                err -= adx;
                y += sy;
            } else {
                y += base;
            }
            v[x] = y;
        }
    }

    final class Residue {
        final int type;
        final int begin;
        final int end;
        // Where the 24-bit end value sits in the setup header (bits from its first byte).
        final long endBit;
        final int partitionSize;
        final int classifications;
        final int classbook;
        final int[][] books;

        Residue(Bits bits) {
            type = bits.read(16);
            if (type > 2) {
                throw new IllegalArgumentException("residue type " + type);
            }
            begin = bits.read(24);
            endBit = bits.position;
            end = bits.read(24);
            partitionSize = bits.read(24) + 1;
            classifications = bits.read(6) + 1;
            classbook = bits.read(8);
            int[] cascade = new int[classifications];
            for (int i = 0; i < classifications; i++) {
                int lowBits = bits.read(3);
                int highBits = bits.read(1) == 1 ? bits.read(5) : 0;
                cascade[i] = highBits * 8 + lowBits;
            }
            books = new int[classifications][8];
            for (int i = 0; i < classifications; i++) {
                for (int j = 0; j < 8; j++) {
                    books[i][j] = (cascade[i] & (1 << j)) != 0 ? bits.read(8) : -1;
                }
            }
        }

        // Decodes into the channels' vectors (each half long); skip[ch] marks channels not decoded.
        void decode(Bits bits, float[][] vectors, boolean[] skip, int half) {
            if (type == 2) {
                boolean any = false;
                for (boolean s : skip) {
                    any |= !s;
                }
                if (!any) {
                    return;
                }
                int count = vectors.length;
                float[][] joined = {new float[half * count]};
                decodeVectors(bits, joined, new boolean[]{false}, half * count, 1);
                for (int i = 0; i < half; i++) {
                    for (int c = 0; c < count; c++) {
                        vectors[c][i] += joined[0][i * count + c];
                    }
                }
            } else {
                decodeVectors(bits, vectors, skip, half, type);
            }
        }

        private void decodeVectors(Bits bits, float[][] vectors, boolean[] skip, int size, int format) {
            int limitBegin = Math.min(begin, size);
            int limitEnd = Math.min(end, size);
            int toRead = limitEnd - limitBegin;
            if (toRead <= 0) {
                return;
            }
            Codebook classBook = codebooks[classbook];
            int perWord = classBook.dimensions;
            int partitions = toRead / partitionSize;
            int[][] classes = new int[vectors.length][partitions + perWord];
            for (int pass = 0; pass < 8; pass++) {
                int partition = 0;
                while (partition < partitions) {
                    if (pass == 0) {
                        for (int c = 0; c < vectors.length; c++) {
                            if (!skip[c]) {
                                int temp = classBook.decode(bits);
                                for (int i = perWord - 1; i >= 0; i--) {
                                    classes[c][i + partition] = temp % classifications;
                                    temp /= classifications;
                                }
                            }
                        }
                    }
                    for (int i = 0; i < perWord && partition < partitions; i++) {
                        for (int c = 0; c < vectors.length; c++) {
                            if (skip[c]) {
                                continue;
                            }
                            int book = books[classes[c][partition]][pass];
                            if (book >= 0) {
                                int offset = limitBegin + partition * partitionSize;
                                decodePartition(bits, codebooks[book], vectors[c], offset, format);
                            }
                        }
                        partition++;
                    }
                }
            }
        }

        private void decodePartition(Bits bits, Codebook book, float[] v, int offset, int format) {
            int dims = book.dimensions;
            if (format == 0) {
                int step = partitionSize / dims;
                for (int j = 0; j < step; j++) {
                    int entry = book.decode(bits);
                    for (int k = 0; k < dims; k++) {
                        v[offset + j + k * step] += book.vectors[entry * dims + k];
                    }
                }
            } else {
                int i = 0;
                while (i < partitionSize) {
                    int entry = book.decode(bits);
                    for (int k = 0; k < dims && i < partitionSize; k++) {
                        v[offset + i++] += book.vectors[entry * dims + k];
                    }
                }
            }
        }
    }

    final class Mapping {
        final int[] magnitude;
        final int[] angle;
        final int[] mux;
        final int[] submapFloor;
        final int[] submapResidue;

        Mapping(Bits bits) {
            if (bits.read(16) != 0) {
                throw new IllegalArgumentException("mapping type");
            }
            int submaps = bits.read(1) == 1 ? bits.read(4) + 1 : 1;
            if (bits.read(1) == 1) {
                int steps = bits.read(8) + 1;
                magnitude = new int[steps];
                angle = new int[steps];
                for (int i = 0; i < steps; i++) {
                    magnitude[i] = bits.read(ilog(channels - 1));
                    angle[i] = bits.read(ilog(channels - 1));
                }
            } else {
                magnitude = new int[0];
                angle = new int[0];
            }
            if (bits.read(2) != 0) {
                throw new IllegalArgumentException("mapping reserved bits");
            }
            mux = new int[channels];
            if (submaps > 1) {
                for (int c = 0; c < channels; c++) {
                    mux[c] = bits.read(4);
                }
            }
            submapFloor = new int[submaps];
            submapResidue = new int[submaps];
            for (int i = 0; i < submaps; i++) {
                bits.read(8);
                submapFloor[i] = bits.read(8);
                submapResidue[i] = bits.read(8);
            }
        }
    }

    // --- audio ------------------------------------------------------------------------------------

    // Decodes one audio packet; returns the finished samples per channel (none for the first packet).
    public float[][] decode(byte[] data, int offset, int length) {
        Bits bits = new Bits(data, offset, length);
        if (bits.read(1) != 0) {
            throw new IllegalStateException("not an audio packet");
        }
        Mode mode = modes[bits.read(ilog(modes.length - 1))];
        Mapping mapping = mappings[mode.mapping];
        int n = blockSizes[mode.blockFlag];
        int half = n / 2;
        boolean previousLong = true;
        boolean nextLong = true;
        if (mode.blockFlag == 1) {
            previousLong = bits.read(1) == 1;
            nextLong = bits.read(1) == 1;
        }
        float[][] vectors = new float[channels][half];
        float[][] floorCurves = new float[channels][];
        boolean[] noResidue = new boolean[channels];
        try {
            for (int c = 0; c < channels; c++) {
                floorCurves[c] = floors[mapping.submapFloor[mapping.mux[c]]].decode(bits, half);
                noResidue[c] = floorCurves[c] == null;
            }
            for (int i = 0; i < mapping.magnitude.length; i++) {
                if (!noResidue[mapping.magnitude[i]] || !noResidue[mapping.angle[i]]) {
                    noResidue[mapping.magnitude[i]] = false;
                    noResidue[mapping.angle[i]] = false;
                }
            }
            for (int s = 0; s < mapping.submapResidue.length; s++) {
                java.util.List<Integer> members = new java.util.ArrayList<>();
                for (int c = 0; c < channels; c++) {
                    if (mapping.mux[c] == s) {
                        members.add(c);
                    }
                }
                float[][] group = new float[members.size()][];
                boolean[] skip = new boolean[members.size()];
                for (int i = 0; i < group.length; i++) {
                    group[i] = vectors[members.get(i)];
                    skip[i] = noResidue[members.get(i)];
                }
                residues[mapping.submapResidue[s]].decode(bits, group, skip, half);
            }
            lastPacketFit = bits.bitsLeft() < 8;
            lastBitsLeft = bits.bitsLeft();
        } catch (EndOfPacket end) {
            // The rest of the packet is zero.
            lastPacketFit = false;
            lastBitsLeft = -1;
        }
        for (int i = mapping.magnitude.length - 1; i >= 0; i--) {
            float[] m = vectors[mapping.magnitude[i]];
            float[] a = vectors[mapping.angle[i]];
            for (int j = 0; j < half; j++) {
                float mag = m[j];
                float ang = a[j];
                if (mag > 0) {
                    if (ang > 0) {
                        a[j] = mag - ang;
                    } else {
                        a[j] = mag;
                        m[j] = mag + ang;
                    }
                } else {
                    if (ang > 0) {
                        a[j] = mag + ang;
                    } else {
                        a[j] = mag;
                        m[j] = mag - ang;
                    }
                }
            }
        }
        int shortBlock = blockSizes[0];
        int leftStart;
        int leftEnd;
        int rightStart;
        int rightEnd;
        if (mode.blockFlag == 1 && !previousLong) {
            leftStart = n / 4 - shortBlock / 4;
            leftEnd = n / 4 + shortBlock / 4;
        } else {
            leftStart = 0;
            leftEnd = half;
        }
        if (mode.blockFlag == 1 && !nextLong) {
            rightStart = n * 3 / 4 - shortBlock / 4;
            rightEnd = n * 3 / 4 + shortBlock / 4;
        } else {
            rightStart = half;
            rightEnd = n;
        }
        float[] window = window(n, leftStart, leftEnd, rightStart, rightEnd);
        float[][] current = new float[channels][];
        for (int c = 0; c < channels; c++) {
            float[] v = vectors[c];
            if (floorCurves[c] == null) {
                java.util.Arrays.fill(v, 0);
            } else {
                for (int j = 0; j < half; j++) {
                    v[j] *= floorCurves[c][j];
                }
            }
            float[] samples = inverseMdct(v, n);
            for (int j = 0; j < n; j++) {
                samples[j] *= window[j];
            }
            current[c] = samples;
        }
        float[][] out = null;
        if (previous != null) {
            int count = previousSize / 4 + n / 4;
            out = new float[channels][count];
            int shift = previousRightStart - previousSize / 2 - leftStart;
            for (int c = 0; c < channels; c++) {
                for (int i = 0; i < count; i++) {
                    int p = previousSize / 2 + i;
                    int q = i - shift;
                    float value = 0;
                    if (p < previousSize) {
                        value += previous[c][p];
                    }
                    if (q >= 0 && q < n) {
                        value += current[c][q];
                    }
                    out[c][i] = value;
                }
            }
        }
        previous = current;
        previousSize = n;
        previousRightStart = rightStart;
        return out;
    }

    private final java.util.Map<String, float[]> windows = new java.util.HashMap<>();

    private float[] window(int n, int leftStart, int leftEnd, int rightStart, int rightEnd) {
        String key = n + ":" + leftStart + ":" + rightStart;
        float[] cached = windows.get(key);
        if (cached != null) {
            return cached;
        }
        float[] w = new float[n];
        int leftN = leftEnd - leftStart;
        int rightN = rightEnd - rightStart;
        for (int i = 0; i < n; i++) {
            double value;
            if (i < leftStart) {
                value = 0;
            } else if (i < leftEnd) {
                double s = Math.sin((i - leftStart + 0.5) / leftN * Math.PI / 2);
                value = Math.sin(Math.PI / 2 * s * s);
            } else if (i < rightStart) {
                value = 1;
            } else if (i < rightEnd) {
                double s = Math.sin((i - rightStart + 0.5) / rightN * Math.PI / 2 + Math.PI / 2);
                value = Math.sin(Math.PI / 2 * s * s);
            } else {
                value = 0;
            }
            w[i] = (float) value;
        }
        windows.put(key, w);
        return w;
    }

    // y[i] = sum over k of x[k] cos(2 pi / n (i + 1/2 + n/4)(k + 1/2)), i < n, from n/2 values, through a
    // DCT-IV (an n/4-point complex FFT) unfolded by its symmetries.
    float[] inverseMdct(float[] x, int n) {
        int m = n / 2;
        double[] u = dct4(x, m);
        float[] y = new float[n];
        for (int i = 0; i < n; i++) {
            int k = i + m / 2;
            double value;
            if (k < m) {
                value = u[k];
            } else if (k < 2 * m) {
                value = -u[2 * m - 1 - k];
            } else {
                value = -u[k - 2 * m];
            }
            y[i] = (float) value;
        }
        return y;
    }

    // u[k] = sum over j of x[j] cos(pi / m (j + 1/2)(k + 1/2)).
    private double[] dct4(float[] x, int m) {
        int l = m / 2;
        Fft fft = ffts.computeIfAbsent(m, Fft::new);
        double[] re = new double[l];
        double[] im = new double[l];
        for (int j = 0; j < l; j++) {
            double a = x[2 * j];
            double b = x[m - 1 - 2 * j];
            double c = fft.preCos[j];
            double s = fft.preSin[j];
            // (a + ib)(cos - i sin)
            re[j] = a * c + b * s;
            im[j] = b * c - a * s;
        }
        fft.transform(re, im);
        double[] u = new double[m];
        for (int k = 0; k < l; k++) {
            double c = fft.postCos[k];
            double s = fft.postSin[k];
            double r = re[k] * c + im[k] * s;
            double i = im[k] * c - re[k] * s;
            u[2 * k] = r;
            u[m - 1 - 2 * k] = -i;
        }
        return u;
    }

    // An l-point complex FFT (l = m/2, a power of two) with the DCT-IV's twiddles.
    private static final class Fft {
        final int size;
        final double[] preCos;
        final double[] preSin;
        final double[] postCos;
        final double[] postSin;
        final double[] cos;
        final double[] sin;
        final int[] reverse;

        Fft(int m) {
            size = m / 2;
            preCos = new double[size];
            preSin = new double[size];
            postCos = new double[size];
            postSin = new double[size];
            for (int j = 0; j < size; j++) {
                double pre = Math.PI * (4 * j + 1) / (4.0 * m);
                preCos[j] = Math.cos(pre);
                preSin[j] = Math.sin(pre);
                double post = Math.PI * j / m;
                postCos[j] = Math.cos(post);
                postSin[j] = Math.sin(post);
            }
            cos = new double[size / 2];
            sin = new double[size / 2];
            for (int i = 0; i < size / 2; i++) {
                cos[i] = Math.cos(2 * Math.PI * i / size);
                sin[i] = Math.sin(2 * Math.PI * i / size);
            }
            reverse = new int[size];
            int bitsCount = Integer.numberOfTrailingZeros(size);
            for (int i = 0; i < size; i++) {
                reverse[i] = bitsCount == 0 ? 0 : Integer.reverse(i) >>> (32 - bitsCount);
            }
        }

        // Forward transform: X[k] = sum x[j] exp(-2 pi i jk / size), in place.
        void transform(double[] re, double[] im) {
            for (int i = 0; i < size; i++) {
                int j = reverse[i];
                if (j > i) {
                    double t = re[i];
                    re[i] = re[j];
                    re[j] = t;
                    t = im[i];
                    im[i] = im[j];
                    im[j] = t;
                }
            }
            for (int span = 2; span <= size; span <<= 1) {
                int halfSpan = span / 2;
                int step = size / span;
                for (int start = 0; start < size; start += span) {
                    for (int k = 0; k < halfSpan; k++) {
                        double c = cos[k * step];
                        double s = -sin[k * step];
                        int a = start + k;
                        int b = a + halfSpan;
                        double tr = re[b] * c - im[b] * s;
                        double ti = re[b] * s + im[b] * c;
                        re[b] = re[a] - tr;
                        im[b] = im[a] - ti;
                        re[a] += tr;
                        im[a] += ti;
                    }
                }
            }
        }
    }
}
