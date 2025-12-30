package az.dtw.speech.dtw;

public class DTW {

    /** Euclidean distance between two feature vectors */
    private static double euclid(double[] a, double[] b) {
        double s = 0;
        int n = Math.min(a.length, b.length);
        for (int i = 0; i < n; i++) {
            double d = a[i] - b[i];
            s += d * d;
        }
        // If dims differ, account remaining (rare)
        if (a.length != b.length) {
            int longer = a.length > b.length ? a.length : b.length;
            for (int i = n; i < longer; i++) {
                double v = (a.length > b.length) ? a[i] : b[i];
                s += v * v;
            }
        }
        return Math.sqrt(s);
    }

    /** Standard 2D DTW for sequences of vectors: a.length = N frames, b.length = M frames */
    public static double computeSequence(double[][] a, double[][] b) {
        if (a == null || b == null) return Double.MAX_VALUE;
        int n = a.length;
        int m = b.length;
        if (n == 0 || m == 0) return Double.MAX_VALUE;

        double[][] dp = new double[n][m];

        dp[0][0] = euclid(a[0], b[0]);

        for (int i = 1; i < n; i++) dp[i][0] = dp[i-1][0] + euclid(a[i], b[0]);
        for (int j = 1; j < m; j++) dp[0][j] = dp[0][j-1] + euclid(a[0], b[j]);

        for (int i = 1; i < n; i++) {
            for (int j = 1; j < m; j++) {
                double cost = euclid(a[i], b[j]);
                double minPrev = Math.min(dp[i-1][j], Math.min(dp[i][j-1], dp[i-1][j-1]));
                dp[i][j] = cost + minPrev;
            }
        }
        return dp[n-1][m-1];
    }

    /** Backwards-compatible scalar DTW (keeps previous behavior) */
    public static double compute(double[] a, double[] b) {
        int n = a.length, m = b.length;
        double[][] dp = new double[n][m];

        dp[0][0] = Math.abs(a[0] - b[0]);

        for (int i = 1; i < n; i++)
            dp[i][0] = dp[i-1][0] + Math.abs(a[i] - b[0]);

        for (int j = 1; j < m; j++)
            dp[0][j] = dp[0][j-1] + Math.abs(a[0] - b[j]);

        for (int i = 1; i < n; i++)
            for (int j = 1; j < m; j++)
                dp[i][j] = Math.abs(a[i] - b[j]) +
                        Math.min(dp[i-1][j], Math.min(dp[i][j-1], dp[i-1][j-1]));

        return dp[n-1][m-1];
    }
}
