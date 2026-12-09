package Exile.tools;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Turns short samples of the installed game's FMOD banks into the WAVs of resources/poe/sfx (S03):
// 16-bit PCM, 22 050 Hz, mono. Like the music (MusicExtractor) it runs in plain Java inside the capture
// scenario sfx_extract_check, because the agent loop can't run new Python scripts. Reads the game
// folder, writes only the given WAVs; the game itself plays the WAVs, never a bank.
public final class SfxExtractor {
    public static final int WAV_RATE = 22050;
    // A clip cut short ends with this fade, so the cut is not heard as a click.
    private static final double CUT_FADE_SECONDS = 0.05;
    private static final double MAX_PEAK = 0.99;

    private static final Map<String, FmodBank> BANKS = new HashMap<>();

    // What one extraction did, for the log.
    public record Result(String bank, String sample, int index, int sameName, int rate, int channels, double seconds,
                         int packets, int badPackets, double peak, double kept, Path wav, long bytes) {
    }

    private SfxExtractor() {
    }

    static FmodBank bank(String bankName) throws IOException {
        FmodBank bank = BANKS.get(bankName);
        if (bank == null) {
            bank = FmodBank.open(bankName);
            BANKS.put(bankName, bank);
        }
        return bank;
    }

    // One line per FSB5 block and per sample of a bank (index, name, codec, rate, channels, length).
    public static void list(String bankName, List<String> lines) {
        try {
            FmodBank bank = bank(bankName);
            lines.add(bankName + ": " + bank.size() + " bytes, " + bank.getBlocks());
            List<FmodBank.Sample> samples = bank.getSamples();
            for (int i = 0; i < samples.size(); i++) {
                FmodBank.Sample sample = samples.get(i);
                lines.add(String.format(Locale.ROOT, "%s: #%d %s, %s, %d Hz, %d ch, %.3f s, %d bytes%s", bankName, i,
                        sample.name, sample.codec, sample.rate, sample.channels, sample.seconds(), sample.dataSize,
                        sample.vorbisCrc >= 0 ? String.format(Locale.ROOT, ", setup CRC-32 %08x", sample.vorbisCrc) : ""));
            }
        } catch (IOException | RuntimeException e) {
            lines.add(bankName + ": unreadable: " + e);
        }
    }

    // The first sample of the bank with that name (FMOD keeps no folder, so some names repeat), or null.
    public static FmodBank.Sample find(String bankName, String sampleName) throws IOException {
        return bank(bankName).find(sampleName);
    }

    // How many samples of the bank have that name.
    public static int countNamed(String bankName, String sampleName) throws IOException {
        int count = 0;
        for (FmodBank.Sample sample : bank(bankName).getSamples()) {
            if (sample.name.equalsIgnoreCase(sampleName)) {
                count++;
            }
        }
        return count;
    }

    // Decodes the sample, mixes it to mono, halves 44 100 Hz to 22 050 Hz, cuts it at maxSeconds
    // (with a short fade) and writes it as a 16-bit PCM WAV.
    public static Result extract(String bankName, String sampleName, Path wav, double maxSeconds, List<String> lines)
            throws IOException {
        FmodBank bank = bank(bankName);
        FmodBank.Sample sample = bank.find(sampleName);
        if (sample == null) {
            throw new IOException("no sample named " + sampleName + " in " + bankName);
        }
        MusicExtractor.Decoded decoded = MusicExtractor.decode(bank, sample, lines);
        int frames = decoded.frames();
        float[] mono = new float[frames];
        for (float[] channel : decoded.pcm()) {
            for (int i = 0; i < frames; i++) {
                mono[i] += channel[i] / decoded.pcm().length;
            }
        }
        float[] out;
        if (sample.rate == WAV_RATE) {
            out = mono;
        } else if (sample.rate == WAV_RATE * 2) {
            out = MusicExtractor.halve(mono, frames);
        } else {
            throw new IOException(sampleName + " is at " + sample.rate + " Hz: only 44 100 and 22 050 Hz are handled");
        }
        int keep = Math.min(out.length, (int) Math.round(maxSeconds * WAV_RATE));
        if (keep < out.length) {
            int fade = (int) (CUT_FADE_SECONDS * WAV_RATE);
            for (int i = Math.max(0, keep - fade); i < keep; i++) {
                out[i] *= (keep - i) / (float) fade;
            }
        }
        double peak = 0;
        for (int i = 0; i < keep; i++) {
            peak = Math.max(peak, Math.abs(out[i]));
        }
        // A few samples decode just past full scale (the swings peak at 1.05): the whole clip is
        // turned down to fit rather than clipped.
        float scale = peak > MAX_PEAK ? (float) (MAX_PEAK / peak) : 1;
        if (scale < 1) {
            lines.add(String.format(Locale.ROOT, "peak %.3f over %.2f: the clip is scaled by %.3f", peak, MAX_PEAK, scale));
        }
        byte[] bytes = new byte[keep * 2];
        for (int i = 0; i < keep; i++) {
            int s = Math.max(-32768, Math.min(32767, Math.round(out[i] * scale * 32767)));
            bytes[2 * i] = (byte) s;
            bytes[2 * i + 1] = (byte) (s >> 8);
        }
        AudioFormat format = new AudioFormat(WAV_RATE, 16, 1, true, false);
        Files.createDirectories(wav.toAbsolutePath().getParent());
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(bytes), format, keep),
                AudioFileFormat.Type.WAVE, wav.toFile());
        return new Result(bankName, sample.name, bank.getSamples().indexOf(sample), countNamed(bankName, sampleName),
                sample.rate, sample.channels, sample.seconds(), decoded.packets(), decoded.badPackets(), peak,
                keep / (double) WAV_RATE, wav, Files.size(wav));
    }
}
