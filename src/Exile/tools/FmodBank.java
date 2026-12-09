package Exile.tools;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

// Reads an FMOD Studio sound bank of the installed game (read-only): a RIFF "FEV " file whose
// sample data sits in FSB5 blocks. Used by the music extraction (MusicExtractor, S02): the game
// plays the converted WAV files, never the bank.
public final class FmodBank {
    public static final Path INSTALL = Path.of("C:\\Program Files (x86)\\Steam\\steamapps\\common\\Path of Exile");
    public static final Path BANK_FOLDER = INSTALL.resolve("FMOD").resolve("Desktop");

    private static final String[] CODECS = {"NONE", "PCM8", "PCM16", "PCM24", "PCM32", "PCMFLOAT", "GCADPCM",
            "IMAADPCM", "VAG", "HEVAG", "XMA", "MPEG", "CELT", "AT9", "XWMA", "VORBIS", "FADPCM", "OPUS"};
    private static final int[] RATES = {0, 8000, 11000, 11025, 16000, 22050, 24000, 32000, 44100, 48000, 96000};

    // One sample of an FSB5 block: name, rate, channels, length in frames, where its data is,
    // and for Vorbis the CRC-32 that names its setup header.
    public static final class Sample {
        public String name = "";
        public int rate;
        public int channels;
        public long frames;
        public long dataStart;
        public long dataSize;
        public long vorbisCrc = -1;
        public String codec;

        public double seconds() {
            return rate == 0 ? 0 : frames / (double) rate;
        }
    }

    private final ByteBuffer data;
    private final List<Sample> samples = new ArrayList<>();
    private final List<String> blocks = new ArrayList<>();

    private FmodBank(ByteBuffer data) {
        this.data = data.order(ByteOrder.LITTLE_ENDIAN);
    }

    // The bank (a file name of FMOD/Desktop, e.g. "Music1.bank"), mapped read-only.
    public static FmodBank open(String bankName) throws IOException {
        try (FileChannel channel = FileChannel.open(BANK_FOLDER.resolve(bankName), StandardOpenOption.READ)) {
            FmodBank bank = new FmodBank(channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size()));
            bank.findBlocks();
            return bank;
        }
    }

    public List<Sample> getSamples() {
        return samples;
    }

    // One line per FSB5 block: where, version, codec, sample count.
    public List<String> getBlocks() {
        return blocks;
    }

    public long size() {
        return data.capacity();
    }

    public Sample find(String name) {
        for (Sample sample : samples) {
            if (sample.name.equalsIgnoreCase(name)) {
                return sample;
            }
        }
        return null;
    }

    // The bytes of a sample's data.
    public byte[] read(Sample sample) {
        byte[] bytes = new byte[(int) sample.dataSize];
        data.get((int) sample.dataStart, bytes);
        return bytes;
    }

    private void findBlocks() {
        int at = indexOf(0);
        while (at >= 0) {
            int size;
            try {
                size = readBlock(at);
            } catch (RuntimeException e) {
                size = 4;
            }
            at = indexOf(at + Math.max(4, size));
        }
    }

    private int indexOf(int from) {
        int limit = data.capacity() - 4;
        for (int i = from; i < limit; i++) {
            if (data.get(i) == 'F' && data.get(i + 1) == 'S' && data.get(i + 2) == 'B' && data.get(i + 3) == '5') {
                return i;
            }
        }
        return -1;
    }

    private long u32(int at) {
        return data.getInt(at) & 0xFFFFFFFFL;
    }

    private static long bits(long value, int start, int count) {
        return (value >>> start) & ((1L << count) - 1);
    }

    // Reads the block's header and sample headers; returns its whole size.
    private int readBlock(int start) {
        long version = u32(start + 4);
        int count = (int) u32(start + 8);
        long headersSize = u32(start + 12);
        long namesSize = u32(start + 16);
        long dataSize = u32(start + 20);
        int mode = (int) u32(start + 24);
        String codec = mode >= 0 && mode < CODECS.length ? CODECS[mode] : String.valueOf(mode);
        if (count <= 0 || count > 100000 || headersSize > data.capacity()) {
            throw new IllegalStateException("not an FSB5 header");
        }
        int pos = start + (version == 1 ? 0x3C : 0x40);
        int headersEnd = (int) (pos + headersSize);
        List<Sample> block = new ArrayList<>();
        List<Long> offsets = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long raw = data.getLong(pos);
            pos += 8;
            Sample sample = new Sample();
            sample.codec = codec;
            boolean next = bits(raw, 0, 1) == 1;
            int rateIndex = (int) bits(raw, 1, 4);
            sample.rate = rateIndex < RATES.length ? RATES[rateIndex] : 0;
            sample.channels = (int) bits(raw, 5, 1) + 1;
            offsets.add(bits(raw, 6, 28) * 16);
            sample.frames = bits(raw, 34, 30);
            while (next) {
                long chunk = u32(pos);
                pos += 4;
                next = bits(chunk, 0, 1) == 1;
                int size = (int) bits(chunk, 1, 24);
                int kind = (int) bits(chunk, 25, 7);
                if (kind == 1) {
                    sample.channels = data.get(pos) & 0xFF;
                } else if (kind == 2) {
                    sample.rate = data.getInt(pos);
                } else if (kind == 11) {
                    sample.vorbisCrc = u32(pos);
                }
                pos += size;
            }
            block.add(sample);
        }
        int names = headersEnd;
        if (namesSize > 0) {
            for (int i = 0; i < count; i++) {
                int nameAt = (int) (names + u32(names + 4 * i));
                StringBuilder name = new StringBuilder();
                for (int c = nameAt; data.get(c) != 0 && name.length() < 200; c++) {
                    name.append((char) (data.get(c) & 0xFF));
                }
                block.get(i).name = name.toString();
            }
        }
        long dataStart = names + namesSize;
        for (int i = 0; i < count; i++) {
            long end = i + 1 < count ? offsets.get(i + 1) : dataSize;
            block.get(i).dataStart = dataStart + offsets.get(i);
            block.get(i).dataSize = end - offsets.get(i);
        }
        samples.addAll(block);
        blocks.add("FSB5 at " + start + ", version " + version + ", codec " + codec + ", " + count + " sample(s), data "
                + dataSize + " bytes");
        return (int) (dataStart + dataSize - start);
    }
}
