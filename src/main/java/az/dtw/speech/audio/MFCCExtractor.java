package az.dtw.speech.audio;

import org.jtransforms.dct.DoubleDCT_1D;
import org.jtransforms.fft.DoubleFFT_1D;
import java.util.Arrays;

public class MFCCExtractor {
    private static final int DEFAULT_SAMPLE_RATE = 16000;
    private static final int FRAME_SIZE = 512;
    private static final int HOP_SIZE = 256;
    private static final int NUM_FILTERS = 26;
    private static final int NUM_CEPS = 13;
    private static final double PRE_EMPHASIS = 0.97;
    private static final double LIFTER_COEFF = 22.0;

    private final MelFilterBank melBank;
    private final double[] window;
    private final int sampleRate;

    public MFCCExtractor() {
        this(DEFAULT_SAMPLE_RATE);
    }

    public MFCCExtractor(int sampleRate) {
        this.sampleRate = sampleRate;
        this.melBank = new MelFilterBank(NUM_FILTERS, FRAME_SIZE, sampleRate);
        this.window = computeHammingWindow(FRAME_SIZE);
    }

    private double[] computeHammingWindow(int size) {
        double[] window = new double[size];
        for (int i = 0; i < size; i++) {
            window[i] = 0.54 - 0.46 * Math.cos(2 * Math.PI * i / (size - 1));
        }
        return window;
    }

    /** Extract MFCCs for a single frame */
    public double[] extractFrame(double[] frame) {
        // Ensure frame is the right size
        double[] processedFrame = new double[FRAME_SIZE];
        if (frame.length < FRAME_SIZE) {
            Arrays.fill(processedFrame, 0.0);
            System.arraycopy(frame, 0, processedFrame, 0, frame.length);
        } else if (frame.length > FRAME_SIZE) {
            System.arraycopy(frame, 0, processedFrame, 0, FRAME_SIZE);
        } else {
            processedFrame = frame.clone();
        }

        // Apply pre-emphasis with proper boundary handling
        applyPreEmphasis(processedFrame);

        // Apply window
        applyWindow(processedFrame);

        // Compute power spectrum
        double[] powerSpectrum = computePowerSpectrum(processedFrame);

        // Apply Mel filter bank
        double[] melEnergies = melBank.apply(powerSpectrum);

        // Convert to log domain
        for (int i = 0; i < melEnergies.length; i++) {
            melEnergies[i] = Math.log(melEnergies[i] + 1e-12); // Add small epsilon
        }

        // Apply DCT (MFCC calculation)
        double[] mfcc = applyDCT(melEnergies);

        // Keep only first N coefficients
        double[] result = new double[NUM_CEPS];
        System.arraycopy(mfcc, 0, result, 0, Math.min(NUM_CEPS, mfcc.length));

        // Optional: Apply liftering (emphasize higher coefficients)
        applyLiftering(result);

        return result;
    }

    private void applyPreEmphasis(double[] frame) {
        // Process from end to beginning to avoid overwriting values
        for (int i = frame.length - 1; i > 0; i--) {
            frame[i] = frame[i] - PRE_EMPHASIS * frame[i - 1];
        }
        // Handle first sample (can't apply pre-emphasis)
        frame[0] = frame[0] * (1 - PRE_EMPHASIS);
    }

    private void applyWindow(double[] frame) {
        for (int i = 0; i < FRAME_SIZE; i++) {
            frame[i] *= window[i];
        }
    }

    private double[] computePowerSpectrum(double[] frame) {
        // Compute FFT
        double[] fftBuffer = new double[FRAME_SIZE * 2];
        System.arraycopy(frame, 0, fftBuffer, 0, FRAME_SIZE);

        DoubleFFT_1D fft = new DoubleFFT_1D(FRAME_SIZE);
        fft.realForwardFull(fftBuffer);

        // Compute power spectrum (only first N/2 + 1 bins)
        int numBins = FRAME_SIZE / 2 + 1;
        double[] powerSpectrum = new double[numBins];

        for (int k = 0; k < numBins; k++) {
            int idx = k * 2;
            double real = fftBuffer[idx];
            double imag = fftBuffer[idx + 1];
            double magnitude = Math.sqrt(real * real + imag * imag);
            powerSpectrum[k] = magnitude * magnitude / FRAME_SIZE;
        }

        return powerSpectrum;
    }

    private double[] applyDCT(double[] melLogEnergies) {
        int n = melLogEnergies.length;
        double[] dctResult = Arrays.copyOf(melLogEnergies, n);

        DoubleDCT_1D dct = new DoubleDCT_1D(n);
        dct.forward(dctResult, true);

        // Apply scaling factor (√(2/N) for orthonormal DCT-II)
        double scale = Math.sqrt(2.0 / n);
        for (int i = 0; i < n; i++) {
            dctResult[i] *= scale;
        }

        return dctResult;
    }

    private void applyLiftering(double[] mfcc) {
        for (int i = 0; i < mfcc.length; i++) {
            double lift = 1.0 + (LIFTER_COEFF / 2.0) * Math.sin(Math.PI * i / LIFTER_COEFF);
            mfcc[i] *= lift;
        }
    }

    /** Extract MFCCs for entire signal with overlapping frames */
    public double[][] extractAll(double[] signal) {
        if (signal == null || signal.length == 0) {
            return new double[0][NUM_CEPS];
        }

        int numFrames;
        if (signal.length < FRAME_SIZE) {
            numFrames = 1;
        } else {
            numFrames = 1 + (signal.length - FRAME_SIZE) / HOP_SIZE;
        }

        double[][] mfccs = new double[numFrames][NUM_CEPS];

        for (int frameIdx = 0; frameIdx < numFrames; frameIdx++) {
            int start = frameIdx * HOP_SIZE;
            int end = Math.min(start + FRAME_SIZE, signal.length);

            double[] frame = new double[FRAME_SIZE];
            Arrays.fill(frame, 0.0);

            // Extract frame with zero-padding if needed
            int length = end - start;
            if (length > 0) {
                System.arraycopy(signal, start, frame, 0, length);
            }

            mfccs[frameIdx] = extractFrame(frame);
        }

        return mfccs;
    }

    /**
     * Extract delta coefficients (first derivatives)
     */
    public double[][] computeDeltaCoefficients(double[][] mfccs) {
        int numFrames = mfccs.length;
        int numCoeffs = mfccs[0].length;

        double[][] deltas = new double[numFrames][numCoeffs];

        // Simple first difference with edge handling
        for (int t = 0; t < numFrames; t++) {
            for (int c = 0; c < numCoeffs; c++) {
                if (t == 0) {
                    // First frame: forward difference
                    deltas[t][c] = mfccs[Math.min(t + 1, numFrames - 1)][c] - mfccs[t][c];
                } else if (t == numFrames - 1) {
                    // Last frame: backward difference
                    deltas[t][c] = mfccs[t][c] - mfccs[t - 1][c];
                } else {
                    // Central difference
                    deltas[t][c] = (mfccs[t + 1][c] - mfccs[t - 1][c]) / 2.0;
                }
            }
        }

        return deltas;
    }

    /**
     * Extract delta-delta coefficients (second derivatives)
     */
    public double[][] computeDeltaDeltaCoefficients(double[][] mfccs) {
        double[][] deltas = computeDeltaCoefficients(mfccs);
        return computeDeltaCoefficients(deltas);
    }

    /**
     * Extract MFCCs with delta and delta-delta features
     * Returns concatenated feature vector for each frame
     */
    public double[][] extractWithDeltas(double[] signal) {
        double[][] mfccs = extractAll(signal);
        double[][] deltas = computeDeltaCoefficients(mfccs);
        double[][] deltaDeltas = computeDeltaDeltaCoefficients(mfccs);

        int numFrames = mfccs.length;
        int numFeatures = mfccs[0].length * 3; // MFCC + delta + delta-delta

        double[][] features = new double[numFrames][numFeatures];

        for (int t = 0; t < numFrames; t++) {
            int idx = 0;

            // Copy MFCCs
            System.arraycopy(mfccs[t], 0, features[t], idx, mfccs[t].length);
            idx += mfccs[t].length;

            // Copy deltas
            System.arraycopy(deltas[t], 0, features[t], idx, deltas[t].length);
            idx += deltas[t].length;

            // Copy delta-deltas
            System.arraycopy(deltaDeltas[t], 0, features[t], idx, deltaDeltas[t].length);
        }

        return features;
    }

    /** Getter for frame size */
    public int getFrameSize() {
        return FRAME_SIZE;
    }

    /** Getter for hop size */
    public int getHopSize() {
        return HOP_SIZE;
    }
}