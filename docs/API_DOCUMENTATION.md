# REST API
Auth: HTTP Basic (email + password). Stateless. JSON bodies. Errors: `{"error":"..."}` with 400/403/404/409.

| Method & path | Role | Purpose |
|---|---|---|
| GET /api/health | public | liveness |
| POST /api/auth/register | public | create STUDENT account `{email,password(>=8),fullName}` |
| POST /api/auth/password-reset/request, /confirm | public | reset workflow (token logged, 30 min, single use) |
| POST /api/mood, GET /api/mood?page&size | student | check-in (mood from the 12 options, intensity 1-10, all optional except mood); paged history |
| POST /api/behavior | student | upsert a day: sleep, study, breaks, exercise, mood, motivation, procrastinated |
| GET /api/patterns | student | detected patterns with the observations used |
| POST /api/journal | student | store entry; returns text analysis (labelled baseline) and safety info |
| POST /api/study/start, /api/study/{id}/stop | student | study sessions |
| POST /api/companion/start, /message | student | rule-based Companion conversation |
| GET /api/recommendations; POST /api/recommendations/{id}/feedback | student | status ACCEPTED/REJECTED/COMPLETED, rating 1-5, note |
| GET/POST /api/consent | student | CAMERA, MICROPHONE, COUNSELOR_SHARING |
| POST /api/analysis/face, /voice | student | store values only; requires consent |
| POST /api/emotion/analyze | student | fusion + explanation |
| POST/GET /api/appointments | student | request / list |
| GET /api/report/pdf | student | PDF report |
| GET /api/account/export; DELETE /api/account | student | export / delete all data |
| GET /api/counselor/students/{id}/summary | counselor | 403 unless student consented |
| GET /api/counselor/appointments; PUT /api/counselor/appointments/{id} | counselor | manage |
| GET /api/admin/users; POST /api/admin/counselors | admin | account management |
