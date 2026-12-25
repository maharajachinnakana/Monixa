# MONIXA — Research + Skill Peak (v0.2)

## User request (25 Dec 2026)
MONIXA should browse/search/research like a human, develop its skills, keep skills always at peak, so offline use stays useful.

## What was built
- `research/ResearchEngine.kt` — Tavily search (free 1,000/mo) -> fetch top pages -> Gemini summarise with source URLs -> answer with citations.
- `research/SkillUpdater.kt` — downloads skill-pack JSON (data only) when online on Wi-Fi, saves it on the phone, offline answers use it.
- `skills/skill-pack-v1.json` — first skill pack: Android, Kotlin, Robotics, Cybersecurity learning, Hardware.
- Daily refresh: WorkManager job in Phase 10. v0.2: refresh on app start when online.

## Honest limits
- Human browsing illa: no login, no CAPTCHA, no JS-heavy / paywalled pages, no private data.
- Model weights never auto-update on phone. New tech = new DATA (RAG + skill pack), not new brain.
- Skill pack is data/config only. Play forbids downloading executable code (dex/JAR/.so).
- Offline peak = last downloaded pack + saved facts. Internet illana, pudhu news varathu, aana saved knowledge peak-la irukkum.
- Ethical hacking: learning + own lab only. No scanner / brute-forcer / exploit in app.

## Flow
Online: question -> ResearchEngine search -> Gemini summary + sources -> save fact -> offline use
Offline: question -> OfflineBrain + saved skill pack + saved facts
Daily: online + Wi-Fi + charging -> SkillUpdater.refresh()
