package az.dtw.speech.audio;

import javax.sound.sampled.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class AudioLoader {

    /**
     * Load WAV (PCM) and return mono normalized samples (-1..1).
     * Does NOT apply automatic normalization unless requested.
     */
    public static double[] loadWavMono(String path) throws Exception {
        return loadWavMono(path, false);
    }

    public static double[] loadWavMono(String path, boolean normalize) throws Exception {
        File file = new File(path);
        if (!file.exists()) {
            throw new FileNotFoundException("Audio file not found: " + path);
        }

        try (AudioInputStream ais = AudioSystem.getAudioInputStream(file)) {
            AudioFormat base = ais.getFormat();

            // Convert to PCM_SIGNED 16-bit little endian for consistency
            AudioFormat target = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    base.getSampleRate(),
                    16,
                    base.getChannels(),
                    base.getChannels() * 2,
                    base.getSampleRate(),
                    false
            );

            try (AudioInputStream din = AudioSystem.getAudioInputStream(target, ais)) {
                return readAllSamplesAsMono(din, target, normalize);
            }
        }
    }

    private static double[] readAllSamplesAsMono(AudioInputStream din, AudioFormat fmt, boolean normalize)
            throws IOException {
        int channels = fmt.getChannels();
        int bytesPerSample = 2; // 16-bit
        int bytesPerFrame = channels * bytesPerSample;

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int r;
        while ((r = din.read(buf)) > 0) {
            baos.write(buf, 0, r);
        }

        byte[] bytes = baos.toByteArray();
        int totalSamples = bytes.length / bytesPerFrame;

        if (totalSamples == 0) {
            return new double[0];
        }

        double[] out = new double[totalSamples];
        ByteBuffer bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);

        // Mix to mono and convert to [-1, 1]
        for (int i = 0; i < totalSamples; i++) {
            double sum = 0.0;
            for (int ch = 0; ch < channels; ch++) {
                short s = bb.getShort();
                sum += s / 32768.0; // Convert to -1..1
            }
            out[i] = sum / channels; // Average to mono
        }

        // Only normalize if requested
        if (normalize) {
            normalizeAudio(out);
        }

        return out;
    }

    private static void normalizeAudio(double[] audio) {
        // Find the maximum absolute value
        double max = 0.0;
        for (double sample : audio) {
            double abs = Math.abs(sample);
            if (abs > max) {
                max = abs;
            }
        }

        // Normalize if max is greater than a threshold
        if (max > 1e-12) {
            double scale = 0.99 / max; // Leave some headroom
            for (int i = 0; i < audio.length; i++) {
                audio[i] *= scale;
            }
        }
    }

    /**
     * Load with automatic detection and conversion
     */
    public static double[] loadAudioAsMono(String path) throws Exception {
        File file = new File(path);
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(file)) {
            AudioFormat baseFormat = ais.getFormat();

            // Convert to common format if needed
            AudioFormat targetFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    baseFormat.getSampleRate(),
                    16,
                    1, // MONO
                    2, // 2 bytes per frame (16-bit mono)
                    baseFormat.getSampleRate(),
                    false
            );

            // If already in correct format, use directly
            if (!baseFormat.matches(targetFormat)) {
                ais.close();
                // Reopen with conversion
                try (AudioInputStream ais2 = AudioSystem.getAudioInputStream(file)) {
                    try (AudioInputStream converted = AudioSystem.getAudioInputStream(targetFormat, ais2)) {
                        return readRawSamples(converted);
                    }
                }
            } else {
                return readRawSamples(ais);
            }
        }
    }

    private static double[] readRawSamples(AudioInputStream ais) throws IOException {
        int bytesPerSample = ais.getFormat().getSampleSizeInBits() / 8;
        int frameSize = ais.getFormat().getFrameSize();
        int channels = ais.getFormat().getChannels();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int bytesRead;
        while ((bytesRead = ais.read(buffer)) != -1) {
            baos.write(buffer, 0, bytesRead);
        }

        byte[] audioBytes = baos.toByteArray();
        int numSamples = audioBytes.length / (channels * bytesPerSample);
        double[] samples = new double[numSamples];

        ByteBuffer bb = ByteBuffer.wrap(audioBytes);

        // Set byte order based on format
        if (ais.getFormat().isBigEndian()) {
            bb.order(ByteOrder.BIG_ENDIAN);
        } else {
            bb.order(ByteOrder.LITTLE_ENDIAN);
        }

        for (int i = 0; i < numSamples; i++) {
            double sum = 0.0;
            for (int ch = 0; ch < channels; ch++) {
                short sample;
                if (bytesPerSample == 2) {
                    sample = bb.getShort();
                } else if (bytesPerSample == 1) {
                    // 8-bit audio is usually unsigned
                    sample = (short) ((bb.get() & 0xFF) - 128);
                    sample = (short) (sample * 256); // Scale to 16-bit range
                } else {
                    // For other bit depths, read as bytes
                    sample = bb.getShort(); // Default handling
                }
                sum += sample / 32768.0;
            }
            samples[i] = sum / channels;
        }

        return samples;
    }
}