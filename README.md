# MONIXA — Personal AI Assistant (Android, Kotlin)

Voice-first, modular, personal AI for Android. Built phone-only, no PC.
Brain is switchable: Gemini (free tier) -> OpenRouter (free) -> Groq (free) -> local rules. GPT / Claude can be added later.

## What works (v1.4.0)
- Glass-style home: MONIXA bar animation + one input pill. Tap the logo (top left) for the menu.
- Tap-to-talk in English / Tamil / Malayalam (phone's Google speech recognizer).
- "Hey Monixa" background listening (foreground service, uses battery).
- Local commands online or offline: time, date, battery, reminders, remember, calculator, teacher lessons.
- Screen read + phone control through Accessibility (each its own switch, both OFF by default).
- Web research with sources (Tavily key) and teacher lessons from the cloud brain.

## Safety rules built in
- API keys are encrypted with the Android Keystore. Never commit keys.
- Nothing is saved to memory unless you say "remember ..." or tap "Save to memory".
- Banking, payment, password and authenticator apps are never read or clicked.
- Sensitive buttons (pay, send, delete, confirm...) need a spoken "yes" first.
- OFF mode stops listening, speaking and the background service immediately.
- App backup is disabled so keys do not leave the phone in backups.

## Build (phone-only)
Push to GitHub -> GitHub Actions builds the APK -> download from the Actions tab -> install on the test phone.

See `docs/ARCHITECTURE.md` for the long-term plan and `CHANGELOG.md` for what changed.

## Skill packs (offline teaching)
Teaching content lives in `packs/*.json` (data only). Regenerate with `python3 tools/content_python.py`, `content_etios.py`, `content_coach.py`, then `python3 tools/make_index.py`. Push to `main` and phones fetch updates via `update skills`.
