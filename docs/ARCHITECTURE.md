# MONIXA — System Architecture v1.0
Date: 24 Dec 2026 | Owner: maharajachinnakana | Device: Samsung F17 5G (primary), Samsung S20+ (test) | Language: Kotlin, Native Android

## Honest answer first
MONIXA cannot be an exact copy of Muse, for free.
Muse = Meta's hosted large model + cloud browser + connectors + memory + background jobs running on Meta servers. That infrastructure is not open-source and not free to replicate.
What CAN be built for free / low cost: a real, useful, voice-first personal Android assistant that uses:
- Free Android speech (SpeechRecognizer + TextToSpeech)
- One free-tier cloud AI (Gemini Free / Groq Free) as the brain, switchable later to GPT / Claude (paid)
- Local Room memory, modular skills, and phone control via Intents / Accessibility (with permission)
- GitHub Actions (free) to build the APK — no PC needed

## A. Architecture (modules)
```
User (Voice / Text / Dashboard)
  -> UI Layer (Jetpack Compose, MVVM) : MainActivity, Dashboard, VoiceScreen, Settings
  -> Voice Engine : WakeWord (Phase 5, optional), STT, TTS, Language Router (ta/en/ml)
  -> Orchestrator : Intent Router -> Skill Router -> Model Router
  -> AI Brain : Provider interface (Gemini/GPT/Claude/Local) — NO API key in code
  -> Memory Engine : Room DB (encrypted), Preferences, Learning notes
  -> Skills Engine : Skill interface, registry, sandbox check, enable/disable
  -> Phone Control : IntentHelper, AccessibilityService (opt-in), NotificationListener (opt-in)
  -> Research Engine : Web search API / browser intent, source + date check
  -> Security : Android Keystore, EncryptedSharedPreferences, Biometric/PIN, Audit log
  -> Sync (Phase 18, optional) : Encrypted backup only, no public server
```
Component interaction: UI never calls a provider directly. UI -> ViewModel -> Orchestrator -> Skill/Provider -> Memory. Every sensitive action goes through a Confirmation step.

## B. Interaction diagram (text)
Voice input -> STT (ta/en/ml detect) -> Orchestrator (is it a command, question, skill, or business task?) -> Memory lookup (preferences, context) -> Model/Provider (or local rule for offline commands) -> Skill executes (if needed) -> Answer via TTS + minimal UI card -> Memory update (only user-approved facts).

## C. Tech stack + why
- Kotlin + Jetpack Compose + MVVM + Repository pattern: modern, Google-recommended, less boilerplate
- Room: offline, fast local memory
- DataStore / EncryptedSharedPreferences + Android Keystore: API keys never in APK/source
- Retrofit + OkHttp: provider APIs
- WorkManager: background jobs (review watch, reminders)
- Foreground Service: only for voice / wake-word, with notification (Android rule)
- Hilt (later, Phase 2+): dependency injection, keep Phase 1 manual to stay simple
- GitHub Actions: builds APK in cloud, free tier. This is the phone-only build path.
- Testing: JUnit + Compose UI test for each module before next phase

## D. Mobile-only development plan (no PC)
1. Phone: GitHub App / github.com in Chrome — create repo `monixa`, edit files
2. Phone: Code on the Go / AIDE for small Kotlin edits (optional, not for full Gradle build)
3. Do NOT try to compile a full Gradle project on F17 5G — RAM + storage + heat will fail / be very slow
4. Real build path: push code to GitHub -> GitHub Actions builds debug APK -> download APK from Actions -> install on S20+ to test
5. Muse (me) prepares files here; you push them from phone, or I push once GitHub App repo access is fixed

## E. Requirements
- F17 5G: Android 14+, 6GB+ RAM recommended for dev apps, 10GB free storage, stable Wi-Fi for Actions download
- S20+: test device, same Android version ideally
- Network: online for cloud AI; offline mode = local commands + cached memory only, no GPT/Claude/Gemini without internet
- Battery: voice foreground service drains battery; wake-word always-on is the biggest battery cost — keep it OFF by default in MVP

## F. Cost estimate (realistic)
- MVP (Phase 1-4): ₹0 — Android, Room, STT/TTS, GitHub Actions free tier, Gemini free tier
- Light daily use: ₹0–₹500/month — Gemini/Groq free tier usually enough
- Regular GPT/Claude use: ₹1,000–₹3,000/month depending on usage — pay-per-token, no fixed fee
- Optional: domain/hosting ₹0 for MVP (no server needed), Play Store ₹2,080 one-time only if you publish (not needed for personal use)
- No cost is promised for cloud AI without internet / without an API key.

## G. Security & privacy
- API keys in Keystore / EncryptedSharedPreferences only, never in Git, never in APK strings
- Memory encrypted at rest (SQLCipher option in Phase 8), user can delete all memory
- No silent recording, no silent storage of sensitive info, audit log for sensitive actions
- Accessibility / Notification access: opt-in, explain why, revocable
- Skills: no untrusted code execution without sandbox + approval; no bypass of banking apps
- Cybersecurity dept: learning + authorized testing of YOUR systems / in-scope bug bounty only

## H. Roadmap with dependencies
Phase 1 Foundation (now) -> 2 UI/Dashboard -> 3 Voice STT/TTS -> 4 Tamil/English/Malayalam -> 5 Wake-word (needs foreground service + Porcupine free tier or Android only) -> 6 Provider integration (needs API key, user adds it in app) -> 7 Orchestrator -> 8 Memory -> 9 Phone control -> 10 Skill engine -> 11-16 Departments (Cyber, Business, Dev, Design, Hardware, Robotics) -> 17 Offline AI (needs small local model, F17 limited) -> 18 Encrypted backup -> 19 Testing -> 20 APK release -> 21 Default assistant (Android limits, cannot fully replace Google Assistant) -> 22 OS integration (limited by Samsung/Android)

## I. Risks & Android limitations
- Wake-word "Monixa" always-on: Android kills background mic, battery drain, Samsung restrictions. MVP: tap-to-talk, not always-on.
- Default assistant: Android allows only one default, and system-level control is limited.
- No PC = no Android Studio emulator; test on real S20+ only.
- Local LLM on phone: 1-3B models slow, RAM heavy, not GPT-quality. Use cloud for smart answers.
- API keys, rate limits, provider price changes.
- GitHub App write access: currently blocked for creating repos / pushing (403). Must select repo in GitHub App installation first.

## J. MVP definition (what "done" means for v0.1)
- App opens, dashboard works
- Tap-to-talk: speak Tamil/English, get spoken answer
- One provider (Gemini free) wired, key entered in Settings, not in code
- Memory: remembers name, language, 3 preferences, can delete them
- 3 skills only: Time/Date, Escape Tourisms taxi quote helper, Web search summary
- No wake-word, no Accessibility, no offline LLM in MVP
- APK built by GitHub Actions, installed and tested on S20+

## Phase 1 — First practical task (do this now, in order)
1. Create repo on phone: github.com/new -> name `monixa`, Public, Add README -> Create
2. GitHub App: select `monixa` repo for Muse access (same page as EscapeTourisms fix)
3. Tell Muse "repo ready" — Muse pushes: README, ARCHITECTURE.md, .github/workflows/android.yml, settings.gradle, build.gradle, AndroidManifest, MainActivity.kt (skeleton only)
4. Check Actions tab: first build green? If red, send Muse the error screenshot
5. Download APK from Actions -> install on S20+ -> confirm app opens
6. Only then Phase 2 UI.

Progress checklist: [ ] Repo created [ ] Muse access selected [ ] Phase 1 files pushed [ ] Actions build green [ ] APK installs [ ] App opens
