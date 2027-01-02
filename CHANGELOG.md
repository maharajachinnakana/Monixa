# Changelog

## 1.5.0
- Voice: two voices (Tamil for Tamil text, Indian English for English) so English no longer sounds like Tamil reading; `LangSplit` chains them. Listening resumes when speech really ends.
- Slang: pronunciation map, speech-recognition fixes, your own slang meanings, optional "learn my slang" (word counts only, you approve each word, clear any time). Voice commands: `say X as Y`, `when i say X i mean Y`, `slang X means Y`, `my slang`.
- Offline skills: knowledge packs stored on the phone (`packs/*.json`, copied into the APK). Python OOP (16 lessons, every code sample executed), Toyota Etios GD (17 lessons, numbers only from Toyota Bharat spec + 1ND-TV reference, others say "check manual"). Commands: `teach me python`, `next`, `repeat`, `quiz me`, `lessons`, `my progress`.
- English speaking practice: 6 offline scenarios + 19 mistake rules, hands-free loop; online free conversation with the cloud brain. `english practice`, `stop practice`.
- Pack updates: `update skills` or Settings, once a day on Wi-Fi; sha256 + validation + atomic replace.
- Not yet verified on a device: build status comes from GitHub Actions.


## 1.4.0
UI
- New glass-minimal home screen (bars animation, input pill, answer card). Old menu card removed.
- App icon and menu button use the MONIXA logo (traced from the brand artwork, sky-to-violet colours).
- Voice animation is the MONIXA bar artwork (dot, bar, M, bar, dot) with exact shapes; each piece moves with state (idle / listening / thinking / speaking).
- Tap the logo (top left) to open the menu: mode, voice language, permissions, keys, memory.
- Voice language selector: English / Tamil / Malayalam (also used by "Hey Monixa").

Fixes
- Notification permission is now requested (reminders and the listening notification were hidden on Android 13+).
- Online teacher/research no longer returns or saves "ONLINE_KEY_MISSING" / "ONLINE_FAILED" text as a fact.
- Reminders, time, date, battery, remember now work while online too (before, online mode sent everything to Gemini).
- Research only runs when the question says search / research / latest / news (saves Tavily credits).
- "hi", "time" etc. now match whole words only ("this", "sometimes" no longer trigger greetings or the clock).
- Overlay hide timer now really cancels.
- OFF mode now stops the background service and listening at once.
- Mic permission missing no longer crashes the Hey Monixa service on Android 14.

Security
- API keys encrypted with Android Keystore (AES-256-GCM); old plain keys are migrated automatically.
- Gemini key sent in a header, not in the URL.
- allowBackup=false, cleartext traffic off, unused REQUEST_INSTALL_PACKAGES removed.
- No silent memory writes; user approves each saved lesson/research; facts can be deleted one by one.
- Banking/payment/password apps blocked for screen read and phone control.
- Confirmation ("yes") before clicking sensitive buttons.
- Duplicate app/debug.keystore removed (build uses debug.keystore.b64).

Build
- GitHub Actions pins Gradle 8.9.
