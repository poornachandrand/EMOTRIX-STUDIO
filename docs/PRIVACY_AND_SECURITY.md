# Privacy and Security
- Camera and microphone are opt-in per session (checkbox in the client) and per account (consent records, required by the API before results are stored).
- Frames and audio are processed in memory. Only labels/features are stored. Raw audio can be deleted in the client.
- Consent is an append-only history; the latest record wins; no record means no consent.
- Counselors: summary access only with COUNSELOR_SHARING consent, limited to moods and patterns; denied and successful access are audit-logged.
  A student who requests an appointment shares their name and note with that counselor.
- Admins cannot read moods, journals or biometric results through any endpoint.
- Passwords: BCrypt. Stateless HTTP Basic over HTTPS (**deploy behind TLS**). CSRF disabled deliberately because there are no cookie sessions; re-enable if a browser session UI is added.
- Account deletion and JSON export are implemented. Audit log excludes sensitive content.
- Not done: encryption at rest for journals, rate limiting / lockout, email delivery for resets, token-based auth (Basic sends credentials each request).
- Safety: phrase screening on every Companion message and journal entry returns compassionate guidance and resources. It is not a risk assessment and can miss cases.
