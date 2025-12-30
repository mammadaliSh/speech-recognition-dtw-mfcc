//package az.dtw.speech.verify;
//
//import az.dtw.speech.audio.MFCCExtractor;
//import az.dtw.speech.dtw.DTWService;
//import az.dtw.speech.model.SpeakerModel;
//
//public class VerificationService {
//
//    private MFCCExtractor mfcc = new MFCCExtractor();
//    private DTWService dtw = new DTWService();
//
//    public boolean verify(double[] samples, SpeakerModel model) {
//        double[][] mf = mfcc.extract(samples);
//        double score = dtw.calculate(model.meanMfcc, mf);
//        return score < model.threshold;
//    }
//}
