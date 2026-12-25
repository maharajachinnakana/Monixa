# MONIXA — Offline / Online Hybrid (v0.1)

## User request (25 Dec 2026)
Offline internet illamaum work aaganum. Internet iruntha internet searches ellam panni Muse maari work aaganum.

## How it works in this build
- **Orchestrator** checks internet first on every question.
- **Offline (no internet):** OfflineBrain — time, date, battery, simple calculation, `remember ...`, recall facts, open Settings. No API key, no cloud. Voice via Android STT/TTS (offline preferred, not guaranteed).
- **Online (internet + Gemini key in Settings):** OnlineBrain calls Gemini 2.0 Flash-Lite free tier. No key = offline answer + a note to add the key.
- **Online fails:** automatically falls back to offline answer, and says so.
- Mode is shown on screen: "Offline mode" or "Online mode".

## What is NOT in v0.1 yet (honest)
- Full offline Whisper STT (sherpa-onnx) — later phase, model ~100-375 MB download on Wi-Fi.
- Web search (Tavily) — online brain answers from Gemini training + key; search grounding comes in MVP 2.
- Local LLM (Gemma/Qwen 1-4B) — later phase, F17 6GB = 1-1.7B, S20+ 8GB = 3-4B.
- Wake word "Monixa" always-on — later, openWakeWord, battery cost high.
- API key in Keystore — v0.1 uses SharedPreferences; Phase 6 moves it to EncryptedSharedPreferences / Keystore.

## Build
Push to GitHub -> GitHub Actions builds APK -> download from Actions -> install on F17 / S20+.
Workflow file `.github/workflows/android.yml` must be added via GitHub web (App API blocks workflow files with 403).
