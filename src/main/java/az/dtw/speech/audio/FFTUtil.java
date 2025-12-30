package az.dtw.speech.audio;

import org.jtransforms.fft.DoubleFFT_1D;
import java.util.Arrays;

public class FFTUtil {

    /**
     * Compute magnitude spectrum (length = fftSize/2 + 1).
     * Frame length can be <= fftSize.
     */
    public static double[] magnitudeSpectrum(double[] frame, int fftSize) {
        if (fftSize <= 0) {
            throw new IllegalArgumentException("FFT size must be positive");
        }

        double[] buffer = new double[fftSize * 2];
        Arrays.fill(buffer, 0.0);

        // Copy input frame, zero-pad if necessary
        int copyLength = Math.min(frame.length, fftSize);
        System.arraycopy(frame, 0, buffer, 0, copyLength);

        // Perform FFT
        DoubleFFT_1D fft = new DoubleFFT_1D(fftSize);
        fft.realForwardFull(buffer);

        // Compute magnitude spectrum
        int numBins = fftSize / 2 + 1;
        double[] magnitude = new double[numBins];

        for (int k = 0; k < numBins; k++) {
            int realIdx = 2 * k;
            int imagIdx = realIdx + 1;

            double real = buffer[realIdx];
            double imag = buffer[imagIdx];

            magnitude[k] = Math.sqrt(real * real + imag * imag) / fftSize;
        }

        return magnitude;
    }

    /**
     * Compute power spectrum (magnitude squared)
     */
    public static double[] powerSpectrum(double[] frame, int fftSize) {
        double[] magnitude = magnitudeSpectrum(frame, fftSize);
        double[] power = new double[magnitude.length];

        for (int i = 0; i < magnitude.length; i++) {
            power[i] = magnitude[i] * magnitude[i];
        }

        return power;
    }

    /**
     * Apply window function before FFT
     */
    public static double[] applyWindow(double[] frame, WindowType windowType) {
        double[] windowed = frame.clone();
        double[] window = createWindow(frame.length, windowType);

        for (int i = 0; i < frame.length; i++) {
            windowed[i] *= window[i];
        }

        return windowed;
    }

    public static double[] createWindow(int length, WindowType type) {
        double[] window = new double[length];

        switch (type) {
            case HAMMING:
                for (int i = 0; i < length; i++) {
                    window[i] = 0.54 - 0.46 * Math.cos(2 * Math.PI * i / (length - 1));
                }
                break;

            case HANN:
                for (int i = 0; i < length; i++) {
                    window[i] = 0.5 * (1 - Math.cos(2 * Math.PI * i / (length - 1)));
                }
                break;

            case BLACKMAN:
                for (int i = 0; i < length; i++) {
                    window[i] = 0.42 - 0.5 * Math.cos(2 * Math.PI * i / (length - 1))
                            + 0.08 * Math.cos(4 * Math.PI * i / (length - 1));
                }
                break;

            case RECTANGULAR:
            default:
                Arrays.fill(window, 1.0);
                break;
        }

        return window;
    }

    public enum WindowType {
        HAMMING, HANN, BLACKMAN, RECTANGULAR
    }
}