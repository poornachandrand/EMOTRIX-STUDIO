# Testing
- `scripts/engine-smoke.sh` compiles the framework-free engines with plain `javac` and runs 50+ checks (fusion, missing/conflicting signals, correction, text, safety,
  question engine, conversation, behavior patterns, audio features on a synthetic 200 Hz tone, recommendations). Last run: all passing.
- JUnit 5 + Mockito tests under `src/test/java` mirror these checks and add consent, registration/validation, account deletion and counselor-denial tests.
  Plus a Spring context test on H2. **These have not been run yet**: run `mvn test`.
- Not covered: HTTP-level security tests (MockMvc), OpenCV/ONNX paths, JavaFX UI, real microphone capture.
