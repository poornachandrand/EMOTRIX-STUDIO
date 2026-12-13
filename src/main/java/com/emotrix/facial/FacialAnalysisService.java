package com.emotrix.facial;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.opencv.core.Mat;
import org.opencv.core.Rect;

/** Combines face detection with the optional expression model. Without a model it reports detection only. */
public final class FacialAnalysisService {
    public record FaceReading(int facesDetected, Optional<ExpressionResult> expression, boolean modelAvailable, String note, Optional<Rect> faceBox) {
        public FaceReading(int facesDetected, Optional<ExpressionResult> expression, boolean modelAvailable, String note) {
            this(facesDetected, expression, modelAvailable, note, Optional.empty());
        }
    }

    private final FaceDetectionService detector;
    private final ExpressionClassifier classifier;

    public FacialAnalysisService(FaceDetectionService detector, ExpressionClassifier classifier) {
        this.detector = detector;
        this.classifier = classifier;
    }

    public static FacialAnalysisService fromEnvironment() {
        FaceDetectionService.loadNative();
        String cascade = System.getenv("EMOTRIX_CASCADE_PATH");
        String model = System.getenv("EMOTRIX_FER_MODEL_PATH");
        FaceDetectionService d = FaceDetectionService.create(cascade == null ? null : Path.of(cascade));
        ExpressionClassifier c = OnnxExpressionClassifier.tryLoad(model == null ? null : Path.of(model));
        return new FacialAnalysisService(d, c);
    }

    public ExpressionClassifier classifier() { return classifier; }

    public List<Rect> detect(Mat frame) { return detector.detect(frame); }

    public FaceReading analyzeFrame(Mat frame, boolean detectFaces) {
        List<Rect> faces = detectFaces ? detector.detect(frame) : List.of();
        return analyze(frame, faces);
    }

    public FaceReading analyze(Mat frame, List<Rect> faces) {
        if (faces.isEmpty()) {
            return new FaceReading(0, Optional.empty(), classifier.available(), "No face detected.", Optional.empty());
        }
        Rect biggest = faces.stream().max(Comparator.comparingInt(r -> r.width * r.height)).get();
        if (!classifier.available()) {
            return new FaceReading(faces.size(), Optional.empty(), false, classifier.statusMessage(), Optional.of(biggest));
        }
        return new FaceReading(
                faces.size(),
                classifier.classify(FaceDetectionService.crop64(frame, biggest)),
                true,
                ExpressionResult.DISCLAIMER,
                Optional.of(biggest)
        );
    }
}