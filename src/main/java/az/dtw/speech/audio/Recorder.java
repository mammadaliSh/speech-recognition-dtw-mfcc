package az.dtw.speech.audio;

import javax.sound.sampled.*;
import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class Recorder {
    private final AudioFormat format = new AudioFormat(16000f, 16, 1, true, false);
    private TargetDataLine line;
    private Thread writerThread;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final File outFile;

    public Recorder(String outPath) {
        this.outFile = new File(outPath);
    }

    public void startRecording() throws LineUnavailableException, IOException {
        if (running.get()) {
            throw new IllegalStateException("Already recording");
        }

        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        if (!AudioSystem.isLineSupported(info)) {
            throw new LineUnavailableException("Microphone not supported");
        }

        line = (TargetDataLine) AudioSystem.getLine(info);
        line.open(format);
        line.start();
        running.set(true);

        writerThread = new Thread(() -> {
            try (AudioInputStream ais = new AudioInputStream(line)) {
                System.out.println("Recording started to: " + outFile.getAbsolutePath());
                AudioSystem.write(ais, AudioFileFormat.Type.WAVE, outFile);
                System.out.println("Recording saved successfully");
            } catch (IOException e) {
                System.err.println("Recording error: " + e.getMessage());
                e.printStackTrace();
            } finally {
                // Ensure line is closed
                if (line != null && line.isOpen()) {
                    line.close();
                }
                running.set(false);
            }
        }, "Recorder-Writer");

        writerThread.setDaemon(true);
        writerThread.start();
    }

    public void stopRecording() {
        if (!running.get()) {
            return;
        }

        running.set(false);

        // Stop the line - this will cause AudioSystem.write() to complete
        if (line != null && line.isOpen()) {
            line.stop();
            // Don't close here - let writer thread close it
        }

        // Wait for writer thread to finish writing
        if (writerThread != null) {
            try {
                writerThread.join(5000); // 5 second timeout
                if (writerThread.isAlive()) {
                    System.err.println("Warning: Recording thread did not finish in time");
                    writerThread.interrupt();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("Interrupted while stopping recording");
            }
        }
    }

    public boolean isRecording() {
        return running.get();
    }

    public void close() {
        stopRecording();
    }
}