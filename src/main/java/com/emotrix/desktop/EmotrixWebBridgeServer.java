package com.emotrix.desktop;

import com.emotrix.conversation.ConversationReply;
import com.emotrix.conversation.ConversationState;
import com.emotrix.conversation.StudentWellBeingConversationService;
import com.emotrix.vision.FacialAnalysisService;
import com.emotrix.voice.VoiceAnalysisService;
import com.emotrix.voice.VoiceFeatures;
import com.emotrix.voice.VoiceTranscriber;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.imgcodecs.Imgcodecs;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.concurrent.Executors;

public final class EmotrixWebBridgeServer {
    private static HttpServer server;
    private static FacialAnalysisService facialService;
    private static StudentWellBeingConversationService convService;
    private static ConversationState convState;
    private static VoiceTranscriber transcriber;

    private EmotrixWebBridgeServer() {}

    public static synchronized void start(int port, StudentWellBeingConversationService cs, VoiceTranscriber vt) {
        convService = cs;
        transcriber = vt;
        if (convService != null && convState == null) {
            convState = convService.newConversation();
        }
        if (server != null) return;
        try {
            try {
                nu.pattern.OpenCV.loadLocally();
                facialService = FacialAnalysisService.fromEnvironment();
            } catch (Throwable ignored) {}

            server = HttpServer.create(new InetSocketAddress(port), 0);
            server.setExecutor(Executors.newCachedThreadPool());

            server.createContext("/api/analyze-frame", EmotrixWebBridgeServer::handleFrame);
            server.createContext("/api/analyze-voice", EmotrixWebBridgeServer::handleVoice);
            server.createContext("/", EmotrixWebBridgeServer::handleStatic);

            server.start();
            System.out.println("EMOTRIX Live Java-Web Bridge active on http://localhost:" + port);
        } catch (IOException e) {
            System.err.println("Web bridge port " + port + " already in use: " + e.getMessage());
        }
    }

    private static void handleFrame(HttpExchange ex) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 200, "{}");
            return;
        }
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int comma = body.indexOf(',');
            String b64 = (comma >= 0) ? body.substring(comma + 1).trim() : body.trim();
            EmotrixDesktopApp.releaseCameraIfHeld();
            byte[] jpegBytes = Base64.getDecoder().decode(b64);

            if (facialService == null) {
                nu.pattern.OpenCV.loadLocally();
                facialService = FacialAnalysisService.fromEnvironment();
            }

            Mat raw = new MatOfByte(jpegBytes);
            Mat frame = Imgcodecs.imdecode(raw, Imgcodecs.IMREAD_COLOR);
            if (frame.empty()) {
                sendJson(ex, 200, "{\"detected\":false,\"note\":\"Empty camera frame received.\"}");
                return;
            }

            var reading = facialService.analyzeFrame(frame, true);
            String label = reading.expression().map(x -> String.valueOf(x.topLabel())).orElse("No Face");
            double conf = reading.expression().map(x -> x.confidence()).orElse(0.0);
            boolean hasFace = reading.faceBox().isPresent() || reading.expression().isPresent();
            String tip = suggestionForFace(label, hasFace);

            String boxJson = reading.faceBox()
                    .map(b -> String.format("{\"x\":%d,\"y\":%d,\"w\":%d,\"h\":%d}", b.x, b.y, b.width, b.height))
                    .orElse("null");

            String json = String.format(
                    "{\"detected\":%b,\"label\":\"%s\",\"confidence\":%.3f,\"box\":%s,\"tip\":\"%s\",\"note\":\"%s\"}",
                    hasFace, esc(label), conf, boxJson, esc(tip), esc(reading.note())
            );
            sendJson(ex, 200, json);
        } catch (Throwable t) {
            sendJson(ex, 200, "{\"detected\":false,\"label\":\"Error\",\"confidence\":0,\"tip\":\"Camera frame error: " + esc(t.getMessage()) + "\"}");
        }
    }

    private static void handleVoice(HttpExchange ex) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 200, "{}");
            return;
        }
        try {
            byte[] pcmBytes = ex.getRequestBody().readAllBytes();

            VoiceFeatures features = new VoiceAnalysisService().analyze(pcmBytes, 16000f);
            String transcript = "";
            try {
                if (transcriber != null) {
                    transcript = transcriber.transcribePcm(pcmBytes, 16000).orElse("");
                }
            } catch (Throwable ignored) {}

            String cue;
            String tip;
            double valence;
            if (features.voicedFraction() < 0.08) {
                cue = "Quiet / Low Speech Activity";
                valence = 0.45;
                tip = "QUIET / LOW SPEECH ACTIVITY: Very soft or brief audio detected. Speak closer to the mic, or if you're feeling drained, take a 3-minute breather and hydrate.";
            } else if (features.medianPitchHz() > 195) {
                cue = "Elevated Pitch / High Vocal Arousal";
                valence = 0.46;
                tip = "ELEVATED VOCAL AROUSAL: Your pitch (" + Math.round(features.medianPitchHz()) + " Hz) suggests heightened alertness or tension. Try 3 slow 4-4-4 breathing cycles before studying.";
            } else {
                cue = "Steady / Composed Vocal Tone";
                valence = 0.76;
                tip = "STEADY VOCAL TONE: Balanced pitch (" + Math.round(features.medianPitchHz()) + " Hz) and calm speech rhythm. Great state for focused problem-solving.";
            }

            String aiReply = "";
            if (convService != null && transcript != null && !transcript.isBlank()) {
                ConversationReply reply = convService.reply(convState, transcript);
                aiReply = reply.text();
                tip = "You said: \"" + transcript + "\" — " + aiReply;
            }

            String json = String.format(
                    "{\"cue\":\"%s\",\"pitchHz\":%.1f,\"voicedPct\":%.0f,\"valence\":%.2f,\"transcript\":\"%s\",\"aiReply\":\"%s\",\"tip\":\"%s\"}",
                    esc(cue), features.medianPitchHz(), features.voicedFraction() * 100.0, valence,
                    esc(transcript == null ? "" : transcript), esc(aiReply), esc(tip)
            );
            sendJson(ex, 200, json);
        } catch (Throwable t) {
            sendJson(ex, 200, "{\"cue\":\"Analysis Error\",\"tip\":\"" + esc(t.getMessage()) + "\"}");
        }
    }

    private static void handleStatic(HttpExchange ex) throws IOException {
        String reqPath = ex.getRequestURI().getPath();
        if (reqPath == null || "/".equals(reqPath)) reqPath = "/index.html";
        Path file = Path.of("src", "main", "resources", "static", reqPath.substring(1));
        if (!Files.exists(file) || Files.isDirectory(file)) {
            byte[] notFound = "404 Not Found".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, notFound.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(notFound); }
            return;
        }
        String name = file.toString().toLowerCase();
        String mime = name.endsWith(".css") ? "text/css; charset=utf-8"
                : name.endsWith(".js") ? "application/javascript; charset=utf-8"
                : "text/html; charset=utf-8";
        byte[] bytes = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", mime);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    private static String suggestionForFace(String label, boolean hasFace) {
        if (!hasFace || label == null || label.equalsIgnoreCase("No Face"))
            return "NO FACE DETECTED: Center your face in good lighting so EMOTRIX OpenCV can read your expression live.";
        String l = label.toLowerCase();
        if (l.contains("hap") || l.contains("joy") || l.contains("smile"))
            return "HAPPY DETECTED: Great positive energy! Channel this momentum into your highest-priority study task or share encouragement with a friend.";
        if (l.contains("neu") || l.contains("calm"))
            return "NEUTRAL DETECTED: Steady, composed focus state. Ideal for deep work—remember to blink regularly and take a 5-min break every 45 mins.";
        if (l.contains("sad") || l.contains("low"))
            return "SAD DETECTED: You may be feeling low or drained. Pause for a 3-minute breather, drink water, stretch away from the screen, or chat in AI Companion.";
        if (l.contains("ang"))
            return "TENSION DETECTED: Slow down and relax your jaw/shoulders—run a 1-minute 4-4-4 breathing cycle in Mood & Breathing.";
        if (l.contains("surpris"))
            return "SURPRISED DETECTED: Something unexpected caught your attention—take a brief pause before switching tasks.";
        return "EXPRESSION (" + label.toUpperCase() + "): Keep checking in with yourself and take regular screen breaks.";
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", " ").replace("\n", " ");
    }
}
