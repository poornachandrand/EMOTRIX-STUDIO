# EMOTRIX Architecture

```
 JavaFX desktop (standalone)          REST clients
   Companion | Voice | Camera              |
         |        |       |                v
         |        |       |        Spring MVC controllers  --- Spring Security (Basic, roles, stateless)
         |        |       |                |
         v        v       v                v
   +---------------- Engine layer (pure Java, no Spring) ----------------+
   | safety | problem | questionnaire | conversation | nlp | behavioral   |
   | voice (features) | facial (OpenCV + ONNX) | emotion (fusion,        |
   | explainability) | recommendation                                    |
   +--------------------------------+------------------------------------+
                                    |
                      Services (consent, audit, account, student data, counselor access, report)
                                    |
                      Spring Data JPA / Hibernate  ->  MySQL (H2 for dev/test)
```

## Rules enforced in code
1. Self-report outranks camera/voice (`Modality` weights; `MultimodalEmotionEngine`).
2. Missing modality is listed, never treated as negative.
3. Face or voice alone can never force a label.
4. Student correction overrides automatic output.
5. Safety screening runs before any other processing of a message.
6. Camera/voice results are stored only after consent, as values, never images or audio.
7. Counselors see a student's summary only while COUNSELOR_SHARING consent is active; every attempt is audited.
8. Admins can list accounts and create counselors; no admin endpoint exposes moods, journals or biometrics.

## Use cases
Student: register, check in, talk to Companion, journal, track habits/study, get/rate recommendations, export or delete data, manage consent, request counselor appointment, download PDF report.
Counselor: view consented summaries, manage appointments. Admin: list users, create counselors.

## Sequence: Companion message
Client -> `POST /api/companion/message` -> `CompanionController` -> `StudentWellBeingConversationService.reply`
-> safety screen -> classify problem -> `DynamicQuestionEngine.next/answer` -> reply.
When the question flow ends: summary + `PersonalizedSolutionEngine` -> persisted as `StudentProblem` + `RecommendationEntity`.

## Sequence: fusion
Client -> `POST /api/emotion/analyze` -> build signals (self-report, text, consented face/voice, behavior from stored habits)
-> `MultimodalEmotionEngine.analyze` -> `ExplainabilityEngine.explain` -> label (or none), confidence, uncertainty, explanation.
