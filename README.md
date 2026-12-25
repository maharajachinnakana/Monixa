# MONIXA — Personal AI Assistant (Android, Kotlin)

Voice-first, modular, personal AI for Android. Built phone-only, no PC.
Brain is switchable: Gemini (free tier, MVP) -> GPT / Claude (paid, later) -> local (limited).

**MVP v0.1:** Dashboard + tap-to-talk (Tamil/English) + 1 cloud provider + Room memory + 3 skills.
**Not in MVP:** always-on wake-word, offline LLM, default-assistant replacement.

See `docs/ARCHITECTURE.md` for full architecture, cost, risks, and roadmap.

## Build (phone-only)
Push to GitHub -> GitHub Actions builds APK -> download from Actions -> install on test phone.
No Android Studio on phone needed.

## Security
Never commit API keys. Enter them in app Settings (Keystore). 
