package com.emotrix.service;

import com.emotrix.behavioral.*;
import com.emotrix.dto.Dtos.*;
import com.emotrix.emotion.EmotionLabel;
import com.emotrix.entity.*;
import com.emotrix.exception.NotFoundException;
import com.emotrix.nlp.TextAnalysisResult;
import com.emotrix.nlp.TextAnalysisService;
import com.emotrix.problem.StudentProblemAnalysisService.ProblemSummary;
import com.emotrix.recommendation.Recommendation;
import com.emotrix.repository.*;
import com.emotrix.safety.SafetyAssessment;
import com.emotrix.safety.StudentSafetySupportService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persistence-backed student features: mood, habits, journal, study sessions, recommendations, analyses. */
@Service
public class StudentDataService {
    private final MoodEntryRepository moods;
    private final BehavioralRecordRepository behaviors;
    private final JournalEntryRepository journals;
    private final StudySessionRepository sessions;
    private final StudentProblemRepository problems;
    private final RecommendationEntityRepository recos;
    private final FacialAnalysisRepository faces;
    private final VoiceAnalysisRepository voices;
    private final TextAnalysisService text;
    private final StudentSafetySupportService safety;
    private final BehavioralPatternEngine patternEngine;
    private final ConsentService consent;

    public StudentDataService(MoodEntryRepository moods, BehavioralRecordRepository behaviors, JournalEntryRepository journals,
                              StudySessionRepository sessions, StudentProblemRepository problems,
                              RecommendationEntityRepository recos, FacialAnalysisRepository faces,
                              VoiceAnalysisRepository voices, TextAnalysisService text,
                              StudentSafetySupportService safety, BehavioralPatternEngine patternEngine, ConsentService consent) {
        this.moods = moods; this.behaviors = behaviors; this.journals = journals; this.sessions = sessions;
        this.problems = problems; this.recos = recos; this.faces = faces; this.voices = voices;
        this.text = text; this.safety = safety; this.patternEngine = patternEngine; this.consent = consent;
    }

    // ---- mood ----
    @Transactional
    public MoodEntry recordMood(AppUser u, MoodRequest r) {
        if (EmotionLabel.parse(r.mood()).isEmpty()) throw new IllegalArgumentException("Unknown mood: " + r.mood());
        MoodEntry m = new MoodEntry();
        m.user = u; m.mood = r.mood().trim().toUpperCase().replace(' ', '_'); m.intensity = r.intensity();
        m.reason = r.reason(); m.duration = r.duration();
        return moods.save(m);
    }

    @Transactional(readOnly = true)
    public Page<MoodEntry> moods(Long userId, int page, int size) {
        return moods.findByUserId(userId, PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @Transactional(readOnly = true)
    public List<EmotionLabel> recentMoodLabels(Long userId, int n) {
        List<EmotionLabel> out = new ArrayList<>();
        moods(userId, 0, n).forEach(m -> EmotionLabel.parse(m.mood).ifPresent(out::add));
        Collections.reverse(out); // oldest first
        return out;
    }

    // ---- behavior ----
    @Transactional
    public BehavioralRecord recordBehavior(AppUser u, BehaviorRequest r) {
        LocalDate d = r.date() == null ? LocalDate.now() : r.date();
        if (d.isAfter(LocalDate.now())) throw new IllegalArgumentException("Date cannot be in the future");
        BehavioralRecord b = behaviors.findByUserIdAndRecordDate(u.id, d).orElseGet(() -> {
            BehavioralRecord n = new BehavioralRecord(); n.user = u; n.recordDate = d; return n; });
        if (r.sleepHours() != null) b.sleepHours = r.sleepHours();
        if (r.studyHours() != null) b.studyHours = r.studyHours();
        if (r.procrastinated() != null) b.procrastinated = r.procrastinated();
        if (r.breaks() != null) b.breaks = r.breaks();
        if (r.exercised() != null) b.exercised = r.exercised();
        if (r.mood() != null) b.mood = r.mood();
        if (r.motivation() != null) b.motivation = r.motivation();
        return behaviors.save(b);
    }

    @Transactional(readOnly = true)
    public List<BehavioralPattern> patterns(Long userId) {
        List<DailyRecord> recs = behaviors.findByUserIdAndRecordDateGreaterThanEqualOrderByRecordDateAsc(userId, LocalDate.now().minusDays(30))
                .stream().map(b -> new DailyRecord(b.recordDate, b.mood, b.sleepHours, b.studyHours, b.procrastinated,
                        b.breaks, b.exercised, b.motivation)).toList();
        return patternEngine.detect(recs);
    }

    // ---- journal ----
    @Transactional
    public JournalResponse recordJournal(AppUser u, String body) {
        SafetyAssessment sa = safety.assess(body);
        TextAnalysisResult tr = text.analyze(body);
        JournalEntry j = new JournalEntry();
        j.user = u; j.text = body; j.polarity = tr.polarity(); j.analysisConfidence = tr.confidence();
        j = journals.save(j);
        return new JournalResponse(j.id, tr.polarity(), tr.confidence(), tr.hint().map(Enum::name).orElse("none"),
                tr.method(), tr.caveat(), sa.concern(), sa.message(), sa.resources());
    }

    // ---- study ----
    @Transactional
    public StudySession startStudy(AppUser u, StudyStart r) {
        StudySession s = new StudySession();
        s.user = u; s.subject = r.subject(); s.startedAt = Instant.now(); s.plannedTasks = r.plannedTasks();
        return sessions.save(s);
    }

    @Transactional
    public StudySession stopStudy(Long userId, Long sessionId, StudyStop r) {
        StudySession s = sessions.findById(sessionId).filter(x -> x.user.id.equals(userId))
                .orElseThrow(() -> new NotFoundException("Study session not found"));
        if (s.endedAt != null) throw new IllegalArgumentException("Study session already ended");
        s.endedAt = Instant.now(); s.completedTasks = r.completedTasks(); s.breaksTaken = r.breaksTaken();
        return sessions.save(s);
    }

    // ---- problems + recommendations ----
    @Transactional
    public void saveProblemAndRecommendations(AppUser u, ProblemSummary summary, List<Recommendation> recs) {
        StudentProblem p = new StudentProblem();
        p.user = u; p.category = summary.category().name();
        String body = String.join("\n", summary.keyFacts());
        p.summary = body.length() > 4000 ? body.substring(0, 4000) : body;
        problems.save(p);
        for (Recommendation r : recs) {
            RecommendationEntity e = new RecommendationEntity();
            e.user = u; e.concern = r.concern(); e.action = r.action(); e.steps = String.join(" | ", r.steps());
            e.estimatedMinutes = r.estimatedMinutes(); e.priority = r.priority().name(); e.expectedBenefit = r.expectedBenefit();
            recos.save(e);
        }
    }

    @Transactional(readOnly = true)
    public List<RecommendationEntity> recommendations(Long userId) { return recos.findByUserId(userId); }

    @Transactional
    public RecommendationEntity feedback(Long userId, Long id, FeedbackRequest r) {
        RecommendationEntity e = recos.findById(id).filter(x -> x.user.id.equals(userId))
                .orElseThrow(() -> new NotFoundException("Recommendation not found"));
        if (r.status() != null) {
            try { e.status = RecommendationStatus.valueOf(r.status().trim().toUpperCase()); }
            catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Status must be one of ACCEPTED, REJECTED, COMPLETED, SUGGESTED"); }
        }
        if (r.rating() != null) e.rating = r.rating();
        if (r.note() != null) e.feedbackNote = r.note();
        return recos.save(e);
    }

    // ---- device analyses (values only, consent required) ----
    @Transactional
    public FacialAnalysis saveFace(AppUser u, FaceResultRequest r) {
        consent.require(u.id, ConsentType.CAMERA);
        FacialAnalysis f = new FacialAnalysis();
        f.user = u; f.label = r.label(); f.confidence = r.confidence(); f.studentCorrection = r.studentCorrection();
        return faces.save(f);
    }

    @Transactional
    public VoiceAnalysis saveVoice(AppUser u, VoiceResultRequest r) {
        consent.require(u.id, ConsentType.MICROPHONE);
        VoiceAnalysis v = new VoiceAnalysis();
        v.user = u; v.durationSec = r.durationSec(); v.meanDb = r.meanDb(); v.voicedFraction = r.voicedFraction();
        v.pauseCount = r.pauseCount(); v.medianPitchHz = r.medianPitchHz();
        return voices.save(v);
    }
}
