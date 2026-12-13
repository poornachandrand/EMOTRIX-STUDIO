package com.emotrix.desktop;

import com.emotrix.conversation.ConversationReply;
import com.emotrix.conversation.ConversationState;
import com.emotrix.conversation.StudentWellBeingConversationService;
import com.emotrix.facial.ExpressionResult;
import com.emotrix.facial.FacialAnalysisService;
import com.emotrix.problem.StudentProblemAnalysisService;
import com.emotrix.questionnaire.DynamicQuestionEngine;
import com.emotrix.questionnaire.QuestionBankService;
import com.emotrix.recommendation.PersonalizedSolutionEngine;
import com.emotrix.safety.StudentSafetySupportService;
import com.emotrix.voice.*;
import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.List;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.opencv.videoio.VideoCapture;

/**
 * EMOTRIX Desktop Studio - Java 21 + JavaFX
 * Features:
 *  1. Command Center (Multimodal Fusion Index, Conflict Detection, Quick Mood Check-In, Trend Chart, Report Export)
 *  2. AI Companion (Rule-based empathetic flow, instant mood guidance, adaptive follow-up questions)
 *  3. Voice Prosody Lab (Real-time mic level meter, auto-gain boost, acoustic feature breakdown)
 *  4. Vision & Expression Studio (OpenCV Haar face box, FER+ ONNX inference, honest face-only guidance)
 *  5. Focus & Reset Timer (4-4-4 Box Breathing pacer + 25-min Pomodoro deep-focus timer)
 */
public class EmotrixDesktopApp extends Application {
    private final VoiceRecorder recorder = new VoiceRecorder();
    private StudentWellBeingConversationService sharedConv;
    private ConversationState[] sharedState;
    private final VoiceAnalysisService voiceService = new VoiceAnalysisService();
    private final DesktopWellBeingTracker tracker = new DesktopWellBeingTracker();

    private byte[] lastAudio;
    private volatile boolean cameraRunning;
    private VideoCapture capture;

    // Shared Command Center UI references
    private Label headerScorePill;
    private Label dashScoreValue;
    private Label dashSelfLabel;
    private Label dashTextLabel;
    private Label dashFaceLabel;
    private Label dashVoiceLabel;
    private Label dashConflictLabel;
    private ListView<String> timelineList;
    private XYChart.Series<Number, Number> trendSeries;

    private static volatile EmotrixDesktopApp activeInstance;
    public static void releaseCameraIfHeld() { if (activeInstance != null) activeInstance.stopCamera(); }

    @Override
    public void start(Stage stage) {
        activeInstance = this;
        EmotrixWebBridgeServer.start(8085, this.sharedConv, null);
        // Editorial Cyber Top Bar (Obsidian Black / Chrome Silver / Laser Crimson Red)
        Label kicker = new Label("THE NEXT HUMAN WELL-BEING INTERFACE");
        kicker.getStyleClass().add("brand-kicker");
        Label titleWhite = new Label("EMOTRIX ");
        titleWhite.getStyleClass().add("brand-title");
        Label titleRed = new Label("STUDIO");
        titleRed.getStyleClass().add("brand-accent");
        HBox titleRow = new HBox(0, titleWhite, titleRed);
        VBox brandBox = new VBox(2, kicker, titleRow);

        Label modePill = new Label("LOCAL JAVA ENGINE  |  NO CLOUD UPLOAD");
        modePill.getStyleClass().add("status-pill");
        headerScorePill = new Label("WELL-BEING INDEX: " + tracker.computeWellbeingIndex() + " / 100");
        headerScorePill.getStyleClass().add("status-pill-crimson");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox topBar = new HBox(12, brandBox, spacer, modePill, headerScorePill);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("top-bar");

        TabPane tabs = new TabPane(
                commandCenterTab(),
                companionTab(),
                voiceTab(),
                cameraTab(),
                focusResetTab(), moodTrendsTab(), stressPlannerTab()
        );
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        BorderPane root = new BorderPane(tabs);
        root.setTop(topBar);
        javafx.scene.layout.StackPane layeredRoot = new javafx.scene.layout.StackPane(createCyberBackdrop(), root); root.setStyle("-fx-background-color: transparent;"); Scene scene = new Scene(new javafx.scene.layout.StackPane(createCyberBackdrop(), layeredRoot), 1140, 740);
        var css = getClass().getResource("/css/emotrix.css");
        if (css != null) layeredRoot.getStylesheets().add("data:text/css," + java.net.URLEncoder.encode(".tab-pane, .tab-content-area, .split-pane { -fx-background-color: transparent; } .card { -fx-background-color: rgba(18, 21, 28, 0.82); -fx-border-color: rgba(212, 20, 20, 0.32); -fx-border-radius: 10; -fx-background-radius: 10; }", java.nio.charset.StandardCharsets.UTF_8)); scene.getStylesheets().add(css.toExternalForm());
        stage.setTitle("EMOTRIX Studio - Multimodal Student Well-Being");
        stage.setScene(scene);
        String glassCss = "data:text/css," + java.net.URLEncoder.encode(
            ".root, .tab-pane, .tab-pane > .tab-content-area, .border-pane, .scroll-pane, .scroll-pane > .viewport { -fx-background-color: transparent; } " +
            ".card { -fx-background-color: rgba(16, 19, 26, 0.78); -fx-border-color: rgba(212, 20, 20, 0.35); -fx-border-width: 1; -fx-border-radius: 10; -fx-background-radius: 10; }",
            java.nio.charset.StandardCharsets.UTF_8
        );
        stage.getScene().getStylesheets().add(glassCss);
        stage.setOnCloseRequest(e -> stopCamera());
        stage.show();
        refreshDashboard();
    }

    // ---------- 1. Command Center ----------
    private Tab commandCenterTab() {
        // Left: Multimodal Fusion Score + Modality Cards
        Label scoreTitle = new Label("MULTIMODAL WELL-BEING INDEX");
        scoreTitle.getStyleClass().add("brand-kicker");
        dashScoreValue = new Label("74 / 100");
        dashScoreValue.getStyleClass().add("metric-crimson");
        Label scoreSub = new Label("Weighted fusion: Self-Report (50%) • Companion Text (20%) • Face (15%) • Voice (15%)");
        scoreSub.getStyleClass().add("card-sub");
        scoreSub.setWrapText(true);
        dashConflictLabel = new Label(tracker.detectModalityConflict());
        dashConflictLabel.setWrapText(true);
        VBox heroCard = new VBox(8, scoreTitle, dashScoreValue, scoreSub, dashConflictLabel);
        heroCard.getStyleClass().add("card-crimson");

        dashSelfLabel = new Label("Neutral (5/10)");
        dashTextLabel = new Label("None yet");
        dashFaceLabel = new Label("Camera idle");
        dashVoiceLabel = new Label("Mic idle");

        GridPane modGrid = new GridPane();
        modGrid.setHgap(12);
        modGrid.setVgap(12);
        modGrid.add(modalityCard("SELF-REPORT (50%)", dashSelfLabel), 0, 0);
        modGrid.add(modalityCard("TEXT SIGNAL (20%)", dashTextLabel), 1, 0);
        modGrid.add(modalityCard("FACE VISION (15%)", dashFaceLabel), 0, 1);
        modGrid.add(modalityCard("VOICE PROSODY (15%)", dashVoiceLabel), 1, 1);
        ColumnConstraints cc = new ColumnConstraints();
        cc.setPercentWidth(50);
        modGrid.getColumnConstraints().addAll(cc, cc);

        // Quick Mood Check-in Card
        Label checkTitle = new Label("Quick Multimodal Check-In");
        checkTitle.getStyleClass().add("card-title");
        ComboBox<String> moodBox = new ComboBox<>();
        moodBox.getItems().addAll("Focused", "Calm", "Happy", "Tired", "Stressed", "Anxious", "Sad", "Frustrated");
        moodBox.setValue("Focused");

        Slider intensitySlider = new Slider(1, 10, 5);
        intensitySlider.setShowTickLabels(true);
        intensitySlider.setMajorTickUnit(3);
        Label intensityVal = new Label("Intensity: 5 / 10");
        intensitySlider.valueProperty().addListener((obs, o, n) ->
                intensityVal.setText("Intensity: " + n.intValue() + " / 10"));

        TextField noteField = new TextField();
        noteField.setPromptText("Optional context (e.g., 'Preparing for DSA lab' or 'Finished revision')");

        Button logBtn = new Button("Log Multimodal Snapshot");
        logBtn.getStyleClass().add("button-primary");
        Button exportBtn = new Button("Export Session Report (.md)");
        Label exportStatus = new Label("");
        exportStatus.getStyleClass().add("card-sub");

        logBtn.setOnAction(e -> {
            tracker.updateSelfReport(moodBox.getValue(), (int) Math.round(intensitySlider.getValue()));
            tracker.recordSnapshot(noteField.getText());
            noteField.clear();
            refreshDashboard();
        });

        exportBtn.setOnAction(e -> {
            try {
                Path saved = tracker.exportMarkdownReport();
                exportStatus.setText("Saved report to: " + saved.toAbsolutePath());
            } catch (Exception ex) {
                exportStatus.setText("Export failed: " + ex.getMessage());
            }
        });

        HBox btnRow = new HBox(10, logBtn, exportBtn);
        VBox checkCard = new VBox(10, checkTitle, new HBox(12, new Label("Current Mood:"), moodBox, intensityVal),
                intensitySlider, noteField, btnRow, exportStatus);
        checkCard.getStyleClass().add("card");

        VBox leftCol = new VBox(14, heroCard, modGrid, checkCard);
        HBox.setHgrow(leftCol, Priority.ALWAYS);

        // Right: Trend Chart + Check-in Timeline
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Check-In #");
        xAxis.setForceZeroInRange(false);
        NumberAxis yAxis = new NumberAxis(0, 100, 20);
        yAxis.setLabel("Well-Being Index");
        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("Session Well-Being Trajectory");
        chart.setLegendVisible(false);
        chart.setPrefHeight(260);
        trendSeries = new XYChart.Series<>();
        chart.getData().add(trendSeries);
        VBox chartCard = new VBox(8, chart);
        chartCard.getStyleClass().add("card");

        Label histTitle = new Label("Session Timeline");
        histTitle.getStyleClass().add("card-title");
        timelineList = new ListView<>();
        VBox.setVgrow(timelineList, Priority.ALWAYS);
        VBox histCard = new VBox(8, histTitle, timelineList);
        histCard.getStyleClass().add("card");
        VBox.setVgrow(histCard, Priority.ALWAYS);

        VBox rightCol = new VBox(14, chartCard, histCard);
        rightCol.setPrefWidth(450);

        HBox layout = new HBox(16, leftCol, rightCol);
        layout.setPadding(new Insets(16));
        return new Tab("Command Center", layout);
    }

    private VBox modalityCard(String title, Label valueLabel) {
        Label t = new Label(title);
        t.getStyleClass().add("brand-kicker");
        valueLabel.getStyleClass().add("card-title");
        valueLabel.setWrapText(true);
        VBox box = new VBox(6, t, valueLabel);
        box.getStyleClass().add("card");
        return box;
    }

    private void refreshDashboard() {
        int score = tracker.computeWellbeingIndex();
        if (headerScorePill != null) headerScorePill.setText("WELL-BEING INDEX: " + score + " / 100");
        if (dashScoreValue != null) dashScoreValue.setText(score + " / 100");
        if (dashSelfLabel != null) dashSelfLabel.setText(tracker.latestSelfMood() + " (" + tracker.latestIntensity() + "/10)");
        if (dashTextLabel != null) dashTextLabel.setText(tracker.latestTextSignal());
        if (dashFaceLabel != null) dashFaceLabel.setText(tracker.latestFaceSignal());
        if (dashVoiceLabel != null) dashVoiceLabel.setText(tracker.latestVoiceSummary());
        if (dashConflictLabel != null) dashConflictLabel.setText(tracker.detectModalityConflict());

        if (timelineList != null && trendSeries != null) {
            timelineList.getItems().clear();
            trendSeries.getData().clear();
            var list = tracker.entries();
            for (int i = 0; i < list.size(); i++) {
                var item = list.get(i);
                trendSeries.getData().add(new XYChart.Data<>(i + 1, item.wellbeingScore()));
                timelineList.getItems().add(0, String.format("[%s] Score %d/100 • %s (%d/10) — %s",
                        item.timestamp(), item.wellbeingScore(), item.selfMood(), item.intensity(), item.note()));
            }
        }
    }

    // ---------- 2. AI Companion ----------
    private Tab companionTab() {
        var conv = new StudentWellBeingConversationService(StudentSafetySupportService.withIndiaDefaults(),
                new StudentProblemAnalysisService(), new DynamicQuestionEngine(new QuestionBankService()), new PersonalizedSolutionEngine());
        final ConversationState[] stateHolder = this.sharedState = new ConversationState[]{conv.newConversation()};

        TextArea log = new TextArea();
        log.setEditable(false);
        log.setWrapText(true);
        log.appendText("EMOTRIX: " + conv.greeting() + "\n\n");

        TextField input = new TextField();
        input.setPromptText("Tell me how you're feeling or what's on your mind ('skip' or 'done' anytime)...");
        Button send = new Button("Send");
        send.getStyleClass().add("button-primary");
        Button resetBtn = new Button("New Check-In");
        Button muteBtn = new Button("Voice: ON");
        muteBtn.setOnAction(ev -> {
            boolean m = !VoiceSpeaker.isMuted();
            VoiceSpeaker.setMuted(m);
            muteBtn.setText(m ? "Voice: OFF" : "Voice: ON");
        });
        Button micAskBtn = new Button("Ask by Voice");
        micAskBtn.getStyleClass().add("button-primary");
        final boolean[] listening = {false};
        micAskBtn.setOnAction(ev -> {
            if (!listening[0]) {
                try {
                    recorder.start();
                    listening[0] = true;
                    micAskBtn.setText("Stop & Send");
                    input.setPromptText("Speak your question now, then click 'Stop & Send'...");
                } catch (Exception ex) {
                    log.appendText("Mic error: " + ex.getMessage() + "\n");
                }
            } else {
                listening[0] = false;
                micAskBtn.setText("Ask by Voice");
                input.setPromptText("Tell me how you're feeling or what's on your mind ('skip' or 'done' anytime)...");
                new Thread(() -> {
                    try {
                        byte[] raw = recorder.stop();
                        byte[] boosted = VoiceRecorder.applyGain(raw, VoiceRecorder.suggestedGain(raw));
                        var spoken = VoiceTranscriber.transcribePcm(boosted, (int) VoiceRecorder.SAMPLE_RATE);
                        Platform.runLater(() -> {
                            if (spoken.isPresent()) {
                                input.setText(spoken.get());
                                send.fire();
                            } else {
                                String err = VoiceTranscriber.lastError();
                                log.appendText("EMOTRIX: " + (err.isEmpty() ? "Could not transcribe audio." : err) + "\n\n");
                            }
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() -> log.appendText("Voice error: " + ex.getMessage() + "\n"));
                    }
                }, "emotrix-offline-stt").start();
            }
        });

        Runnable sendAction = () -> {
            String t = input.getText();
            if (t == null || t.isBlank()) return;
            log.appendText("You: " + t + "\n");
            input.clear();
            tracker.updateTextSignal(t.length() > 42 ? t.substring(0, 42) + "..." : t);
            ConversationReply r = conv.reply(stateHolder[0], t);
            log.appendText("EMOTRIX: " + r.text() + "\n"); VoiceSpeaker.speak(r.text());
            if (r.safetyTriggered()) r.safetyResources().forEach(x -> log.appendText("  * " + x + "\n"));
            log.appendText("\n");
            refreshDashboard();
        };

        // Quick mood chips for one-tap reflection
        HBox chips = new HBox(8);
        chips.setAlignment(Pos.CENTER_LEFT);
        Label chipLbl = new Label("Quick prompts:");
        chipLbl.getStyleClass().add("card-sub");
        chips.getChildren().add(chipLbl);
        for (String prompt : List.of("I feel stressed about exams", "I am feeling low today", "I feel tired and distracted", "I feel calm and productive")) {
            Button b = new Button(prompt);
            b.setOnAction(e -> {
                input.setText(prompt);
                sendAction.run();
            });
            chips.getChildren().add(b);
        }

        send.setOnAction(e -> sendAction.run());
        input.setOnAction(e -> sendAction.run());
        resetBtn.setOnAction(e -> {
            stateHolder[0] = conv.newConversation();
            log.appendText("--- Started new check-in ---\nEMOTRIX: " + conv.greeting() + "\n\n");
        });

        HBox bar = new HBox(8, input, send, micAskBtn, muteBtn, resetBtn);
        HBox.setHgrow(input, Priority.ALWAYS);
        VBox box = new VBox(10, chips, log, bar);
        box.setPadding(new Insets(16));
        VBox.setVgrow(log, Priority.ALWAYS);
        return new Tab("AI Companion", box);
    }

    // ---------- 3. Voice Prosody Lab ----------
    private Tab voiceTab() {
        CheckBox consent = new CheckBox("I agree to let EMOTRIX use my microphone for this analysis. Audio stays in memory and is not saved.");
        Button start = new Button("Start Recording");
        start.getStyleClass().add("button-primary");
        Button stop = new Button("Stop & Analyze");
        Button play = new Button("Play Recording"); play.setDisable(true); Button delete = new Button("Delete Recording");
        stop.setDisable(true);
        play.setDisable(true); delete.setDisable(true);

        ProgressBar meter = new ProgressBar(0);
        meter.setPrefWidth(380);
        Label meterLabel = new Label("Mic level: idle");

        TextArea out = new TextArea();
        out.setEditable(false);
        out.setWrapText(true);
        out.setText(VoiceFeatures.DISCLAIMER);

        final javafx.animation.AnimationTimer meterTimer = new javafx.animation.AnimationTimer() {
            @Override
            public void handle(long now) {
                double lv = recorder.currentLevel();
                meter.setProgress(lv);
                meterLabel.setText(lv < 0.05 ? "Mic level: very low - speak closer"
                        : lv < 0.3 ? "Mic level: quiet - clear" : "Mic level: strong");
            }
        };

        TextArea historyLog = new TextArea("Expression & Suggestion History\n-----------------------------\nStart camera to record live expression suggestions...\n\n"); historyLog.setEditable(false); historyLog.setWrapText(true); historyLog.setPrefWidth(360); Button clearHist = new Button("Clear History"); clearHist.setOnAction(ev -> historyLog.setText("Expression & Suggestion History\n-----------------------------\n")); start.setOnAction(e -> {
            if (!consent.isSelected()) {
                out.setText("Please tick the consent box first. Voice analysis is optional.");
                return;
            }
            try {
                recorder.start();
                meterTimer.start();
                start.setDisable(true);
                stop.setDisable(false);
                out.setText("Recording... speak naturally for 5 to 10 seconds, then press Stop & Analyze.");
            } catch (RuntimeException ex) {
                out.setText("Could not start the microphone: " + ex.getMessage());
            }
        });

        stop.setOnAction(e -> {
            meterTimer.stop();
            meter.setProgress(0);
            meterLabel.setText("Mic level: idle");
            try {
                byte[] raw = recorder.stop();
                double secs = raw.length / (2.0 * VoiceRecorder.SAMPLE_RATE);
                double db = VoiceRecorder.rmsDb(raw);
                if (secs < 1.0) {
                    out.setText("Recording too short (" + String.format("%.1f", secs) + " s). Please speak for at least 3 seconds.");
                } else if (db < -70) {
                    out.setText("No audio was captured: the microphone returned silence.\nCheck Windows microphone permissions.");
                } else {
                    double gain = VoiceRecorder.suggestedGain(raw);
                    lastAudio = VoiceRecorder.applyGain(raw, gain);
                    VoiceFeatures features = voiceService.analyze(lastAudio, VoiceRecorder.SAMPLE_RATE);
                    out.setText(voiceService.describe(features, db, gain));
                    tracker.updateVoiceMetrics(db, features.voicedFraction(), features.medianPitchHz());
                    refreshDashboard();
                                        play.setDisable(false);
                    delete.setDisable(false);
                    out.appendText("\n\nTranscribing spoken question...");
                    final byte[] audioSnap = lastAudio;
                    new Thread(() -> {
                        var transcript = VoiceTranscriber.transcribePcm(audioSnap, (int) VoiceRecorder.SAMPLE_RATE);
                        Platform.runLater(() -> {
                            if (transcript.isPresent()) {
                                String q = transcript.get();
                                if (sharedConv == null) {
                                    sharedConv = new StudentWellBeingConversationService(
                                        new com.emotrix.safety.StudentSafetySupportService(java.util.List.of()),
                                        new com.emotrix.problem.StudentProblemAnalysisService(),
                                        new com.emotrix.questionnaire.DynamicQuestionEngine(new com.emotrix.questionnaire.QuestionBankService()),
                                        new com.emotrix.recommendation.PersonalizedSolutionEngine()
                                    );
                                }
                                if (sharedState == null || sharedState[0] == null) {
                                    sharedState = new ConversationState[]{ sharedConv.newConversation() };
                                }
                                ConversationReply reply = sharedConv.reply(sharedState[0], q);
                                out.appendText("\n\nYou asked: \"" + q + "\"\nEMOTRIX Reply: " + reply.text());
                                VoiceSpeaker.speak(reply.text());
                            } else {
                                String err = VoiceTranscriber.lastError();
                                out.appendText("\n\n(" + (err.isEmpty() ? "No clear words recognized." : err) + ")");
                                VoiceSpeaker.speak(String.format("Voice check-in complete. Median pitch %.0f hertz, speech activity %.0f percent.", features.medianPitchHz(), features.voicedFraction() * 100));
                            }
                        });
                    }, "emotrix-prosody-stt").start();
                }
            } catch (Exception ex) {
                out.setText("Analysis failed: " + ex.getMessage());
            }
            start.setDisable(false);
            stop.setDisable(true);
        });

        play.setOnAction(e -> { if (lastAudio != null) { play.setDisable(true); VoiceSpeaker.playPcm(lastAudio, VoiceRecorder.SAMPLE_RATE, () -> Platform.runLater(() -> play.setDisable(lastAudio == null))); } }); delete.setOnAction(e -> {
            lastAudio = null;
            out.setText("Recording deleted from memory.\n" + VoiceFeatures.DISCLAIMER);
            play.setDisable(true); delete.setDisable(true);
        });

        VBox card = new VBox(12, new Label("Acoustic Prosody & Speech Rhythm Lab"), consent,
                new HBox(10, start, stop, play, delete), new HBox(12, meter, meterLabel), out);
        card.getStyleClass().add("card");
        VBox.setVgrow(out, Priority.ALWAYS);

        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(16));
        VBox.setVgrow(card, Priority.ALWAYS);
        return new Tab("Voice Prosody", wrapper);
    }

    // ---------- 4. Vision & Expression Studio ----------
    private Tab cameraTab() {
        CheckBox consent = new CheckBox("I agree to let EMOTRIX use my camera while it is active. Frames are analysed in memory only.");
        Button start = new Button("Start Camera");
        start.getStyleClass().add("button-primary");
        Button stop = new Button("Stop Camera");
        stop.setDisable(true);

        ImageView view = new ImageView();
        view.setFitWidth(560);
        view.setFitHeight(400);
        view.setPreserveRatio(true);

        Label status = new Label(ExpressionResult.DISCLAIMER);
        status.setWrapText(true);
        status.getStyleClass().add("card-title"); Label suggestionBanner = new Label("Well-Being Tip: Start the camera to get real-time suggestions tailored to your expression."); suggestionBanner.setWrapText(true); suggestionBanner.setStyle("-fx-background-color: #1a1d24; -fx-border-color: #d41414; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 10 14; -fx-text-fill: #f3f4f6; -fx-font-size: 13px; -fx-font-weight: bold;");

        TextArea historyLog = new TextArea("Expression & Suggestion History\n-----------------------------\nStart camera to record live expression suggestions...\n\n"); historyLog.setEditable(false); historyLog.setWrapText(true); historyLog.setPrefWidth(360); Button clearHist = new Button("Clear History"); clearHist.setOnAction(ev -> historyLog.setText("Expression & Suggestion History\n-----------------------------\n")); start.setOnAction(e -> {
            if (!consent.isSelected()) {
                status.setText("Please tick the consent box first. Camera analysis is optional.");
                return;
            }
            try {
                nu.pattern.OpenCV.loadLocally();
                FacialAnalysisService service = FacialAnalysisService.fromEnvironment();
                capture = new VideoCapture(0);
                if (!capture.isOpened()) {
                    status.setText("Could not open camera 0.");
                    return;
                }
                cameraRunning = true;
                start.setDisable(true);
                stop.setDisable(false);
                Thread t = new Thread(() -> loop(service, view, status, suggestionBanner, historyLog), "emotrix-cam");
                t.setDaemon(true);
                t.start();
            } catch (Throwable ex) {
                status.setText("Camera setup failed: " + ex.getMessage());
            }
        });

        stop.setOnAction(e -> {
            stopCamera();
            start.setDisable(false);
            stop.setDisable(true);
            status.setText("Camera stopped. " + ExpressionResult.DISCLAIMER); suggestionBanner.setText("Well-Being Tip: Camera stopped. Start anytime for live expression guidance.");
        });

        view.setFitWidth(480); view.setFitHeight(340); VBox leftPane = new VBox(10, consent, new HBox(10, start, stop, clearHist), view, status, suggestionBanner); leftPane.getStyleClass().add("card"); leftPane.setMinWidth(510); Label histTitle = new Label("Live Suggestion History"); histTitle.getStyleClass().add("card-title"); historyLog.setPrefWidth(420); historyLog.setMinWidth(380); VBox rightPane = new VBox(10, histTitle, historyLog); rightPane.getStyleClass().add("card"); rightPane.setMinWidth(420); HBox.setHgrow(rightPane, Priority.ALWAYS); VBox.setVgrow(historyLog, Priority.ALWAYS); HBox wrapper = new HBox(16, leftPane, rightPane); wrapper.setPadding(new Insets(16)); return new Tab("Camera Vision", wrapper); }

        private void loop(FacialAnalysisService service, ImageView view, Label status, Label suggestionBanner, TextArea historyLog) {
        Mat frame = new Mat();
        MatOfByte buf = new MatOfByte();
        String lastLoggedLabel = "";
        long lastLoggedMs = 0L;
        int emptyStreak = 0;
        while (cameraRunning && capture != null && capture.isOpened()) {
            if (!capture.read(frame) || frame.empty()) {
                if (++emptyStreak >= 35) {
                    Platform.runLater(() -> {
                        stopCamera();
                        status.setText("Camera released (close browser camera tab, then click Start Camera).");
                    });
                    break;
                }
                try { Thread.sleep(80); } catch (InterruptedException ignored) { break; }
                continue;
            }
            emptyStreak = 0;
            var reading = service.analyzeFrame(frame, true);
            reading.faceBox().ifPresent(b -> Imgproc.rectangle(frame, new Point(b.x, b.y),
                    new Point(b.x + b.width, b.y + b.height), new Scalar(20, 21, 212), 2));
            Imgcodecs.imencode(".png", frame, buf);
            Image img = new Image(new ByteArrayInputStream(buf.toArray()));

            String label = reading.expression().map(x -> String.valueOf(x.topLabel())).orElse("");
            double conf = reading.expression().map(x -> x.confidence() * 100).orElse(0.0);
            String tipText = label.isEmpty()
                    ? "Well-Being Tip: Keep your face centered in good lighting for live guidance."
                    : suggestionFor(label);
            String text = (label.isEmpty() ? "" : String.format("Detected Expression: %s (%.0f%%)  |  ", label, conf))
                    + reading.note() + "  " + ExpressionResult.DISCLAIMER;

            long nowMs = System.currentTimeMillis();
            boolean shouldAppend = !label.isEmpty() && (!label.equalsIgnoreCase(lastLoggedLabel) || (nowMs - lastLoggedMs) >= 3000L);
            if (shouldAppend) {
                lastLoggedLabel = label;
                lastLoggedMs = nowMs;
            }
            final boolean logNow = shouldAppend;
            final String stamp = java.time.LocalTime.now().withNano(0).toString();

            Platform.runLater(() -> {
                view.setImage(img);
                status.setText(text);
                suggestionBanner.setText(tipText);
                if (logNow) {
                    historyLog.appendText(String.format("[%s] %s (%.0f%%)\n%s\n\n", stamp, label.toUpperCase(), conf, tipText));
                }
                reading.expression().ifPresent(x -> {
                    tracker.updateFaceSignal(x.topLabel() + String.format(" (%.0f%%)", x.confidence() * 100));
                    refreshDashboard();
                });
            });
            try {
                Thread.sleep(150);
            } catch (InterruptedException ignored) {
                break;
            }
        }
    }

        private static String suggestionFor(String label) {
        String l = label.toLowerCase();
        if (l.contains("hap") || l.contains("joy") || l.contains("smile"))
            return "HAPPY: Great positive energy! Channel this momentum into your top study task or share encouragement with a friend.";
        if (l.contains("neu") || l.contains("calm"))
            return "NEUTRAL: Steady, composed focus state. Ideal for deep work—remember to blink regularly and take a 5-min break every 45 mins.";
        if (l.contains("sad") || l.contains("low"))
            return "SAD: You may be feeling low or drained. Take a 3-minute breather, drink water, stretch away from the screen, or chat in AI Companion.";
        if (l.contains("ang"))
            return "Tension may be building. Try slow breathing for a minute, or step away from the screen briefly.";
        if (l.contains("fear") || l.contains("anx"))
            return "You may be feeling uneasy. Try listing what is worrying you and picking one small step.";
        if (l.contains("disgust") || l.contains("contempt"))
            return "Something may be bothering you. A short walk or a change of task can help reset.";
        if (l.contains("surpris"))
            return "Something unexpected may have happened. Take a moment before deciding what to do next.";
        if (l.contains("happ") || l.contains("joy"))
            return "You look cheerful. This is a good time to tackle something you have been putting off.";
        return "Nothing stands out. Keep up your routine and check in with yourself later today.";
    }

    private void stopCamera() {
        cameraRunning = false;
        if (capture != null) {
            capture.release();
            capture = null;
        }
    }

    // ---------- 5. Focus & Reset Timer ----------
    private Tab focusResetTab() {
        // Left: 4-4-4 Box Breathing Pacer
        Label breathKicker = new Label("AUTONOMIC RESET");
        breathKicker.getStyleClass().add("brand-kicker");
        Label breathTitle = new Label("4-4-4 Box Breathing Pacer");
        breathTitle.getStyleClass().add("card-title");
        Label breathPhase = new Label("READY");
        breathPhase.getStyleClass().add("metric-crimson");
        ProgressBar breathBar = new ProgressBar(0);
        breathBar.setPrefWidth(360);
        Label breathHint = new Label("Inhale 4s  ->  Hold 4s  ->  Exhale 4s (12-second cycle)");
        breathHint.getStyleClass().add("card-sub");

        Button breathStart = new Button("Start Breathing Cycle");
        breathStart.getStyleClass().add("button-primary");
        Button breathStop = new Button("Stop");
        breathStop.setDisable(true);

        final int[] breathTick = {0};
        Timeline breathTimeline = new Timeline(new KeyFrame(Duration.millis(250), e -> {
            breathTick[0] = (breathTick[0] + 1) % 48; // 48 * 250ms = 12s
            int sec = breathTick[0] / 4;
            if (sec < 4) {
                breathPhase.setText("INHALE (" + (4 - sec) + "s)");
                breathBar.setProgress((breathTick[0] + 1) / 16.0);
            } else if (sec < 8) {
                breathPhase.setText("HOLD (" + (8 - sec) + "s)");
                breathBar.setProgress(1.0);
            } else {
                breathPhase.setText("EXHALE (" + (12 - sec) + "s)");
                breathBar.setProgress(1.0 - ((breathTick[0] - 32) / 16.0));
            }
        }));
        breathTimeline.setCycleCount(Animation.INDEFINITE);

        breathStart.setOnAction(e -> {
            breathTick[0] = 0;
            breathTimeline.play();
            breathStart.setDisable(true);
            breathStop.setDisable(false);
        });
        breathStop.setOnAction(e -> {
            breathTimeline.stop();
            breathPhase.setText("READY");
            breathBar.setProgress(0);
            breathStart.setDisable(false);
            breathStop.setDisable(true);
        });

        VBox breathCard = new VBox(12, breathKicker, breathTitle, breathPhase, breathBar, breathHint,
                new HBox(10, breathStart, breathStop));
        breathCard.getStyleClass().add("card");
        HBox.setHgrow(breathCard, Priority.ALWAYS);

        // Right: 25-Min Deep Study Sprint Timer
        Label studyKicker = new Label("COGNITIVE PACING");
        studyKicker.getStyleClass().add("brand-kicker");
        Label studyTitle = new Label("25-Minute Deep Focus Sprint");
        studyTitle.getStyleClass().add("card-title");
        Label timerDisplay = new Label("25:00");
        timerDisplay.getStyleClass().add("metric-value");
        Label timerSub = new Label("Single-task sprint without context switching");
        timerSub.getStyleClass().add("card-sub");

        Button timerStart = new Button("Start 25m Sprint");
        timerStart.getStyleClass().add("button-primary");
        Button timerReset = new Button("Reset");

        final int[] remainingSec = {25 * 60};
        Timeline studyTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (remainingSec[0] > 0) {
                remainingSec[0]--;
                timerDisplay.setText(String.format("%02d:%02d", remainingSec[0] / 60, remainingSec[0] % 60));
            } else {
                timerDisplay.setText("DONE");
            }
        }));
        studyTimeline.setCycleCount(Animation.INDEFINITE);

        timerStart.setOnAction(e -> studyTimeline.play());
        timerReset.setOnAction(e -> {
            studyTimeline.stop();
            remainingSec[0] = 25 * 60;
            timerDisplay.setText("25:00");
        });

        VBox studyCard = new VBox(12, studyKicker, studyTitle, timerDisplay, timerSub,
                new HBox(10, timerStart, timerReset));
        studyCard.getStyleClass().add("card");
        HBox.setHgrow(studyCard, Priority.ALWAYS);

        HBox row = new HBox(16, breathCard, studyCard);
        row.setPadding(new Insets(16));
        return new Tab("Focus & Reset", row);
    }

    // ---------- 6. Mood Tracking Dashboard (Weekly/Monthly Graphs + Privacy Delete) ----------
    private Tab moodTrendsTab() {
        Label kicker = new Label("LONGITUDINAL WELL-BEING ANALYTICS");
        kicker.getStyleClass().add("brand-kicker");
        Label title = new Label("Mood Tracking Dashboard — Weekly & Monthly Trends");
        title.getStyleClass().add("card-title");

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Day / Check-In");
        NumberAxis yAxis = new NumberAxis(0, 100, 10);
        yAxis.setLabel("Well-Being Index (0-100)");

        LineChart<String, Number> moodChart = new LineChart<>(xAxis, yAxis);
        moodChart.setTitle("Student Well-Being & Mood Trajectory");
        moodChart.setLegendVisible(false);
        moodChart.setAnimated(false);
        moodChart.setPrefHeight(310);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.getData().add(new XYChart.Data<>("Mon", 64));
        series.getData().add(new XYChart.Data<>("Tue", 70));
        series.getData().add(new XYChart.Data<>("Wed", 58));
        series.getData().add(new XYChart.Data<>("Thu", 66));
        series.getData().add(new XYChart.Data<>("Fri", 74));
        series.getData().add(new XYChart.Data<>("Sat", 79));
        series.getData().add(new XYChart.Data<>("Today", 68));
        moodChart.getData().add(series);

        ComboBox<String> moodPicker = new ComboBox<>();
        moodPicker.getItems().addAll("Happy / Energized (85)", "Calm / Focused (75)", "Neutral / Steady (68)", "Stressed / Anxious (48)", "Sad / Drained (42)");
        moodPicker.getSelectionModel().select(2);

        TextArea moodLogArea = new TextArea("Mood History Log (Local Memory Only)\n-------------------------------------\n[Baseline] Weekly trend loaded (Mon-Sat) + Live Session Index.\n");
        moodLogArea.setEditable(false);
        moodLogArea.setWrapText(true);
        moodLogArea.setPrefHeight(130);

        Button logMoodBtn = new Button("Log Current Mood");
        logMoodBtn.getStyleClass().add("button-primary");
        final int[] entryCounter = {1};
        logMoodBtn.setOnAction(e -> {
            String sel = moodPicker.getValue();
            int score = sel.contains("85") ? 85 : sel.contains("75") ? 75 : sel.contains("48") ? 48 : sel.contains("42") ? 42 : 68;
            String label = "Check #" + entryCounter[0]++;
            series.getData().add(new XYChart.Data<>(label, score));
            String stamp = java.time.LocalTime.now().withNano(0).toString();
            moodLogArea.appendText(String.format("[%s] Logged: %s -> Index %d/100\n", stamp, sel, score));
            VoiceSpeaker.speak("Mood logged at " + score + " out of 100.");
        });

        Button deleteMoodBtn = new Button("Delete Mood History (Privacy)");
        deleteMoodBtn.setOnAction(e -> {
            series.getData().clear();
            moodLogArea.setText("Privacy Wipe Complete: All stored mood entries and chart history deleted from memory.\n");
            VoiceSpeaker.speak("All mood history has been deleted.");
        });

        VBox card = new VBox(12, kicker, title, moodChart,
                new HBox(10, new Label("Select Current Mood:"), moodPicker, logMoodBtn, deleteMoodBtn),
                moodLogArea);
        card.getStyleClass().add("card");
        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(16));
        return new Tab("Mood & Trends", wrapper);
    }

    // ---------- 7. Stress Level Assessment, Exam Mode & Personalized Study Planner ----------
    private Tab stressPlannerTab() {
        Label kicker = new Label("DIAGNOSTIC & ACADEMIC PACING");
        kicker.getStyleClass().add("brand-kicker");
        Label title = new Label("Stress Level Assessment & Personalized Exam Study Planner");
        title.getStyleClass().add("card-title");

        Slider s1 = new Slider(1, 10, 5); s1.setShowTickLabels(true); s1.setMajorTickUnit(3);
        Slider s2 = new Slider(1, 10, 5); s2.setShowTickLabels(true); s2.setMajorTickUnit(3);
        Slider s3 = new Slider(1, 10, 6); s3.setShowTickLabels(true); s3.setMajorTickUnit(3);
        Slider s4 = new Slider(1, 10, 4); s4.setShowTickLabels(true); s4.setMajorTickUnit(3);

        VBox slidersBox = new VBox(8,
                new Label("1. Exam & Deadline Pressure (1 = Relaxed, 10 = Overwhelmed):"), s1,
                new Label("2. Sleep Deprivation & Fatigue (1 = Well-Rested, 10 = Exhausted):"), s2,
                new Label("3. Difficulty Concentrating / Distraction (1 = Sharp, 10 = Scattered):"), s3,
                new Label("4. Physical Tension / Restlessness (1 = Calm, 10 = High Tension):"), s4
        );
        slidersBox.setPrefWidth(430);

        TextArea planOutput = new TextArea("Adjust the 4 sliders on the left and click 'Calculate Stress & Study Plan' for an instant stress diagnosis, exam support tips, and a personalized study timetable.");
        planOutput.setEditable(false);
        planOutput.setWrapText(true);
        VBox.setVgrow(planOutput, Priority.ALWAYS);

        Button calcBtn = new Button("Calculate Stress & Study Plan");
        calcBtn.getStyleClass().add("button-primary");
        calcBtn.setOnAction(e -> {
            int score = (int) Math.round(((s1.getValue() + s2.getValue() + s3.getValue() + s4.getValue()) / 40.0) * 100);
            String level;
            String examSupport;
            String studySchedule;
            if (score >= 70) {
                level = "HIGH STRESS (" + score + "/100)";
                examSupport = "Exam Stress Support Mode: Stop passive re-reading. Use active recall in short bursts and run a 2-minute 4-4-4 breathing cycle in 'Focus & Reset' first.";
                studySchedule = "Personalized Study Plan (Recovery Pacing):\n"
                        + "  - 00:00 - 00:05 : Guided 4-4-4 breathing + glass of water\n"
                        + "  - 00:05 - 00:30 : 25-min Pomodoro on ONE high-yield topic\n"
                        + "  - 00:30 - 00:40 : 10-min screen-free stretch break\n"
                        + "  - 00:40 - 01:05 : 25-min practice questions (past papers)\n"
                        + "  - Tonight       : Hard stop 45 mins before sleep for memory consolidation.";
            } else if (score >= 40) {
                level = "MODERATE STRESS (" + score + "/100)";
                examSupport = "Exam Stress Support Mode: Healthy alertness. Break syllabus into 3 micro-goals and test yourself aloud after each block.";
                studySchedule = "Personalized Study Plan (Balanced Focus):\n"
                        + "  - 00:00 - 00:45 : 45-min Deep Work (core concepts & problem solving)\n"
                        + "  - 00:45 - 00:55 : 10-min walk / hydration reset\n"
                        + "  - 00:55 - 01:35 : 40-min Active Recall & formula flashcards\n"
                        + "  - 01:35 - 01:50 : 15-min review summary + next-day checklist.";
            } else {
                level = "LOW STRESS / OPTIMAL FLOW (" + score + "/100)";
                examSupport = "Exam Stress Support Mode: Peak cognitive readiness! Tackle your hardest analytical subjects first while mental energy is highest.";
                studySchedule = "Personalized Study Plan (High-Output Flow):\n"
                        + "  - 00:00 - 01:00 : 60-min Mock Test / Timed Problem Solving\n"
                        + "  - 01:00 - 01:10 : 10-min eye & posture break\n"
                        + "  - 01:10 - 02:00 : 50-min Concept Synthesis & Peer Teaching\n"
                        + "  - 02:00 - 02:15 : Quick self-quiz to lock in retention.";
            }
            String fullReport = "STRESS LEVEL RESULT: " + level + "\n\n" + examSupport + "\n\n" + studySchedule;
            planOutput.setText(fullReport);
            VoiceSpeaker.speak("Your stress score is " + score + " out of 100. " + level + ". Personalized study plan generated.");
        });

        VBox leftCol = new VBox(12, kicker, title, slidersBox, calcBtn);
        leftCol.getStyleClass().add("card");

        Label rightTitle = new Label("Exam Stress Support & Personalized Study Schedule");
        rightTitle.getStyleClass().add("card-title");
        VBox rightCol = new VBox(10, rightTitle, planOutput);
        rightCol.getStyleClass().add("card");
        HBox.setHgrow(rightCol, Priority.ALWAYS);

        HBox wrapper = new HBox(16, leftCol, rightCol);
        wrapper.setPadding(new Insets(16));
        return new Tab("Stress & Study Plan", wrapper);
    }

    private javafx.scene.Node createCyberBackdrop() {
        javafx.scene.canvas.Canvas canvas = new javafx.scene.canvas.Canvas(1440, 900);
        javafx.scene.canvas.GraphicsContext g = canvas.getGraphicsContext2D();

        // Deep Obsidian radial base
        g.setFill(new javafx.scene.paint.RadialGradient(
                0, 0, 0.25, 0.2, 0.85, true, javafx.scene.paint.CycleMethod.NO_CYCLE,
                new javafx.scene.paint.Stop(0.0, javafx.scene.paint.Color.web("#1c1016")),
                new javafx.scene.paint.Stop(0.55, javafx.scene.paint.Color.web("#0d0f14")),
                new javafx.scene.paint.Stop(1.0, javafx.scene.paint.Color.web("#07080b"))
        ));
        g.fillRect(0, 0, 1440, 900);

        // Ambient Crimson & Indigo neural glow orbs
        g.setFill(new javafx.scene.paint.RadialGradient(
                0, 0, 0.82, 0.18, 0.42, true, javafx.scene.paint.CycleMethod.NO_CYCLE,
                new javafx.scene.paint.Stop(0.0, javafx.scene.paint.Color.web("#d41414", 0.22)),
                new javafx.scene.paint.Stop(1.0, javafx.scene.paint.Color.TRANSPARENT)
        ));
        g.fillOval(720, -80, 760, 760);

        g.setFill(new javafx.scene.paint.RadialGradient(
                0, 0, 0.15, 0.85, 0.45, true, javafx.scene.paint.CycleMethod.NO_CYCLE,
                new javafx.scene.paint.Stop(0.0, javafx.scene.paint.Color.web("#3b1d5e", 0.24)),
                new javafx.scene.paint.Stop(1.0, javafx.scene.paint.Color.TRANSPARENT)
        ));
        g.fillOval(-120, 420, 780, 780);

        // Subtle architectural grid + neural constellation lines
        g.setStroke(javafx.scene.paint.Color.web("#ffffff", 0.035));
        g.setLineWidth(1.0);
        for (int x = 0; x < 1440; x += 48) g.strokeLine(x, 0, x, 900);
        for (int y = 0; y < 900; y += 48) g.strokeLine(0, y, 1440, y);

        g.setStroke(javafx.scene.paint.Color.web("#d41414", 0.14));
        g.setLineWidth(1.2);
        double[][] pts = {{180,160},{420,240},{690,140},{980,260},{1240,180},{310,540},{640,490},{920,610},{1190,520}};
        for (int i = 0; i < pts.length - 1; i++) {
            g.strokeLine(pts[i][0], pts[i][1], pts[i+1][0], pts[i+1][1]);
            g.setFill(javafx.scene.paint.Color.web("#ff3b3b", 0.35));
            g.fillOval(pts[i][0] - 3, pts[i][1] - 3, 6, 6);
        }
        canvas.setMouseTransparent(true);
        return canvas;
    }
}