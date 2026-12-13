package com.emotrix.safety;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Phrase-based safety screen run on every student message BEFORE any other processing.
 * It deliberately does not depend on emotion classification. It can miss indirect wording, so it is a
 * safety net, not a risk assessment. Resource numbers are configurable and must be verified locally.
 */
public final class StudentSafetySupportService {
    private static final List<Pattern> PATTERNS = List.of(
            p("kill myself"), p("end my life"), p("suicid"), p("want to die"), p("wanna die"),
            p("self[- ]?harm"), p("hurt myself"), p("harm myself"), p("don'?t want to (live|be alive)"),
            p("no reason to live"), p("end it all"), p("better off without me"), p("cut myself"));

    private final List<String> resources;

    public StudentSafetySupportService(List<String> resources) { this.resources = List.copyOf(resources); }

    /** Defaults for India (Bengaluru deployment). Verify numbers before real use. */
    public static StudentSafetySupportService withIndiaDefaults() {
        return new StudentSafetySupportService(List.of(
                "Emergency services (India): 112",
                "Tele-MANAS mental health helpline (India): 14416 - please verify this is still current",
                "A trusted person near you: a friend, family member, hostel warden or faculty member",
                "Your campus counselor"));
    }

    public SafetyAssessment assess(String text) {
        if (text == null) return SafetyAssessment.none();
        String t = text.toLowerCase().replace('\u2019', '\'');
        for (Pattern p : PATTERNS) {
            if (p.matcher(t).find()) {
                return new SafetyAssessment(true,
                        "I'm really sorry you're going through this, and I'm glad you told me. What you're feeling matters. "
                      + "I'm not a medical or emergency service, so please reach out to someone who can be with you right now: "
                      + "a person you trust, or emergency services or a qualified professional. "
                      + "If you might act on these thoughts, please contact emergency services immediately. "
                      + "You don't have to handle this alone.", resources);
            }
        }
        return SafetyAssessment.none();
    }

    private static Pattern p(String re) { return Pattern.compile(re); }
}
