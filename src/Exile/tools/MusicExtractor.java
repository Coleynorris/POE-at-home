package Exile.tools;

import Exile.audio.VorbisDecoder;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.CRC32;

// Turns a music sample of the installed game's FMOD bank into a WAV for resources/poe/music (S02),
// in plain Java: the agent loop can't run new Python scripts, and Java has no Ogg Vorbis decoder.
// FMOD's FSB5 Vorbis samples are bare packets, each after a 16-bit size; the setup header they
// need is not in the bank, only its CRC-32. The header is rebuilt from the game's fmod.dll (see
// findSetup) and only used when its CRC-32 is the bank's. Run by the capture scenario
// music_extract_check when the WAVs are missing; the game itself only plays the WAVs.
// Reads the game folder, writes only the given WAV.
public final class MusicExtractor {
    private static final byte[] SETUP_MARK = {5, 'v', 'o', 'r', 'b', 'i', 's'};
    private static final byte[] CODEBOOK_SYNC = {'B', 'C', 'V'};
    private static final String SETUP_FILE = "fmod.dll";

    // What one extraction did, for the log.
    public record Result(String sample, int rate, int channels, long frames, double seconds, String setup,
                         int packets, int badPackets, double peak, int clipped, Path wav, long bytes, int wavRate,
                         int wavChannels, double millis) {
    }

    // A setup header with the block sizes it decodes with, and where its bytes are in fmod.dll.
    public record Setup(byte[] header, int shortBlock, int longBlock, int place) {
    }

    private MusicExtractor() {
    }

    // vgmstream's FSB Vorbis setup table (src/coding/libs/vorbis_codebooks_fsb.h, "ID is the CRC32",
    // headers "extracted from FMOD by python-fsb5") has the bank's header as vcb_bec759ec, 0x0ef8 = 3832
    // bytes. The game's fmod.dll holds one 3832-byte header whose first 1024 bytes are vgmstream's
    // (below) but whose CRC-32 is not bec759ec: FMOD changed two bytes of it, in the residue settings
    // near its end. Putting vgmstream's two bytes back gives exactly CRC-32 bec759ec.
    static final long VGMSTREAM_CRC = 0xbec759ecL;
    static final int VGMSTREAM_LENGTH = 0x0ef8;
    // {offset in the header, vgmstream's byte} (lines 118 and 119 of the array, 32 bytes a line).
    private static final int[][] VGMSTREAM_BYTES = {{117 * 32 + 6, 0x0d}, {118 * 32 + 5, 0x1a}};
    // The first 1024 bytes of vcb_bec759ec ("\x05vorbis", 38 codebooks, ...), to find fmod.dll's copy.
    private static final byte[] VGMSTREAM_START = bytes(
            0x05,0x76,0x6f,0x72,0x62,0x69,0x73,0x25,0x42,0x43,0x56,0x01,0x00,0x40,0x00,0x00,0x24,0x73,0x18,0x2a,0x46,0xa5,0x73,0x16,0x84,0x10,0x1a,0x42,0x50,0x19,0xe3,0x1c,
            0x42,0xce,0x6b,0xec,0x19,0x42,0x4c,0x11,0x82,0x1c,0x32,0x4c,0x5b,0xcb,0x25,0x73,0x90,0x21,0xa4,0xa0,0x42,0x88,0x5b,0x28,0x81,0xd0,0x90,0x55,0x00,0x00,0x40,0x00,
            0x00,0x87,0x41,0x78,0x14,0x84,0x8a,0x41,0x08,0x21,0x84,0x25,0x3d,0x58,0x92,0x83,0x27,0x3d,0x08,0x21,0x84,0x88,0x39,0x78,0x14,0x84,0x69,0x41,0x08,0x21,0x84,0x10,
            0x42,0x08,0x21,0x84,0x10,0x42,0x08,0x21,0x84,0x45,0x39,0x68,0x92,0x83,0x27,0x41,0x08,0x1d,0x84,0xe3,0x30,0x38,0x0c,0x83,0xe5,0x38,0xf8,0x1c,0x84,0x45,0x39,0x58,
            0x10,0x83,0x27,0x41,0xe8,0x20,0x84,0x0f,0x42,0xb8,0x9a,0x83,0xac,0x39,0x08,0x21,0x84,0x24,0x35,0x48,0x50,0x83,0x06,0x39,0xe8,0x1c,0x84,0xc2,0x2c,0x28,0x8a,0x82,
            0xc4,0x30,0xb8,0x16,0x84,0x04,0x35,0x28,0x8c,0x82,0xe4,0x30,0xc8,0xd4,0x83,0x0b,0x42,0x88,0x9a,0x83,0x49,0x35,0xf8,0x1a,0x84,0x67,0x41,0x78,0x16,0x84,0x69,0x41,
            0x08,0x21,0x84,0x24,0x41,0x48,0x90,0x83,0x06,0x41,0xc8,0x18,0x84,0x46,0x41,0x58,0x92,0x83,0x06,0x39,0xb8,0x14,0x84,0xcb,0x41,0xa8,0x1a,0x84,0x2a,0x39,0x08,0x1f,
            0x84,0x20,0x34,0x64,0x15,0x00,0x90,0x00,0x00,0xa0,0xa2,0x28,0x8a,0xa2,0x28,0x0a,0x10,0x1a,0xb2,0x0a,0x00,0xc8,0x00,0x00,0x10,0x40,0x51,0x14,0xc7,0x71,0x1c,0xc9,
            0x91,0x1c,0xc9,0xb1,0x1c,0x0b,0x08,0x0d,0x59,0x05,0x00,0x00,0x01,0x00,0x08,0x00,0x00,0xa0,0x48,0x8a,0xa4,0x48,0x8e,0xe4,0x48,0x92,0x24,0x59,0x92,0x25,0x59,0x92,
            0x25,0x59,0x92,0xe6,0x89,0xaa,0x2c,0xcb,0xb2,0x2c,0xcb,0xb2,0x2c,0xcb,0x32,0x10,0x1a,0xb2,0x0a,0x00,0x48,0x00,0x00,0x50,0x51,0x0c,0x45,0x71,0x14,0x07,0x08,0x0d,
            0x59,0x05,0x00,0x64,0x00,0x00,0x08,0xa0,0x38,0x8a,0xa5,0x58,0x8a,0xa5,0x68,0x8a,0xe7,0x88,0x8e,0x08,0x84,0x86,0xac,0x02,0x00,0x80,0x00,0x00,0x04,0x00,0x00,0x10,
            0x34,0x43,0x53,0x3c,0x47,0x94,0x44,0xcf,0x54,0x55,0xd7,0xb6,0x6d,0xdb,0xb6,0x6d,0xdb,0xb6,0x6d,0xdb,0xb6,0x6d,0xdb,0xb6,0x6d,0x5b,0x96,0x65,0x19,0x08,0x0d,0x59,
            0x05,0x00,0x40,0x00,0x00,0x10,0xd2,0x69,0x66,0xa9,0x06,0x88,0x30,0x03,0x19,0x06,0x42,0x43,0x56,0x01,0x00,0x08,0x00,0x00,0x80,0x11,0x8a,0x30,0xc4,0x80,0xd0,0x90,
            0x55,0x00,0x00,0x40,0x00,0x00,0x80,0x18,0x4a,0x0e,0xa2,0x09,0xad,0x39,0xdf,0x9c,0xe3,0xa0,0x59,0x0e,0x9a,0x4a,0xb1,0x39,0x1d,0x9c,0x48,0xb5,0x79,0x92,0x9b,0x8a,
            0xb9,0x39,0xe7,0x9c,0x73,0xce,0xc9,0xe6,0x9c,0x31,0xce,0x39,0xe7,0x9c,0xa2,0x9c,0x59,0x0c,0x9a,0x09,0xad,0x39,0xe7,0x9c,0xc4,0xa0,0x59,0x0a,0x9a,0x09,0xad,0x39,
            0xe7,0x9c,0x27,0xb1,0x79,0xd0,0x9a,0x2a,0xad,0x39,0xe7,0x9c,0x71,0xce,0xe9,0x60,0x9c,0x11,0xc6,0x39,0xe7,0x9c,0x26,0xad,0x79,0x90,0x9a,0x8d,0xb5,0x39,0xe7,0x9c,
            0x05,0xad,0x69,0x8e,0x9a,0x4b,0xb1,0x39,0xe7,0x9c,0x48,0xb9,0x79,0x52,0x9b,0x4b,0xb5,0x39,0xe7,0x9c,0x73,0xce,0x39,0xe7,0x9c,0x73,0xce,0x39,0xe7,0x9c,0xea,0xc5,
            0xe9,0x1c,0x9c,0x13,0xce,0x39,0xe7,0x9c,0xa8,0xbd,0xb9,0x96,0x9b,0xd0,0xc5,0x39,0xe7,0x9c,0x4f,0xc6,0xe9,0xde,0x9c,0x10,0xce,0x39,0xe7,0x9c,0x73,0xce,0x39,0xe7,
            0x9c,0x73,0xce,0x39,0xe7,0x9c,0x20,0x34,0x64,0x15,0x00,0x00,0x04,0x00,0x40,0x10,0x86,0x8d,0x61,0xdc,0x29,0x08,0xd2,0xe7,0x68,0x20,0x46,0x11,0x62,0x1a,0x32,0xe9,
            0x41,0xf7,0xe8,0x30,0x09,0x1a,0x83,0x9c,0x42,0xea,0xd1,0xe8,0x68,0xa4,0x94,0x3a,0x08,0x25,0x95,0x71,0x52,0x4a,0x27,0x08,0x0d,0x59,0x05,0x00,0x00,0x02,0x00,0x40,
            0x08,0x21,0x85,0x14,0x52,0x48,0x21,0x85,0x14,0x52,0x48,0x21,0x85,0x14,0x62,0x88,0x21,0x86,0x18,0x72,0xca,0x29,0xa7,0xa0,0x82,0x4a,0x2a,0xa9,0xa8,0xa2,0x8c,0x32,
            0xcb,0x2c,0xb3,0xcc,0x32,0xcb,0x2c,0xb3,0xcc,0x3a,0xec,0xac,0xb3,0x0e,0x3b,0x0c,0x31,0xc4,0x10,0x43,0x2b,0xad,0xc4,0x52,0x53,0x6d,0x35,0xd6,0x58,0x6b,0xee,0x39,
            0xe7,0x9a,0x83,0xb4,0x56,0x5a,0x6b,0xad,0xb5,0x52,0x4a,0x29,0xa5,0x94,0x52,0x0a,0x42,0x43,0x56,0x01,0x00,0x20,0x00,0x00,0x04,0x42,0x06,0x19,0x64,0x90,0x51,0x48,
            0x21,0x85,0x14,0x62,0x88,0x29,0xa7,0x9c,0x72,0x0a,0x2a,0xa8,0x80,0xd0,0x90,0x55,0x00,0x00,0x20,0x00,0x80,0x00,0x00,0x00,0x00,0x4f,0xf2,0x1c,0xd1,0x11,0x1d,0xd1,
            0x11,0x1d,0xd1,0x11,0x1d,0xd1,0x11,0x1d,0xd1,0xf1,0x1c,0xcf,0x11,0x25,0x51,0x12,0x25,0x51,0x12,0x2d,0xd3,0x32,0x35,0xd3,0x53,0x45,0x55,0x75,0x65,0xd7,0x96,0x75,
            0x59,0xb7,0x7d,0x5b,0xd8,0x85,0x5d,0xf7,0x7d,0xdd,0xf7,0x7d,0xdd,0xf8,0x75,0x61,0x58,0x96,0x65,0x59,0x96,0x65,0x59,0x96,0x65,0x59,0x96,0x65,0x59,0x96,0x65,0x59,
            0x96,0x20,0x34,0x64,0x15,0x00,0x00,0x02,0x00,0x00,0x20,0x84,0x10,0x42,0x48,0x21,0x85,0x14,0x52,0x48,0x29,0xc6,0x18,0x73,0xcc,0x39,0xe8,0x24,0x94,0x10,0x08,0x0d,
            0x59,0x05,0x00,0x00,0x02,0x00,0x08,0x00,0x00,0x00,0x70,0x14,0x47,0x71,0x1c,0xc9,0x91,0x1c,0x49,0xb2,0x24,0x4b,0xd2,0x24,0xcd,0xd2,0x2c,0x4f,0xf3,0x34,0x4f,0x13,
            0x3d,0x51,0x14,0x45,0xd3,0x34,0x55,0xd1,0x15,0x5d,0x51,0x37,0x6d,0x51,0x36,0x65,0xd3,0x35,0x5d,0x53,0x36,0x5d,0x55,0x56,0x6d,0x57,0x96,0x6d,0x5b,0xb6,0x75,0xdb,
            0x97,0x65,0xdb,0xf7,0x7d,0xdf,0xf7,0x7d,0xdf,0xf7,0x7d,0xdf,0xf7,0x7d,0xdf,0xf7,0x7d,0x5d,0x07,0x42,0x43,0x56,0x01,0x00,0x12,0x00,0x00,0x3a,0x92,0x23,0x29,0x92,
            0x22,0x29,0x92,0xe3,0x38,0x8e,0x24,0x49,0x40,0x68,0xc8,0x2a,0x00,0x40,0x06,0x00,0x40,0x00,0x00,0x8a,0xe2,0x28,0x8e,0xe3,0x38,0x92,0x24,0x49,0x92,0x25,0x69,0x92,
            0x67,0x79,0x96,0xa8,0x99,0x9a,0xe9,0x99,0x9e,0x2a,0xaa,0x40,0x68,0xc8,0x2a,0x00,0x00,0x10,0x00,0x40,0x00,0x00,0x00,0x00,0x00,0x00,0x8a,0xa6,0x78,0x8a,0xa9,0x78);

    // The setup header for a sample (whose CRC-32 is crc), or null; lines describes the search. First a
    // header of fmod.dll with that CRC-32; else, for bec759ec, vgmstream's header rebuilt from fmod.dll's
    // copy. Either way the header used has the bank's CRC-32. Blocks 256/2048: the sizes vgmstream gives
    // FSB Vorbis (FMOD keeps no identification header).
    public static Setup findSetup(long crc, int channels, List<String> lines) throws IOException {
        Path path = FmodBank.INSTALL.resolve(SETUP_FILE);
        byte[] dll = Files.readAllBytes(path);
        int headers = 0;
        int next = 1;
        java.util.List<int[]> found = new java.util.ArrayList<>();
        for (int at = indexOf(dll, CODEBOOK_SYNC, next); at >= 0; at = indexOf(dll, CODEBOOK_SYNC, next)) {
            next = at + 1;
            // FMOD keeps each header with "\x05vorbis" in front, then its codebook count, then "BCV".
            int start = at - 1 - SETUP_MARK.length;
            if (start < 0 || !startsWith(dll, start, SETUP_MARK)) {
                continue;
            }
            int length;
            try {
                length = SETUP_MARK.length + VorbisDecoder.setupLength(dll, at - 1, channels, false);
            } catch (RuntimeException | OutOfMemoryError e) {
                continue;
            }
            headers++;
            found.add(new int[]{start, length});
            byte[] header = java.util.Arrays.copyOfRange(dll, start, start + length);
            if (crc32(header) == crc) {
                lines.add(String.format(java.util.Locale.ROOT, "%s: the setup header at byte %d (%d bytes) has CRC-32"
                        + " %08x = the bank's setup id", SETUP_FILE, start, length, crc));
                return new Setup(header, 256, 2048, start);
            }
            if (crc == VGMSTREAM_CRC && length == VGMSTREAM_LENGTH && startsWith(header, 0, VGMSTREAM_START)) {
                long before = crc32(header);
                String rangesBefore = new VorbisDecoder(channels, 256, 2048, header).residueRanges();
                StringBuilder changed = new StringBuilder();
                for (int[] change : VGMSTREAM_BYTES) {
                    changed.append(changed.length() == 0 ? "" : ", ").append(String.format(java.util.Locale.ROOT,
                            "byte %d %02x -> %02x", change[0], header[change[0]] & 0xFF, change[1]));
                    header[change[0]] = (byte) change[1];
                }
                long after = crc32(header);
                lines.add(String.format(java.util.Locale.ROOT, "%s: the setup header at byte %d is %d bytes like vgmstream's"
                                + " vcb_bec759ec (0x0ef8) and its first %d bytes are vgmstream's; CRC-32 %08x, residues %s;"
                                + " with vgmstream's %s: residues %s, CRC-32 %08x = the bank's setup id %s", SETUP_FILE,
                        start, length, VGMSTREAM_START.length, before, rangesBefore, changed,
                        new VorbisDecoder(channels, 256, 2048, header).residueRanges(), after, after == crc));
                if (after == crc) {
                    return new Setup(header, 256, 2048, start);
                }
            }
        }
        lines.add(String.format(java.util.Locale.ROOT, "%s: %d setup headers, none gives CRC-32 %08x", SETUP_FILE, headers,
                crc));
        return searchResidueEnds(dll, found, crc, channels, lines);
    }

    // The vgmstream header of bec759ec showed how FMOD's copies in fmod.dll differ from the banks'
    // headers: only in the residues' end values. So for another CRC each copy is tried with other
    // end values (whole partitions, from one partition up to the copy's own end); the header kept is
    // the one whose CRC-32 is exactly the bank's id, which a wrong guess can't give by chance.
    private static Setup searchResidueEnds(byte[] dll, java.util.List<int[]> headers, long crc, int channels,
                                           List<String> lines) {
        long tries = 0;
        for (int[] place : headers) {
            byte[] header = java.util.Arrays.copyOfRange(dll, place[0], place[0] + place[1]);
            int[][] ends;
            try {
                ends = new VorbisDecoder(channels, 256, 2048, header).residueEnds();
            } catch (RuntimeException e) {
                continue;
            }
            // Every residue's end is tried with every other's (a header with too many choices is skipped).
            int[][] options = new int[ends.length][];
            long combinations = 1;
            for (int i = 0; i < ends.length; i++) {
                int steps = Math.max(1, ends[i][1] / ends[i][2]);
                options[i] = new int[steps];
                for (int s = 0; s < steps; s++) {
                    options[i][s] = (s + 1) * ends[i][2];
                }
                combinations *= steps;
            }
            if (combinations > 2_000_000) {
                continue;
            }
            int[] index = new int[ends.length];
            byte[] trial = header.clone();
            while (true) {
                for (int i = 0; i < ends.length; i++) {
                    writeBits(trial, ends[i][0], 24, options[i][index[i]]);
                }
                tries++;
                if (crc32(trial) == crc) {
                    StringBuilder changed = new StringBuilder();
                    for (int i = 0; i < ends.length; i++) {
                        changed.append(changed.length() == 0 ? "" : ", ").append(ends[i][1]).append(" -> ")
                                .append(options[i][index[i]]);
                    }
                    lines.add(String.format(java.util.Locale.ROOT, "%s: the setup header at byte %d (%d bytes) with its"
                                    + " residue ends %s has CRC-32 %08x = the bank's setup id (%d headers tried in all)",
                            SETUP_FILE, place[0], place[1], changed, crc, tries));
                    return new Setup(trial, 256, 2048, place[0]);
                }
                int i = 0;
                while (i < ends.length && ++index[i] == options[i].length) {
                    index[i] = 0;
                    i++;
                }
                if (i == ends.length) {
                    break;
                }
            }
        }
        lines.add(String.format(java.util.Locale.ROOT, "%s: no header with other residue ends gives CRC-32 %08x either"
                + " (%d tried)", SETUP_FILE, crc, tries));
        return null;
    }

    // Writes a value into data, least significant bit first, from that bit on (Vorbis' packing).
    private static void writeBits(byte[] data, int bit, int count, int value) {
        for (int i = 0; i < count; i++) {
            int at = (bit + i) >> 3;
            int mask = 1 << ((bit + i) & 7);
            if (((value >> i) & 1) == 1) {
                data[at] |= (byte) mask;
            } else {
                data[at] &= (byte) ~mask;
            }
        }
    }

    private static long crc32(byte[] data) {
        CRC32 crc = new CRC32();
        crc.update(data);
        return crc.getValue();
    }

    private static boolean startsWith(byte[] data, int at, byte[] start) {
        if (at + start.length > data.length) {
            return false;
        }
        for (int i = 0; i < start.length; i++) {
            if (data[at + i] != start[i]) {
                return false;
            }
        }
        return true;
    }

    private static byte[] bytes(int... values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) values[i];
        }
        return out;
    }

    private static int indexOf(byte[] data, byte[] mark, int from) {
        outer:
        for (int i = from; i <= data.length - mark.length; i++) {
            for (int j = 0; j < mark.length; j++) {
                if (data[i + j] != mark[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    // Decodes the bank's sample and writes it as a 16-bit PCM WAV at outRate (44100 or 22050).
    public static Result extract(String bankName, String sampleName, Path wav, int outRate, List<String> lines)
            throws IOException {
        long start = System.nanoTime();
        FmodBank bank = FmodBank.open(bankName);
        FmodBank.Sample sample = bank.find(sampleName);
        if (sample == null) {
            throw new IOException("no sample named " + sampleName + " in " + bankName);
        }
        Decoded decoded = decode(bank, sample, lines);
        float[][] pcm = decoded.pcm();
        int filled = decoded.frames();
        int channels = sample.channels;
        Setup setup = decoded.setup();
        int packets = decoded.packets();
        int bad = decoded.badPackets();
        float[][] samples = pcm;
        int frames = filled;
        if (outRate != sample.rate) {
            if (outRate * 2 != sample.rate) {
                throw new IOException("only halving the rate is supported");
            }
            samples = new float[channels][];
            for (int c = 0; c < channels; c++) {
                samples[c] = halve(pcm[c], filled);
            }
            frames = samples[0].length;
        }
        double peak = 0;
        int clipped = 0;
        byte[] bytes = new byte[frames * channels * 2];
        for (int i = 0; i < frames; i++) {
            for (int c = 0; c < channels; c++) {
                float value = samples[c][i];
                peak = Math.max(peak, Math.abs(value));
                int s = Math.round(value * 32767);
                if (s > 32767 || s < -32768) {
                    clipped++;
                    s = Math.max(-32768, Math.min(32767, s));
                }
                int at = (i * channels + c) * 2;
                bytes[at] = (byte) s;
                bytes[at + 1] = (byte) (s >> 8);
            }
        }
        AudioFormat format = new AudioFormat(outRate, 16, channels, true, false);
        Files.createDirectories(wav.toAbsolutePath().getParent());
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(bytes), format, frames),
                AudioFileFormat.Type.WAVE, wav.toFile());
        return new Result(sample.name, sample.rate, channels, sample.frames, sample.seconds(),
                setup.header().length + " bytes at fmod.dll byte " + setup.place() + ", blocks " + setup.shortBlock()
                        + "/" + setup.longBlock(), packets, bad, peak, clipped, wav, Files.size(wav), outRate, channels,
                (System.nanoTime() - start) / 1e6);
    }

    // A sample's decoded samples (per channel, frames long) with the setup header and packet counts.
    record Decoded(float[][] pcm, int frames, Setup setup, int packets, int badPackets) {
    }

    private static final java.util.Map<Long, Setup> SETUPS = new java.util.HashMap<>();

    // Decodes one Vorbis sample of a bank; lines gets the setup search and how the packets ended.
    static Decoded decode(FmodBank bank, FmodBank.Sample sample, List<String> lines) throws IOException {
        String sampleName = sample.name;
        if (!"VORBIS".equals(sample.codec)) {
            throw new IOException(sampleName + " is " + sample.codec + ", not Vorbis");
        }
        byte[] data = bank.read(sample);
        // Many effect clips share one header: it is looked up in fmod.dll once per CRC.
        Setup setup = SETUPS.get(sample.vorbisCrc);
        if (setup == null) {
            setup = findSetup(sample.vorbisCrc, sample.channels, lines);
            if (setup != null) {
                SETUPS.put(sample.vorbisCrc, setup);
            }
        }
        if (setup == null) {
            throw new IOException("no setup header for " + sampleName);
        }
        VorbisDecoder decoder = new VorbisDecoder(sample.channels, setup.shortBlock(), setup.longBlock(), setup.header());
        int channels = sample.channels;
        float[][] pcm = new float[channels][(int) sample.frames + 8192];
        int filled = 0;
        int packets = 0;
        int bad = 0;
        int fit = 0;
        int ranOut = 0;
        long bytesLeft = 0;
        int pos = 0;
        while (pos + 2 <= data.length && filled < sample.frames) {
            int size = (data[pos] & 0xFF) | ((data[pos + 1] & 0xFF) << 8);
            if (size == 0 || pos + 2 + size > data.length) {
                break;
            }
            float[][] out;
            try {
                out = decoder.decode(data, pos + 2, size);
            } catch (RuntimeException e) {
                bad++;
                if (bad <= 3) {
                    lines.add("packet " + packets + " at byte " + pos + " not decoded: " + e);
                }
                out = null;
            }
            pos += 2 + size;
            packets++;
            if (decoder.didLastPacketFit()) {
                fit++;
            }
            long left = decoder.getLastBitsLeft();
            if (left < 0) {
                ranOut++;
            } else {
                bytesLeft += left / 8;
            }
            if (out != null) {
                int count = Math.min(out[0].length, (int) sample.frames - filled);
                for (int c = 0; c < channels; c++) {
                    System.arraycopy(out[c], 0, pcm[c], filled, count);
                }
                filled += count;
            }
        }
        // With the right header every packet's data ends in its last byte; a wrong one runs out or leaves bytes.
        lines.add(fit + " of " + packets + " packets end in their last byte, " + ranOut + " run out early, the rest leave "
                + bytesLeft + " bytes unread in all; " + filled + " frames decoded (the bank says " + sample.frames + ")");
        lines.add(describeSignal(pcm, filled, sample.rate));
        return new Decoded(pcm, filled, setup, packets, bad);
    }

    // Checks that the decoded samples are music, not noise from a wrong header: peak, RMS, the
    // correlation of each sample with the next (music at 44.1 kHz is smooth, near 1; noise is near 0)
    // and the RMS of each 30 s.
    static String describeSignal(float[][] pcm, int frames, int rate) {
        double peak = 0;
        double sum = 0;
        double products = 0;
        int window = rate * 30;
        StringBuilder parts = new StringBuilder();
        double partSum = 0;
        for (int i = 0; i < frames; i++) {
            float left = pcm[0][i];
            peak = Math.max(peak, Math.abs(left));
            sum += left * left;
            partSum += left * left;
            if (i > 0) {
                products += left * pcm[0][i - 1];
            }
            if ((i + 1) % window == 0 || i == frames - 1) {
                int count = (i % window) + 1;
                parts.append(parts.length() == 0 ? "" : " ").append(String.format(java.util.Locale.ROOT, "%.3f",
                        Math.sqrt(partSum / count)));
                partSum = 0;
            }
        }
        double correlation = sum > 0 ? products / sum : 0;
        return String.format(java.util.Locale.ROOT, "decoded signal (left channel, %d Hz): peak %.3f, RMS %.3f,"
                        + " sample-to-next correlation %.3f (music near 1, noise near 0), RMS per 30 s: %s", rate, peak,
                Math.sqrt(sum / Math.max(1, frames)), correlation, parts);
    }

    // Half the rate: a 63-tap low-pass (windowed sinc, cut at a quarter of the input rate) then every
    // second sample, so nothing above the new Nyquist folds back.
    static float[] halve(float[] in, int length) {
        int taps = 63;
        int middle = taps / 2;
        double[] filter = new double[taps];
        double sum = 0;
        for (int i = 0; i < taps; i++) {
            int k = i - middle;
            double sinc = k == 0 ? 0.5 : Math.sin(Math.PI * 0.5 * k) / (Math.PI * k);
            double blackman = 0.42 - 0.5 * Math.cos(2 * Math.PI * i / (taps - 1))
                    + 0.08 * Math.cos(4 * Math.PI * i / (taps - 1));
            filter[i] = sinc * blackman;
            sum += filter[i];
        }
        for (int i = 0; i < taps; i++) {
            filter[i] /= sum;
        }
        float[] out = new float[length / 2];
        for (int o = 0; o < out.length; o++) {
            int centre = o * 2;
            double value = 0;
            for (int i = 0; i < taps; i++) {
                int at = centre + i - middle;
                if (at >= 0 && at < length) {
                    value += in[at] * filter[i];
                }
            }
            out[o] = (float) value;
        }
        return out;
    }
}
