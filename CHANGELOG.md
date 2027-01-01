# Changelog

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
