# MONIXA — Control, Screen Help, Car, Self-Update (v0.3)

## User request (25 Dec 2026)
MONIXA must be a full personal AI on the phone, see the screen while the user works, answer doubts on call, know programming / hardware / PCB chip-level / car mechanic A-Z (user car: Toyota Etios GD 2012), ethical hacking / bug bounty, robotics, website / SEO / digital marketing, act like a knowledgeable friend, give suggestions, talk only when allowed, have an easy OFF button, and be able to research and prepare its own update — only with permission.

## Control — user is boss
- Modes: OFF / SILENT / SOUND. Default SILENT.
- OFF = kill switch on dashboard. Stops voice, proactive talk, screen help.
- SILENT = works only when called. No auto-talk.
- SOUND = may speak + one proactive suggestion at a time, text first.
- MONIXA never changes its own mode.

## Screen help — honest limits
- Accessibility Service, opt-in only, enable in Android Settings > Accessibility > Monixa.
- Reads current app + visible text, not passwords, not banking fields, no background reading, no silent clicks, no CAPTCHA bypass.
- If off, screen context is cleared. Play may reject general-purpose accessibility use — this is disclosed in the service description.
- Live screen video / MediaProjection is NOT in v0.3 — that needs a new consent prompt every time.

## Car — Etios GD 2012
- Skill pack v2 has Etios GD diesel general service knowledge. Always check manual + qualified mechanic for brakes, airbags, fuel, safety work.
- MONIXA can explain symptoms, service steps, what to check, what not to do. It cannot physically repair the car.

## Self-update
- Skill packs (data) can update in background.
- App code CANNOT self-install. Check GitHub releases -> show what is new -> ask permission -> user taps Install -> Android install screen -> user confirms.
- No silent code download.

## Skills in pack v2
Programming, PCB/chip, Car A-Z + Etios GD 2012, SEO all types, Digital marketing, Ethical hacking / bug bounty learning, Robotics, Android/Kotlin, Hardware.
