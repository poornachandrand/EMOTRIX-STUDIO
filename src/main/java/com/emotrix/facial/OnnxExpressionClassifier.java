package com.emotrix.facial;

import ai.onnxruntime.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Runs the public FER+ model (emotion-ferplus-8.onnx, 64x64 grayscale input, 8 output logits in the order
 * neutral, happiness, surprise, sadness, anger, disgust, fear, contempt). The model file is NOT bundled; place it
 * at EMOTRIX_FER_MODEL_PATH. This class has not been executed against the real model in the build environment.
 * Disgust and contempt are reported as "Uncertain" because EMOTRIX does not offer those categories.
 * Predictions below 0.5 confidence are also reported as "Uncertain".
 */
public final class OnnxExpressionClassifier implements ExpressionClassifier {
    private static final String[] RAW = {"Neutral", "Happy", "Surprised", "Sad", "Angry", "Uncertain", "Fearful", "Uncertain"};
    private final OrtEnvironment env;
    private final OrtSession session;
    private final String inputName;

    private OnnxExpressionClassifier(OrtEnvironment env, OrtSession session) {
        this.env = env; this.session = session; this.inputName = session.getInputNames().iterator().next();
    }

    public static ExpressionClassifier tryLoad(Path model) {
        if (model == null || !Files.isRegularFile(model))
            return new UnavailableExpressionClassifier("model file not found; set EMOTRIX_FER_MODEL_PATH to emotion-ferplus-8.onnx");
        try {
            OrtEnvironment env = OrtEnvironment.getEnvironment();
            return new OnnxExpressionClassifier(env, env.createSession(model.toString(), new OrtSession.SessionOptions()));
        } catch (Exception | LinkageError e) {
            return new UnavailableExpressionClassifier("could not load model: " + e.getMessage());
        }
    }

    @Override public boolean available() { return true; }
    @Override public String statusMessage() { return "FER+ expression model loaded (local inference)."; }

    @Override
    public Optional<ExpressionResult> classify(float[] gray) {
        if (gray == null || gray.length != 64 * 64) return Optional.empty();
        float[][][][] input = new float[1][1][64][64];
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) input[0][0][y][x] = gray[y * 64 + x];
        try (OnnxTensor t = OnnxTensor.createTensor(env, input);
             OrtSession.Result res = session.run(Map.of(inputName, t))) {
            float[] logits = ((float[][]) res.get(0).getValue())[0];
            double max = Double.NEGATIVE_INFINITY;
            for (float f : logits) max = Math.max(max, f);
            double sum = 0; double[] p = new double[logits.length];
            for (int i = 0; i < p.length; i++) { p[i] = Math.exp(logits[i] - max); sum += p[i]; }
            int best = 0;
            Map<String, Double> scores = new LinkedHashMap<>();
            for (int i = 0; i < p.length; i++) {
                p[i] /= sum;
                scores.merge(RAW[i], Math.round(p[i] * 1000) / 1000.0, Double::sum);
                if (p[i] > p[best]) best = i;
            }
            String label = p[best] < 0.5 ? "Uncertain" : RAW[best];
            return Optional.of(new ExpressionResult(label, Math.round(p[best] * 1000) / 1000.0, scores));
        } catch (OrtException e) {
            return Optional.empty();
        }
    }
}
