# MONIXA — Multi-provider fallback (v0.7)

## Order (best for this user, free, no card)
1. Gemini (primary) — Google AI Studio free key, Flash-Lite 500/day.
2. OpenRouter :free (backup 1) — openrouter.ai free key, Gemma 4 31B :free, 50/day, 20/min.
3. Groq (backup 2) — console.groq.com free key, gpt-oss-20b, 100/day, 10/min.
4. Offline brain — no internet, no key needed.

## How it works
Orchestrator tries each in order. If one returns ONLINE_FAILED / ONLINE_KEY_MISSING, it tries the next. If all fail, offline answer + note.
Mode label shows which brain answered: online-gemini / online-openrouter / online-groq / offline.

## Keys
All keys are user-entered in Settings, never hardcoded, never in git.
- Gemini: aistudio.google.com/app/apikey
- OpenRouter: openrouter.ai/settings/keys
- Groq: console.groq.com/keys

## Limits (checked 25 Dec 2026, change often)
- Gemini, OpenRouter, Groq free lists rotate. If a model disappears, change the MODEL string in the brain file.
- No free Claude model exists on OpenRouter. Claude is paid.
- Hugging Face hosted inference free credits ended 16 Nov 2026 — not used.
- OmniRoute needs a PC/server running Node.js — not used on the phone.
