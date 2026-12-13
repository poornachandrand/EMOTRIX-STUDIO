package com.emotrix.report;

import com.emotrix.behavioral.BehavioralPattern;
import com.emotrix.entity.*;
import com.emotrix.repository.*;
import com.emotrix.service.StudentDataService;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Builds a non-clinical PDF from the student's own stored data only. */
@Service
public class StudentWellBeingReportService {
    private final MoodEntryRepository moods;
    private final BehavioralRecordRepository behaviors;
    private final RecommendationEntityRepository recos;
    private final StudentDataService data;

    public StudentWellBeingReportService(MoodEntryRepository moods, BehavioralRecordRepository behaviors,
                                         RecommendationEntityRepository recos, StudentDataService data) {
        this.moods = moods; this.behaviors = behaviors; this.recos = recos; this.data = data;
    }

    @Transactional(readOnly = true)
    public byte[] buildPdf(AppUser user) {
        List<MoodEntry> ms = moods.findByUserId(user.id);
        List<BehavioralRecord> bs = behaviors.findByUserId(user.id);
        List<RecommendationEntity> rs = recos.findByUserId(user.id);
        List<BehavioralPattern> patterns = data.patterns(user.id);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();
        Font h = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
        doc.add(new Paragraph("EMOTRIX Well-being Report", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18)));
        doc.add(new Paragraph("Prepared for " + user.fullName + ". This is a self-reported summary, not a medical or psychological assessment."));

        doc.add(new Paragraph("\nMood summary", h));
        if (ms.isEmpty()) doc.add(new Paragraph("No mood check-ins recorded yet."));
        else {
            Map<String, Long> counts = ms.stream().collect(Collectors.groupingBy(m -> m.mood, Collectors.counting()));
            String top = counts.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(3).map(e -> e.getKey() + " (" + e.getValue() + ")").collect(Collectors.joining(", "));
            double avgInt = ms.stream().filter(m -> m.intensity != null).mapToInt(m -> m.intensity).average().orElse(Double.NaN);
            doc.add(new Paragraph(ms.size() + " check-ins. Most reported: " + top
                    + (Double.isNaN(avgInt) ? "." : String.format(". Average intensity: %.1f / 10.", avgInt))));
        }

        doc.add(new Paragraph("\nHabits (from your records)", h));
        double sleep = bs.stream().filter(b -> b.sleepHours != null).mapToDouble(b -> b.sleepHours).average().orElse(Double.NaN);
        double study = bs.stream().filter(b -> b.studyHours != null).mapToDouble(b -> b.studyHours).average().orElse(Double.NaN);
        doc.add(new Paragraph(bs.isEmpty() ? "No habit records yet."
                : String.format("%d daily records. Average sleep: %s. Average study time: %s.", bs.size(),
                        Double.isNaN(sleep) ? "not recorded" : String.format("%.1f h", sleep),
                        Double.isNaN(study) ? "not recorded" : String.format("%.1f h", study))));

        doc.add(new Paragraph("\nPatterns noticed", h));
        if (patterns.isEmpty()) doc.add(new Paragraph("No patterns were detected, or there is not yet enough data."));
        for (BehavioralPattern p : patterns) doc.add(new Paragraph("- " + p.name() + ": " + String.join(" ", p.observations())));

        doc.add(new Paragraph("\nRecommendations", h));
        if (rs.isEmpty()) doc.add(new Paragraph("None yet."));
        for (RecommendationEntity r : rs)
            doc.add(new Paragraph("- " + r.action + " [" + r.status + "]" + (r.rating == null ? "" : ", rated " + r.rating + "/5")
                    + (r.feedbackNote == null || r.feedbackNote.isBlank() ? "" : ", your note: " + r.feedbackNote)));

        doc.add(new Paragraph("\nLimitations", h));
        doc.add(new Paragraph("Patterns are associations in your own records, not causes. Camera and voice estimates, when used, "
                + "cannot determine actual emotions. EMOTRIX does not diagnose any condition. If you are struggling, please talk to a "
                + "trusted person or a qualified professional."));
        doc.close();
        return out.toByteArray();
    }
}
