package az.dtw.speech.audio;

public class MelFilterBank {
    private final int numFilters;
    private final int fftSize;
    private final double sampleRate;
    private final double[][] filters;
    private final int numBins;

    public MelFilterBank(int numFilters, int fftSize, double sampleRate) {
        this.numFilters = numFilters;
        this.fftSize = fftSize;
        this.sampleRate = sampleRate;
        this.numBins = fftSize / 2 + 1;
        this.filters = new double[numFilters][numBins];
        buildMelFilters();
    }

    private void buildMelFilters() {
        // Convert frequency range to mel scale
        double minMel = hzToMel(0);
        double maxMel = hzToMel(sampleRate / 2.0);

        // Create equally spaced points in mel scale
        double[] melPoints = new double[numFilters + 2];
        for (int i = 0; i < melPoints.length; i++) {
            melPoints[i] = minMel + i * (maxMel - minMel) / (numFilters + 1);
        }

        // Convert mel points back to Hz
        double[] hzPoints = new double[melPoints.length];
        for (int i = 0; i < hzPoints.length; i++) {
            hzPoints[i] = melToHz(melPoints[i]);
        }

        // Convert Hz points to FFT bin indices
        int[] binIndices = new int[hzPoints.length];
        for (int i = 0; i < hzPoints.length; i++) {
            binIndices[i] = (int) Math.floor((fftSize + 1) * hzPoints[i] / sampleRate);
            binIndices[i] = Math.max(0, Math.min(binIndices[i], numBins - 1));
        }

        // Build triangular filters
        for (int filterIdx = 0; filterIdx < numFilters; filterIdx++) {
            int left = binIndices[filterIdx];
            int center = binIndices[filterIdx + 1];
            int right = binIndices[filterIdx + 2];

            // Rising slope
            if (center > left) {
                double slope = 1.0 / (center - left);
                for (int bin = left; bin < center; bin++) {
                    filters[filterIdx][bin] = (bin - left) * slope;
                }
            }

            // Falling slope
            if (right > center) {
                double slope = 1.0 / (right - center);
                for (int bin = center; bin < right; bin++) {
                    filters[filterIdx][bin] = 1.0 - (bin - center) * slope;
                }
            }

            // Ensure filter sums to approximately 1 for energy preservation
            normalizeFilter(filterIdx);
        }
    }

    private void normalizeFilter(int filterIdx) {
        double sum = 0.0;
        for (int bin = 0; bin < numBins; bin++) {
            sum += filters[filterIdx][bin];
        }

        if (sum > 1e-12) {
            for (int bin = 0; bin < numBins; bin++) {
                filters[filterIdx][bin] /= sum;
            }
        }
    }

    public double[] apply(double[] powerSpectrum) {
        if (powerSpectrum.length != numBins) {
            throw new IllegalArgumentException(
                    String.format("Power spectrum length (%d) must equal numBins (%d)",
                            powerSpectrum.length, numBins)
            );
        }

        double[] melEnergies = new double[numFilters];

        for (int filterIdx = 0; filterIdx < numFilters; filterIdx++) {
            double energy = 0.0;
            for (int bin = 0; bin < numBins; bin++) {
                energy += powerSpectrum[bin] * filters[filterIdx][bin];
            }
            melEnergies[filterIdx] = Math.max(energy, 1e-12);
        }

        return melEnergies;
    }

    private static double hzToMel(double hz) {
        return 2595.0 * Math.log10(1.0 + hz / 700.0);
    }

    private static double melToHz(double mel) {
        return 700.0 * (Math.pow(10.0, mel / 2595.0) - 1.0);
    }

    /** Get the number of filters */
    public int getNumFilters() {
        return numFilters;
    }

    /** Get the number of FFT bins */
    public int getNumBins() {
        return numBins;
    }
}