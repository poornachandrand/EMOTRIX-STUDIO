import com.emotrix.emotion.*;
import com.emotrix.nlp.*;
import com.emotrix.safety.*;
import com.emotrix.problem.*;
import com.emotrix.questionnaire.*;
import com.emotrix.conversation.*;
import com.emotrix.behavioral.*;
import com.emotrix.recommendation.*;
import com.emotrix.voice.*;
import java.time.LocalDate;
import java.util.*;

public class Smoke {
    static int fails = 0;
    static void check(boolean ok, String name) { System.out.println((ok ? "PASS " : "FAIL ") + name); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MultimodalEmotionEngine fusion = new MultimodalEmotionEngine();
        // self-report priority + neutral face + missing modalities
        var r = fusion.analyze(List.of(
                new ModalitySignal(Modality.SELF_REPORT, EmotionLabel.STRESSED, 0.9, "chose stressed"),
                new ModalitySignal(Modality.FACE, EmotionLabel.NEUTRAL, 0.6, "neutral expression")), Optional.empty(), List.of());
        check(r.label().get() == EmotionLabel.STRESSED, "self-report priority");
        check(r.missingModalities().contains(Modality.VOICE) && r.missingModalities().contains(Modality.TEXT), "missing modalities listed");
        check(!r.uncertainSignals().isEmpty(), "neutral face recorded as uncertain");
        // face alone never classifies
        var r2 = fusion.analyze(List.of(new ModalitySignal(Modality.FACE, EmotionLabel.SAD, 1.0, "")), Optional.empty(), List.of());
        check(r2.label().isEmpty(), "face alone -> no forced label");
        // conflict
        var r3 = fusion.analyze(List.of(
                new ModalitySignal(Modality.SELF_REPORT, EmotionLabel.HAPPY, 0.9, ""),
                new ModalitySignal(Modality.TEXT, EmotionLabel.SAD, 0.7, "sad wording")), Optional.empty(), List.of());
        check(r3.label().get() == EmotionLabel.HAPPY && r3.conflicts().size() == 1 && r3.uncertainty() > 0.1, "conflict reported");
        // correction
        var r4 = fusion.analyze(List.of(new ModalitySignal(Modality.SELF_REPORT, EmotionLabel.SAD, 0.9, "")),
                Optional.of(EmotionLabel.RELAXED), List.of());
        check(r4.userCorrected() && r4.label().get() == EmotionLabel.RELAXED, "student correction wins");
        // no signals
        check(fusion.analyze(List.of(), Optional.empty(), List.of()).label().isEmpty(), "no data -> no label");
        String ex = new ExplainabilityEngine().explain(r, List.of("test")).toText();
        check(ex.contains("cannot determine") || ex.contains("cannot determine".toUpperCase()) || ex.contains("What EMOTRIX cannot determine"), "explanation contains limits");

        // text
        var s = new SentimentAnalyzer();
        var t = s.analyze("I am very stressed because my exams are next week");
        check(t.hint().isPresent() && t.hint().get() == EmotionLabel.STRESSED && t.polarity() < 0, "stress text");
        check(s.analyze("I am not happy").polarity() < 0, "negation");
        check(s.analyze("").confidence() == 0, "empty text");

        // safety
        var safety = StudentSafetySupportService.withIndiaDefaults();
        check(safety.assess("I want to end my life").concern(), "safety triggers");
        check(!safety.assess("exams are killing my schedule").concern(), "safety no false trigger");

        // problem classification + question engine
        var probs = new StudentProblemAnalysisService();
        check(probs.classify("I have exams next week and feel stressed").get(0).category() == ProblemCategory.EXAM_STRESS, "classify exam");
        var bank = new QuestionBankService();
        var qe = new DynamicQuestionEngine(bank);
        var sess = qe.start(ProblemCategory.ACADEMIC_PRESSURE);
        Question q1 = qe.next(sess).get();
        check(q1.id().equals("acad.exams"), "first question");
        qe.answer(sess, "yes");
        check(qe.next(sess).get().id().equals("acad.subjects"), "follow-up inserted after yes");
        try { qe.answer(sess, "abc"); check(false, "invalid number rejected"); } catch (IllegalArgumentException e) { check(true, "invalid number rejected"); }
        qe.answer(sess, "5 subjects");
        check(qe.next(sess).get().id().equals("acad.hardest"), "hardest subject asked next");
        Set<String> seen = new HashSet<>();
        boolean dup = false;
        qe.answer(sess, "Mathematics");
        while (true) {
            var nq = qe.next(sess);
            if (nq.isEmpty()) break;
            if (!seen.add(nq.get().id())) dup = true;
            qe.skip(sess);
        }
        check(!dup && qe.isComplete(sess), "no repeats, completes, skip works");
        check(sess.answers().get("acad.subjects").equals("5"), "answers remembered");

        // conversation
        var conv = new StudentWellBeingConversationService(safety, probs, qe, new PersonalizedSolutionEngine());
        var st = conv.newConversation();
        var rep = conv.reply(st, "I am stressed because I have examinations next week");
        check(rep.text().contains("Are you worried about upcoming examinations?"), "conversation asks first question: " + rep.text());
        conv.reply(st, "yes");
        rep = conv.reply(st, "five");
        check(rep.text().toLowerCase().contains("number"), "invalid number -> clarification");
        rep = conv.reply(st, "5");
        check(rep.text().contains("most difficulty"), "asks hardest subject: " + rep.text());
        rep = conv.reply(st, "Mathematics");
        check(rep.text().contains("syllabus"), "asks syllabus completion");
        int guard = 0;
        while (!st.finished() && guard++ < 30) rep = conv.reply(st, "skip");
        check(st.finished() && !rep.recommendations().isEmpty() && rep.text().contains("not guarantees"), "conversation finishes with recs");
        var sRep = conv.reply(conv.newConversation(), "I want to die");
        check(sRep.safetyTriggered() && !sRep.safetyResources().isEmpty(), "conversation safety path");

        // behavioral
        List<DailyRecord> recs = new ArrayList<>();
        LocalDate d0 = LocalDate.of(2026, 11, 1);
        for (int i = 0; i < 14; i++) {
            boolean late = i >= 7;
            recs.add(new DailyRecord(d0.plusDays(i), late ? 4.0 : 7.0, late ? 5.0 : 7.5, late ? 6.0 : 3.0,
                    late && i % 2 == 0, late ? 0 : 3, !late, late ? 3.0 : 7.0));
        }
        var pats = new BehavioralPatternEngine().detect(recs);
        Set<String> names = new HashSet<>();
        pats.forEach(p -> names.add(p.name()));
        check(names.containsAll(Set.of("Declining self-reported mood", "Reduced sleep", "Increased academic workload",
                "Repeated procrastination", "Few breaks", "Reduced physical activity", "Lower self-reported motivation")), "patterns found: " + names);
        check(new BehavioralPatternEngine().detect(recs.subList(0, 3)).isEmpty(), "too little data -> no patterns");

        // voice: 200 Hz tone, 2s, then silence gap
        float sr = 16000f;
        int n = (int) (sr * 3);
        byte[] pcm = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            double t0 = i / (double) sr;
            boolean silent = t0 > 1.0 && t0 < 1.6;
            double v = silent ? 0 : 0.4 * Math.sin(2 * Math.PI * 200 * t0);
            short sv = (short) (v * 32767);
            pcm[2 * i] = (byte) (sv & 0xFF); pcm[2 * i + 1] = (byte) ((sv >> 8) & 0xFF);
        }
        var vf = new AudioFeatureExtractor().extract(pcm, sr);
        check(Math.abs(vf.medianPitchHz() - 200) < 5, "pitch ~200 Hz: " + vf.medianPitchHz());
        check(vf.pauseCount() == 1 && vf.totalPauseSec() > 0.4, "pause detected: " + vf.pauseCount() + "/" + vf.totalPauseSec());
        check(vf.voicedFraction() > 0.5 && vf.voicedFraction() < 0.9, "voiced fraction " + vf.voicedFraction());
        try { new AudioFeatureExtractor().extract(new byte[100], sr); check(false, "short audio rejected"); } catch (IllegalArgumentException e) { check(true, "short audio rejected"); }

        // recommendations
        var recsOut = new PersonalizedSolutionEngine().generate(ProblemCategory.SLEEP_PROBLEMS, Map.of("sleep.hours", "4", "sleep.phone", "yes"), List.of());
        check(recsOut.get(0).priority() == Recommendation.Priority.HIGH && !recsOut.get(0).steps().isEmpty(), "sleep recs prioritised");
        for (ProblemCategory c : ProblemCategory.values())
            check(!new PersonalizedSolutionEngine().generate(c, Map.of(), List.of()).isEmpty(), "recs exist for " + c);

        System.out.println(fails == 0 ? "ALL OK" : fails + " FAILURES");
        System.exit(fails == 0 ? 0 : 1);
    }
}
