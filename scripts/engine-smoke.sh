#!/usr/bin/env bash
# Compiles the framework-free engines with the JDK compiler only (no Maven needed) and runs a smoke test.
set -e
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
SRC=src/main/java/com/emotrix
FILES=$(for p in emotion nlp safety problem questionnaire conversation behavioral recommendation voice facial; do
  find $SRC/$p -name '*.java' ! -name package-info.java ! -name FaceDetectionService.java ! -name OnnxExpressionClassifier.java ! -name FacialAnalysisService.java; done)
javac -d "$OUT" $FILES scripts/Smoke.java
java -cp "$OUT" Smoke
