package com.emotrix.questionnaire;

import com.emotrix.problem.ProblemCategory;
import java.util.*;
import java.util.function.Predicate;

/** Holds the question bank and follow-up rules. */
public final class QuestionBankService {

    public record FollowUpRule(String parentId, Predicate<String> trigger, Question followUp) {
    }

    private final Map<ProblemCategory, List<Question>> bank = new EnumMap<>(ProblemCategory.class);
    private final Map<String, Question> byId = new HashMap<>();
    private final List<FollowUpRule> rules = new ArrayList<>();

    public QuestionBankService() {
        ProblemCategory ap = ProblemCategory.ACADEMIC_PRESSURE;
        add(ap, "acad.exams", "Are you worried about upcoming examinations?", QuestionType.YES_NO);
        add(ap, "acad.syllabus", "Is your syllabus incomplete?", QuestionType.YES_NO);
        add(ap, "acad.difficult", "Are particular subjects difficult for you?", QuestionType.YES_NO);
        add(ap, "acad.time", "Are you struggling to manage your time?", QuestionType.YES_NO);
        add(ap, "acad.disappoint", "Are you worried about disappointing someone?", QuestionType.YES_NO);
        add(ap, "acad.hours", "How many hours do you study daily?", QuestionType.NUMBER);
        Question subjects = q(ap, "acad.subjects", "How many subjects do you need to prepare for?", QuestionType.NUMBER);
        Question hardest = q(ap, "acad.hardest", "Which subject is currently giving you the most difficulty?", QuestionType.TEXT);
        Question done = q(ap, "acad.completed", "Roughly how much of that subject's syllabus have you completed?", QuestionType.TEXT);
        register(subjects); register(hardest); register(done);
        follow("acad.exams", a -> a.equals("yes"), subjects);
        follow("acad.subjects", a -> true, hardest);
        follow("acad.hardest", a -> true, done);
        follow("acad.difficult", a -> a.equals("yes"), hardest);
        // exam stress shares the academic questions
        bank.put(ProblemCategory.EXAM_STRESS, bank.get(ap));

        ProblemCategory pr = ProblemCategory.PROCRASTINATION;
        add(pr, "proc.postpone", "Do you postpone important tasks?", QuestionType.YES_NO);
        add(pr, "proc.distract", "What usually distracts you?", QuestionType.TEXT);
        add(pr, "proc.start", "Is it difficult to start studying?", QuestionType.YES_NO);
        add(pr, "proc.large", "Do you feel overwhelmed by large tasks?", QuestionType.YES_NO);
        add(pr, "proc.schedule", "Do you have a daily schedule?", QuestionType.YES_NO);

        ProblemCategory ca = ProblemCategory.CAREER_CONFUSION;
        add(ca, "car.interest", "Do you know which career interests you?", QuestionType.YES_NO);
        add(ca, "car.skills", "Are you confused about which skills to learn?", QuestionType.YES_NO);
        add(ca, "car.compare", "Are you comparing your progress with others?", QuestionType.YES_NO);
        add(ca, "car.goal", "Do you have a career goal?", QuestionType.YES_NO);
        add(ca, "car.roadmap", "Would you prefer a structured learning roadmap?", QuestionType.YES_NO);

        ProblemCategory sl = ProblemCategory.SLEEP_PROBLEMS;
        add(sl, "sleep.hours", "How many hours do you sleep?", QuestionType.NUMBER);
        add(sl, "sleep.phone", "Do you use your phone late at night?", QuestionType.YES_NO);
        add(sl, "sleep.wake", "Do you wake up frequently?", QuestionType.YES_NO);
        add(sl, "sleep.regular", "Is your sleep schedule consistent?", QuestionType.YES_NO);
        add(sl, "sleep.study", "Does your sleep affect your studies?", QuestionType.YES_NO);
        Question keepsUp = q(sl, "sleep.keepsup", "What usually keeps you awake?", QuestionType.TEXT);
        register(keepsUp);
        follow("sleep.hours", a -> parse(a) < 6, keepsUp);

        ProblemCategory lo = ProblemCategory.LONELINESS;
        add(lo, "lone.trust", "Do you have someone you trust?", QuestionType.YES_NO);
        add(lo, "lone.friends", "Do you regularly interact with friends?", QuestionType.YES_NO);
        add(lo, "lone.avoid", "Have you been avoiding social activities?", QuestionType.YES_NO);
        add(lo, "lone.help", "Would you like suggestions for improving social connections?", QuestionType.YES_NO);

        ProblemCategory cc = ProblemCategory.LACK_OF_CONCENTRATION;
        add(cc, "conc.when", "When is it hardest to concentrate?", QuestionType.TEXT);
        add(cc, "conc.phone", "Does your phone interrupt your study time?", QuestionType.YES_NO);
        add(cc, "conc.sleep", "How many hours did you sleep last night?", QuestionType.NUMBER);
        add(cc, "conc.breaks", "Do you take regular breaks while studying?", QuestionType.YES_NO);

        ProblemCategory lc = ProblemCategory.LOW_CONFIDENCE;
        add(lc, "conf.area", "In which area do you feel least confident?", QuestionType.TEXT);
        add(lc, "conf.compare", "Do you often compare yourself with other students?", QuestionType.YES_NO);
        add(lc, "conf.wins", "Can you name one thing you did well this week?", QuestionType.TEXT);

        ProblemCategory ff = ProblemCategory.FEAR_OF_FAILURE;
        add(ff, "fail.what", "What are you most afraid will happen?", QuestionType.TEXT);
        add(ff, "fail.others", "Is this mostly about other people's expectations?", QuestionType.YES_NO);
        add(ff, "fail.avoid", "Are you avoiding tasks because you fear the result?", QuestionType.YES_NO);

        ProblemCategory mo = ProblemCategory.LACK_OF_MOTIVATION;
        add(mo, "mot.since", "How long have you felt unmotivated, in days?", QuestionType.NUMBER);
        add(mo, "mot.interest", "Is there anything you still enjoy working on?", QuestionType.TEXT);
        add(mo, "mot.routine", "Are you satisfied with your daily routine?", QuestionType.YES_NO);

        ProblemCategory tm = ProblemCategory.TIME_MANAGEMENT;
        add(tm, "time.plan", "Do you plan your week in advance?", QuestionType.YES_NO);
        add(tm, "time.hours", "How many hours do you study daily?", QuestionType.NUMBER);
        add(tm, "time.waste", "What takes most of your unplanned time?", QuestionType.TEXT);

        ProblemCategory fi = ProblemCategory.FINANCIAL_DIFFICULTIES;
        add(fi, "fin.what", "What is the main financial worry (fees, living costs, other)?", QuestionType.TEXT);
        add(fi, "fin.aid", "Have you checked scholarship or financial aid options at your institution?", QuestionType.YES_NO);
        add(fi, "fin.talk", "Is there an adult you trust you could discuss this with?", QuestionType.YES_NO);

        for (ProblemCategory c : new ProblemCategory[]{ProblemCategory.FAMILY_PROBLEMS,
                ProblemCategory.RELATIONSHIP_PROBLEMS, ProblemCategory.PERSONAL_PROBLEMS, ProblemCategory.OTHER}) {
            String p = c.name().toLowerCase();
            add(c, p + ".what", "Would you like to describe what is happening, as much as you are comfortable sharing?", QuestionType.TEXT);
            add(c, p + ".impact", "How much is this affecting your studies or daily life, from 1 to 10?", QuestionType.SCALE_1_10);
            add(c, p + ".trust", "Is there someone you trust that you can talk to about this?", QuestionType.YES_NO);
        }
    }

    public List<Question> forCategory(ProblemCategory c) { return bank.getOrDefault(c, bank.get(ProblemCategory.OTHER)); }
    public Question byId(String id) { return byId.get(id); }
    public List<Question> followUps(String parentId, String answer) {
        List<Question> out = new ArrayList<>();
        for (FollowUpRule r : rules) if (r.parentId().equals(parentId) && r.trigger().test(answer)) out.add(r.followUp());
        return out;
    }

    static double parse(String s) {
        try { return Double.parseDouble(s.trim()); } catch (RuntimeException e) { return Double.NaN; }
    }

    private void add(ProblemCategory c, String id, String text, QuestionType t) {
        Question q = q(c, id, text, t);
        bank.computeIfAbsent(c, k -> new ArrayList<>()).add(q);
        register(q);
    }
    private Question q(ProblemCategory c, String id, String text, QuestionType t) { return new Question(id, text, t, c); }
    private void register(Question q) { byId.put(q.id(), q); }
    private void follow(String parent, Predicate<String> trigger, Question q) { rules.add(new FollowUpRule(parent, trigger, q)); }
}
