# AI / Model Documentation (what is real and what is not)

| Component | Method | Is it a trained model? |
|---|---|---|
| Text sentiment/emotion hints | Lexicon + negation + intensifiers (`SentimentAnalyzer`) | **No.** Rule-based baseline; labelled in every result |
| Problem classification | Keyword matching (`StudentProblemAnalysisService`) | **No** |
| Question selection | Rule-based follow-up engine | **No** |
| Companion | Scripted flow over the question engine | **No. Not an LLM** and says so |
| Behavior patterns | Window comparison (latest 7 vs previous 7 days), standard deviation | Statistics, not ML |
| Voice | RMS energy, adaptive voice activity, pause runs, autocorrelation pitch (60-400 Hz), energy-peak rhythm proxy | Signal processing. **No emotion label produced** |
| Face detection | OpenCV Haar cascade | Classical detector; needs XML file |
| Face expression | FER+ ONNX (`emotion-ferplus-8.onnx`) via ONNX Runtime | Real pretrained model **if you supply it**. Not executed in the build environment |
| Fusion | Weighted evidence: self-report .50, text .20, behavior .15, face .10, voice .05, times confidence | Hand-set weights, not learned |

Fusion behaviour: self-report wins; conflicts and uncertain signals are reported, not hidden; face/voice alone never yields a label;
student correction overrides. The BEHAVIOR signal (STRESSED at 0.4 confidence) is produced only when two or more of reduced sleep,
higher workload, repeated procrastination, few breaks are present. That mapping is a design choice, not a validated finding.

Known weaknesses: lexicon misses sarcasm, code-mixed text (e.g. Hinglish), and most non-English; the safety phrase list can miss indirect wording;
FER+ accuracy varies with lighting, pose, age and skin tone and it is trained on posed/actor-style expressions.

## Enabling the expression model
1. Download `emotion-ferplus-8.onnx` from the ONNX Model Zoo. 2. Set `EMOTRIX_FER_MODEL_PATH`. 3. Start the camera tab; status text confirms loading.
Verify the output class order against the model card before trusting labels (`OnnxExpressionClassifier.RAW`).
