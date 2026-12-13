package com.emotrix.problem;

import java.util.List;

public enum ProblemCategory {
    ACADEMIC_PRESSURE("Academic pressure", "pressure", "academic", "grades", "marks", "cgpa", "syllabus", "backlog"),
    EXAM_STRESS("Exam stress", "exam", "exams", "examination", "viva", "finals", "semester"),
    PROCRASTINATION("Procrastination", "procrastinat", "postpone", "putting off", "last minute", "can't start", "cant start"),
    LACK_OF_CONCENTRATION("Lack of concentration", "concentrat", "focus", "distracted", "attention"),
    CAREER_CONFUSION("Career confusion", "career", "placement", "internship", "which field", "roadmap", "future"),
    RELATIONSHIP_PROBLEMS("Relationship problems", "breakup", "relationship", "girlfriend", "boyfriend", "partner"),
    FAMILY_PROBLEMS("Family problems", "parents", "family", "mother", "father", "sibling"),
    FINANCIAL_DIFFICULTIES("Financial difficulties", "money", "fees", "financial", "loan", "afford", "scholarship"),
    LONELINESS("Loneliness", "lonely", "alone", "no friends", "isolated", "nobody"),
    LOW_CONFIDENCE("Low confidence", "confidence", "insecure", "not good enough", "self-esteem", "inferior"),
    FEAR_OF_FAILURE("Fear of failure", "fail", "failure", "disappoint"),
    LACK_OF_MOTIVATION("Lack of motivation", "motivat", "lazy", "no interest", "bored", "don't feel like"),
    SLEEP_PROBLEMS("Sleep problems", "sleep", "insomnia", "sleepless", "awake at night"),
    TIME_MANAGEMENT("Time management", "time management", "timetable", "manage time", "no time", "schedule"),
    PERSONAL_PROBLEMS("Personal problems", "personal"),
    OTHER("Other");

    private final String display;
    private final List<String> keywords;

    ProblemCategory(String display, String... keywords) { this.display = display; this.keywords = List.of(keywords); }
    public String display() { return display; }
    public List<String> keywords() { return keywords; }
}
