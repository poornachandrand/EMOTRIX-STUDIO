package com.emotrix.facial;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;

/**
 * Haar-cascade face detection with OpenCV. The cascade XML (haarcascade_frontalface_default.xml, shipped with
 * OpenCV) must be supplied via EMOTRIX_CASCADE_PATH. Frames are processed in memory and never saved.
 */
public final class FaceDetectionService {
    private final CascadeClassifier cascade;

    private FaceDetectionService(CascadeClassifier c) { this.cascade = c; }

    public static void loadNative() { nu.pattern.OpenCV.loadLocally(); }

    public static FaceDetectionService create(Path cascadePath) {
        if (cascadePath == null || !Files.isRegularFile(cascadePath))
            throw new IllegalStateException("Cascade file not found. Set EMOTRIX_CASCADE_PATH to haarcascade_frontalface_default.xml");
        CascadeClassifier c = new CascadeClassifier(cascadePath.toString());
        if (c.empty()) throw new IllegalStateException("Could not load cascade: " + cascadePath);
        return new FaceDetectionService(c);
    }

    public List<Rect> detect(Mat bgrFrame) {
        Mat gray = new Mat();
        Imgproc.cvtColor(bgrFrame, gray, Imgproc.COLOR_BGR2GRAY);
        Imgproc.equalizeHist(gray, gray);
        MatOfRect faces = new MatOfRect();
        cascade.detectMultiScale(gray, faces, 1.1, 5, 0, new Size(60, 60), new Size());
        gray.release();
        List<Rect> out = new ArrayList<>(faces.toList());
        faces.release();
        return out;
    }

    /** Crops the face and resizes to 64x64 grayscale floats (0-255) for the expression model. */
    public static float[] crop64(Mat bgrFrame, Rect face) {
        Mat gray = new Mat(), roi, small = new Mat();
        Imgproc.cvtColor(bgrFrame, gray, Imgproc.COLOR_BGR2GRAY);
        Rect r = new Rect(Math.max(0, face.x), Math.max(0, face.y),
                Math.min(face.width, gray.cols() - Math.max(0, face.x)), Math.min(face.height, gray.rows() - Math.max(0, face.y)));
        roi = new Mat(gray, r);
        Imgproc.resize(roi, small, new Size(64, 64));
        byte[] bytes = new byte[64 * 64];
        small.get(0, 0, bytes);
        float[] out = new float[64 * 64];
        for (int i = 0; i < out.length; i++) out[i] = bytes[i] & 0xFF;
        gray.release(); roi.release(); small.release();
        return out;
    }
}
