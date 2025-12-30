package az.dtw.speech.dtw;

import az.dtw.speech.audio.AudioLoader;
import az.dtw.speech.audio.MFCCExtractor;

import java.io.File;
import java.util.*;

public class DatasetLoader {

    /** Loads all WAVs under baseDir/<label>/*.wav and returns sequences per label. */
    public static Map<String, List<double[][]>> loadDataset(String baseDir) {
        Map<String, List<double[][]>> data = new HashMap<>();
        File root = new File(baseDir);
        if (!root.exists() || !root.isDirectory())
            return data;

        MFCCExtractor extractor = new MFCCExtractor(16000);

        for (File labelDir : Objects.requireNonNull(root.listFiles())) {
            if (!labelDir.isDirectory())
                continue;

            List<double[][]> list = new ArrayList<>();

            for (File wav : Objects.requireNonNull(labelDir.listFiles())) {
                if (!wav.getName().toLowerCase().endsWith(".wav"))
                    continue;

                try {
                    double[] samples = AudioLoader.loadWavMono(wav.getPath());
                    double[][] mfccSeq = extractor.extractAll(samples);

                    if (mfccSeq != null && mfccSeq.length > 0)
                        list.add(mfccSeq);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
            if (!list.isEmpty())
                data.put(labelDir.getName(), list);
        }
        return data;
    }
}
