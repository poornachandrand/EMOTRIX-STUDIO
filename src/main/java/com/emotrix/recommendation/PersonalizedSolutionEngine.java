package com.emotrix.recommendation;

import com.emotrix.problem.ProblemCategory;
import com.emotrix.recommendation.Recommendation.Priority;
import java.util.*;

/** Template-based, answer-personalized solutions. Outcomes are never guaranteed. */
public final class PersonalizedSolutionEngine {
    private static final String CAVEAT = " This may help, but results vary from person to person.";

    public List<Recommendation> generate(ProblemCategory cat, Map<String, String> a, List<String> patterns) {
        List<Recommendation> out = new ArrayList<>();
        List<String> pat = patterns == null ? List.of() : patterns;
        switch (cat) {
            case ACADEMIC_PRESSURE, EXAM_STRESS -> {
                List<String> obs = obs(a, "acad.hours", "You report studying about %s hours a day.",
                        "acad.subjects", "You need to prepare for %s subjects.", "acad.hardest", "Hardest subject: %s.");
                out.add(r("Academic pressure", obs, List.of("A large amount of material without a fixed plan can feel unmanageable"),
                        "Build a subject-wise timetable",
                        List.of("List every subject and what is left in each syllabus",
                                "Rank subjects by difficulty" + hardest(a),
                                "Give the hardest subject the most blocks, but touch every subject each day",
                                "Reserve the last day before each exam for revision",
                                "Review the plan for five minutes each evening and adjust"),
                        30, "A visible plan can make the workload easier to approach." + CAVEAT, Priority.HIGH));
                out.add(r("Academic pressure", obs, List.of("Large chapters are hard to start"),
                        "Split chapters into small tasks and use focused sessions",
                        List.of("Cut each chapter into 30-45 minute tasks", "Study 25 minutes, rest 5 minutes", "After four rounds take a 20-minute break", "Tick off each task"),
                        25, "Smaller tasks are easier to begin." + CAVEAT, Priority.MEDIUM));
                out.add(r("Academic pressure", obs, List.of("Information fades without review"),
                        "Schedule short revision sessions",
                        List.of("Reserve 20 minutes daily for yesterday's topics", "Use a weekly revision slot for older topics", "Test yourself instead of rereading"),
                        20, "Regular review can make recall easier." + CAVEAT, Priority.LOW));
            }
            case PROCRASTINATION -> {
                List<String> obs = obs(a, "proc.distract", "Main distraction you named: %s.");
                out.add(r("Procrastination", obs, List.of("Starting feels hard", "Large tasks can look overwhelming"),
                        "Start with a five-minute task",
                        List.of("Pick the smallest piece of the task", "Set a timer for five minutes", "Stop when it ends, or keep going if you want to"),
                        5, "A tiny start can lower the barrier to beginning." + CAVEAT, Priority.HIGH));
                out.add(r("Procrastination", obs, List.of("Distractions compete with study time"),
                        "Remove one distraction before studying",
                        List.of("Name the biggest distraction" + (a.containsKey("proc.distract") ? " (you said: " + a.get("proc.distract") + ")" : ""),
                                "Put it out of reach or mute it for the session", "Note how it went afterwards"),
                        10, "Fewer interruptions can make focus easier." + CAVEAT, Priority.MEDIUM));
                out.add(r("Procrastination", obs, List.of("No clear priorities"),
                        "Set three daily priorities and track them",
                        List.of("Each morning write three tasks", "Do the most important first", "Mark them done at night"),
                        10, "Clear targets can reduce decision fatigue." + CAVEAT, Priority.MEDIUM));
            }
            case SLEEP_PROBLEMS -> {
                double h = num(a, "sleep.hours");
                List<String> obs = obs(a, "sleep.hours", "You report about %s hours of sleep.", "sleep.phone", "Phone use at night: %s.");
                Priority p = !Double.isNaN(h) && h < 6 ? Priority.HIGH : Priority.MEDIUM;
                out.add(r("Sleep", obs, List.of("An irregular schedule can make sleep harder"),
                        "Keep a consistent sleep and wake time",
                        List.of("Pick a wake-up time you can keep daily", "Count back 7-8 hours for bedtime", "Keep the times within an hour, including weekends"),
                        15, "A steady rhythm may improve how rested you feel." + CAVEAT, p));
                out.add(r("Sleep", obs, List.of("Late screen use can delay sleep"),
                        "Reduce screens before bed",
                        List.of("Set a phone cutoff 30-60 minutes before bed", "Charge the phone away from the bed", "Use that time for something calm"),
                        30, "Less late-night screen time can help some people fall asleep." + CAVEAT, "yes".equals(a.get("sleep.phone")) ? Priority.HIGH : Priority.MEDIUM));
                out.add(r("Sleep", obs, List.of("No wind-down routine"),
                        "Create a short bedtime routine and track your sleep",
                        List.of("Do the same two or three calm things nightly", "Note bedtime, wake time and how rested you feel each day"),
                        15, "Tracking shows what actually changes." + CAVEAT, Priority.LOW));
            }
            case CAREER_CONFUSION -> {
                List<String> obs = obs(a, "car.goal", "Do you have a career goal: %s.", "car.compare", "Comparing with others: %s.");
                out.add(r("Career direction", obs, List.of("Unclear interests make choices hard"),
                        "Identify your interest areas",
                        List.of("List subjects or tasks you enjoyed in the last year", "Mark the ones you would do without being asked", "Pick the top three"),
                        30, "Clarity on interests narrows the options." + CAVEAT, Priority.HIGH));
                out.add(r("Career direction", obs, List.of("Too many options"),
                        "Compare two or three career paths",
                        List.of("For each: typical skills, entry roles, and what a week looks like", "Talk to one senior or professional in each", "Note what excites or worries you"),
                        60, "Comparing real details can reduce guesswork." + CAVEAT, Priority.MEDIUM));
                out.add(r("Career direction", obs, List.of("Unsure which skills to learn"),
                        "Build a skill roadmap with weekly goals and a small project",
                        List.of("Choose one path to test for four weeks", "Set one learning goal per week", "Build one small project to apply it"),
                        45, "Small applied steps show whether a path fits." + CAVEAT, Priority.MEDIUM));
            }
            case LONELINESS -> {
                out.add(r("Loneliness", obs(a, "lone.trust", "Someone you trust: %s."), List.of("Few regular contacts"),
                        "Identify trusted people and reach out to one",
                        List.of("Write down two or three people you feel safe with", "Send one of them a simple message", "Suggest a short meetup"),
                        15, "Small contact can ease isolation." + CAVEAT, Priority.HIGH));
                out.add(r("Loneliness", List.of(), List.of("Avoiding social settings can reinforce isolation"),
                        "Try one small social activity this week",
                        List.of("Pick a club, study group or sports slot", "Go once with no commitment", "Reflect on how it felt"),
                        60, "Low-pressure activities are easier to start." + CAVEAT, Priority.MEDIUM));
                out.add(r("Loneliness", List.of(), List.of("Sometimes support from outside friends helps"),
                        "Consider campus support",
                        List.of("Find your institution's counseling service", "Book a first conversation if you are comfortable"),
                        20, "A counselor can offer support suited to you." + CAVEAT, Priority.LOW));
            }
            case LOW_CONFIDENCE, FEAR_OF_FAILURE -> {
                out.add(r(cat.display(), obs(a, "conf.wins", "Something you did well: %s."), List.of("Focusing on shortfalls can hide progress"),
                        "Keep a small-wins log",
                        List.of("Each night write one thing you did well", "Review the list weekly"),
                        5, "Seeing progress can balance self-criticism." + CAVEAT, Priority.HIGH));
                out.add(r(cat.display(), List.of(), List.of("Big goals feel risky"),
                        "Set achievable weekly goals",
                        List.of("Choose two goals you are fairly sure you can do", "Check them off on Sunday", "Raise the difficulty a little next week"),
                        15, "Reachable goals build a record of success." + CAVEAT, Priority.MEDIUM));
                out.add(r(cat.display(), obs(a, "conf.compare", "Comparing with others: %s."), List.of("Comparison can lower confidence"),
                        "Limit comparisons and reflect on your own progress",
                        List.of("Notice when you compare", "Compare with your own past month instead"),
                        10, "Self-based comparison can feel fairer." + CAVEAT, Priority.LOW));
            }
            case LACK_OF_CONCENTRATION -> {
                out.add(r("Concentration", obs(a, "conc.phone", "Phone interrupts study: %s.", "conc.sleep", "Sleep last night: %s hours."),
                        List.of("Interruptions and tiredness both affect focus"),
                        "Use focused sessions with the phone away",
                        List.of("Put the phone in another room", "Work 25 minutes on one task", "Take a 5-minute break away from screens"),
                        30, "Fewer interruptions often help focus." + CAVEAT, Priority.HIGH));
                out.add(r("Concentration", List.of(), List.of("Fatigue lowers attention"),
                        "Protect sleep and breaks", List.of("Aim for a steady bedtime", "Step outside during breaks"), 15,
                        "Rest can support attention." + CAVEAT, Priority.MEDIUM));
            }
            case LACK_OF_MOTIVATION -> {
                out.add(r("Motivation", obs(a, "mot.interest", "Something you still enjoy: %s."), List.of("Big goals feel distant"),
                        "Set one tiny daily goal tied to something you care about",
                        List.of("Choose one small task for tomorrow", "Link it to a reason that matters to you", "Do it first thing"),
                        10, "Small wins can rebuild momentum." + CAVEAT, Priority.HIGH));
                out.add(r("Motivation", List.of(), List.of("Unclear routine"),
                        "Review your daily routine", List.of("Write what a normal day looks like", "Change one thing you dislike"), 20,
                        "A routine you like is easier to keep." + CAVEAT, Priority.LOW));
            }
            case TIME_MANAGEMENT -> {
                out.add(r("Time management", obs(a, "time.waste", "Biggest time drain: %s."), List.of("No weekly plan"),
                        "Plan the week and block your time",
                        List.of("On Sunday list the week's deadlines", "Block study slots in a calendar", "Leave buffer time"),
                        30, "Planning ahead can reduce last-minute pressure." + CAVEAT, Priority.HIGH));
            }
            case FINANCIAL_DIFFICULTIES -> {
                out.add(r("Financial concern", obs(a, "fin.what", "Main worry: %s."), List.of("Money stress can crowd out studying"),
                        "Check institutional support and talk to a trusted adult",
                        List.of("List what you need and by when", "Ask your institution's office about scholarships or fee options", "Discuss options with someone you trust"),
                        45, "Knowing your options can make the situation clearer." + CAVEAT, Priority.HIGH));
            }
            default -> {
                out.add(r(cat.display(), obs(a, cat.name().toLowerCase() + ".impact", "Impact on daily life: %s/10."),
                        List.of("Hard to carry alone"),
                        "Prepare for a supportive conversation",
                        List.of("Write down what you want to say", "Choose someone you trust", "Pick a calm time to talk"),
                        20, "Talking can bring relief or new ideas." + CAVEAT, Priority.HIGH));
                out.add(r(cat.display(), List.of(), List.of("Professional support can help"),
                        "Consider booking a counselor conversation",
                        List.of("Find your campus counseling service", "Request an appointment", "Decide what you want to share"),
                        20, "A counselor can help you think this through." + CAVEAT, Priority.MEDIUM));
            }
        }
        if (!pat.isEmpty()) {
            for (int i = 0; i < out.size(); i++) {
                Recommendation x = out.get(i);
                List<String> o = new ArrayList<>(x.observations());
                o.addAll(pat);
                out.set(i, new Recommendation(x.concern(), o, x.factors(), x.action(), x.steps(), x.estimatedMinutes(), x.expectedBenefit(), x.priority()));
            }
        }
        out.sort(Comparator.comparing(Recommendation::priority));
        return out;
    }

    /** "Request another solution": next recommendation not yet shown, if any. */
    public Optional<Recommendation> alternative(List<Recommendation> all, Set<String> shownActions) {
        return all.stream().filter(x -> !shownActions.contains(x.action())).findFirst();
    }

    private static Recommendation r(String concern, List<String> obs, List<String> factors, String action,
                                    List<String> steps, int mins, String benefit, Priority p) {
        return new Recommendation(concern, obs, factors, action, steps, mins, benefit, p);
    }

    private static List<String> obs(Map<String, String> a, String... kv) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            String v = a.get(kv[i]);
            if (v != null && !v.isBlank()) out.add(String.format(kv[i + 1], v));
        }
        return out;
    }
    private static String hardest(Map<String, String> a) { return a.containsKey("acad.hardest") ? " (you named " + a.get("acad.hardest") + ")" : ""; }
    private static double num(Map<String, String> a, String k) {
        try { return Double.parseDouble(a.get(k)); } catch (RuntimeException e) { return Double.NaN; }
    }
}
