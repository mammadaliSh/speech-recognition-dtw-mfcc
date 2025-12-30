package az.dtw.speech.ui;

import az.dtw.speech.audio.AudioLoader;
import az.dtw.speech.audio.MFCCExtractor;
import az.dtw.speech.audio.Recorder;
import az.dtw.speech.dtw.DatasetLoader;
import az.dtw.speech.dtw.DTW;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;

import java.io.File;
import java.util.List;
import java.util.Map;

public class MainController {

    @FXML private Label lblResult;
    @FXML private BarChart<String, Number> barChart;

    private final Recorder recorder = new Recorder("record.wav");
    private final File recordedFile = new File("record.wav");

    @FXML
    public void initialize() {
        lblResult.setText("Press Record to Start!");
    }

    @FXML
    public void onRecordClick() {
        new Thread(() -> {
            try {
                Platform.runLater(() -> lblResult.setText("Recording..."));
                recorder.startRecording();
                Thread.sleep(2000); // 2 seconds
                recorder.stopRecording();
                Platform.runLater(() -> lblResult.setText("Recording done!"));
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> lblResult.setText("Error: " + e.getMessage()));
            }
        }, "UI-Record-Thread").start();
    }

    @FXML
    public void onAnalyzeClick() {
        new Thread(() -> {
            try {
                Platform.runLater(() -> lblResult.setText("Analyzing..."));

                // load recorded audio
                double[] samples = AudioLoader.loadWavMono("record.wav");

                // extract MFCC sequence
                MFCCExtractor mfcc = new MFCCExtractor(16000);
                double[][] currentSeq = mfcc.extractAll(samples);

                // load dataset (sequences)
                Map<String, List<double[][]>> dataset = DatasetLoader.loadDataset("dataset");

                String bestWord = "";
                double bestDist = Double.MAX_VALUE;

                XYChart.Series<String, Number> dataSeries = new XYChart.Series<>();
                dataSeries.setName("avg dist");

                for (String label : dataset.keySet()) {
                    double avg = 0;
                    List<double[][]> list = dataset.get(label);
                    for (double[][] sampleSeq : list) {
                        double dist = DTW.computeSequence(currentSeq, sampleSeq);
                        avg += dist;
                    }
                    avg /= list.size();
                    dataSeries.getData().add(new XYChart.Data<>(label, avg));
                    if (avg < bestDist) {
                        bestDist = avg;
                        bestWord = label;
                    }
                }

                final String resultWord = bestWord;
                Platform.runLater(() -> {
                    barChart.getData().clear();
                    barChart.getData().add(dataSeries);
                    lblResult.setText(resultWord.isEmpty() ? "No data" : "Prediction: " + resultWord.toUpperCase());
                });

            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> lblResult.setText("Error: " + e.getMessage()));
            }
        }, "UI-Analyze-Thread").start();
    }

    @FXML
    public void onSaveZero() { saveRecording("sifir"); }
    @FXML
    public void onSaveBir()  { saveRecording("bir"); }
    @FXML
    public void onSaveIki()  { saveRecording("iki"); }

    private void saveRecording(String word) {
        try {
            File datasetDir = new File("dataset/" + word);
            if (!datasetDir.exists()) datasetDir.mkdirs();
            File source = recordedFile;
            String fileName = word + "_" + System.currentTimeMillis() + ".wav";
            File dest = new File(datasetDir, fileName);
            java.nio.file.Files.copy(source.toPath(), dest.toPath());
            Platform.runLater(() -> lblResult.setText("Saved: " + fileName));
        } catch (Exception e) {
            e.printStackTrace();
            Platform.runLater(() -> lblResult.setText("Save ERROR!"));
        }
    }
}
