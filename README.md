# EMOTRIX Studio — Multimodal Emotion-Aware Student Well-Being Support System

Academic prototype developed for **Object Oriented Programming with Java (25AIAEC37)**, Department of Artificial Intelligence and Machine Learning, **M S Ramaiah Institute of Technology (MSRIT), Bengaluru**.

## Overview
EMOTRIX Studio is a consent-first, non-diagnostic multimodal student well-being reflection platform featuring:
- **JavaFX Desktop Studio (`EmotrixDesktopApp`)**: 7-tab dark Obsidian & Crimson interface with live OpenCV webcam analysis, offline Vosk speech recognition, acoustic prosody analysis, and conversational AI support.
- **Live Java-Web Bridge (`EmotrixWebBridgeServer` on port `8085`)**: Exposes `/api/analyze-frame` and `/api/analyze-voice` endpoints connecting browser WebRTC inputs directly to Java OpenCV and Vosk services.
- **7-Page Web Portal (`src/main/resources/static/`)**:
  1. `index.html` — Welcome & Granular Per-Modality Opt-In Consent (`FR-01`, `FR-02`)
  2. `companion.html` — AI Support Chatbot & Crisis Escalation (`FR-03`, `FR-08`)
  3. `voice.html` — Live Microphone Prosody & Vosk Speech-to-Text (`FR-04`, `FR-10`)
  4. `camera.html` — Live OpenCV Facial Expression Cues & Suggestion History (`FR-04`, `FR-10`)
  5. `fusion.html` — Confidence-Aware Late Fusion, Latency Metrics & Self-Report Verification (`FR-05`–`FR-07`)
  6. `trends.html` — Weekly Mood Tracking Chart & 4-4-4 Box Breathing Pacer
  7. `stress.html` — 4-Factor Stress Assessment, Personalized Study Planner, Verified Support Directory (`FR-12`) & Global Session Wipe (`FR-09`)

## Quick Start
```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass -Force
.\run-emotrix.ps1
```
Then open `http://localhost:8085/index.html` in your browser.
