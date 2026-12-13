package com.emotrix.controller;

import com.emotrix.behavioral.BehavioralPattern;
import com.emotrix.dto.Dtos.FusionRequest;
import com.emotrix.emotion.*;
import com.emotrix.entity.ConsentType;
import com.emotrix.nlp.TextAnalysisService;
import com.emotrix.security.CurrentUser;
import com.emotrix.service.ConsentService;
import com.emotrix.service.StudentDataService;
import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/emotion")
public class EmotionController {
    private final MultimodalEmotionEngine engine;
    private final ExplainabilityEngine explain;
    private final TextAnalysisService text;
    private final StudentDataService data;
    private final ConsentService consent;
    private final CurrentUser current;

    public EmotionController(MultimodalEmotionEngine engine, ExplainabilityEngine explain, TextAnalysisService text,
                             StudentDataService data, ConsentService consent, CurrentUser current) {
        this.engine = engine; this.explain = explain; this.text = text; this.data = data; this.consent = consent; this.current = current;
    }

    @PostMapping("/analyze")
    public Map<String, Object> analyze(Authentication a, @RequestBody FusionRequest r) {
        var user = current.require(a);
        List<ModalitySignal> signals = new ArrayList<>();
        if (r.selfReportedMood() != null && !r.selfReportedMood().isBlank()) {
            EmotionLabel l = EmotionLabel.parse(r.selfReportedMood()).orElseThrow(() -> new IllegalArgumentException("Unknown mood"));
            signals.add(new ModalitySignal(Modality.SELF_REPORT, l, 0.9, "you reported feeling " + l.name().toLowerCase()));
        }
        if (r.text() != null && !r.text().isBlank()) {
            var tr = text.analyze(r.text());
            text.toSignal(tr).ifPresent(signals::add);
        }
        if (r.faceLabel() != null && !r.faceLabel().isBlank()) {
            consent.require(user.id, ConsentType.CAMERA);
            EmotionLabel l = EmotionLabel.parse(r.faceLabel()).orElse(EmotionLabel.UNCERTAIN);
            signals.add(new ModalitySignal(Modality.FACE, l, r.faceConfidence() == null ? 0.0 : r.faceConfidence(), "camera expression estimate"));
        }
        if (r.voiceNote() != null && !r.voiceNote().isBlank()) {
            consent.require(user.id, ConsentType.MICROPHONE);
            signals.add(new ModalitySignal(Modality.VOICE, EmotionLabel.UNCERTAIN, 0.0, r.voiceNote()));
        }
        List<BehavioralPattern> patterns = data.patterns(user.id);
        Set<String> names = new HashSet<>();
        patterns.forEach(p -> names.add(p.name()));
        int load = 0;
        for (String n : List.of("Reduced sleep", "Increased academic workload", "Repeated procrastination", "Few breaks")) if (names.contains(n)) load++;
        if (load >= 2) signals.add(new ModalitySignal(Modality.BEHAVIOR, EmotionLabel.STRESSED, 0.4,
                "recorded habits: " + String.join(", ", names)));

        Optional<EmotionLabel> correction = r.studentCorrection() == null ? Optional.empty() : EmotionLabel.parse(r.studentCorrection());
        EmotionResult res = engine.analyze(signals, correction, data.recentMoodLabels(user.id, 5));
        var ex = explain.explain(res, List.of());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("label", res.label().map(Enum::name).orElse(null));
        out.put("confidence", res.confidence());
        out.put("uncertainty", res.uncertainty());
        out.put("userCorrected", res.userCorrected());
        out.put("supporting", res.supporting());
        out.put("conflicts", res.conflicts());
        out.put("uncertainSignals", res.uncertainSignals());
        out.put("explanation", ex.toText());
        return out;
    }
}
