# MONIXA — How AI Works, and How To Make It (Almost) Free
Separate project. No Escape Tourisms data, repo, or branding mixed in.

## 1. AI eppadi work aaguthu? Simple-a
1. Voice -> Text (STT): nee pesuratha text-a maathuthu. Android SpeechRecognizer / Whisper.
2. Brain (LLM): antha text-a purinjikittu, next word-a predict panni answer ezhuthuthu. Training = internet books/code la irunthu kathukitta pattern. Inference = nee kekkum pothu answer generate pannurathu.
3. Tools / Skills: brain mattum illa — calculator, search, calendar, app open maari velai skill code pannuthu.
4. Memory: un preferences, past context-a Room DB la save pannuthu.
5. Text -> Voice (TTS): answer-a voice-a maathuthu. Android TTS / Piper.
6. Wake word: "Monixa" nu ketta thaan mic on aagurathu — ithu thani chinna model.

Muse-um ithu thaan, aana Meta-oda periya server-la, periya model-la, neraya tools-oda run aaguthu. Atha copy panna model weights-um server-um vendum — athu public illa.

## 2. Free-nu yaaru pay pannuva?
Free-nu onnum illa — yaaravadhu compute-ku pay pannanum.
- Cloud AI: company server-la run aaguthu, avanga pay pannuvanga, nee token-ku pay pannuva, illa free tier-la avanga marketing-ku kudupanga (limit-oda).
- Local AI: un phone-la run aaguthu, nee battery / storage / slow speed-la pay pannuva, cash illa.
- Free tier = trial maari: daily limit, slow, smart model illa.

## 3. MONIXA Free Empire Stack
- STT: Android SpeechRecognizer — free
- TTS: Android TTS / Piper — free
- Brain free: Gemini Free Tier, Groq Free (Llama), Hugging Face Inference free
- Wake word: openWakeWord — free, open-source
- Local small brain: Gemma 2B / Qwen 2.5 1.5B — free download, phone-la slow, simple tasks mattum
- Memory: Room — free
- Build: GitHub Actions — free tier
- Code/repo: GitHub public — free

## 4. Pay eppo varum?
- Smart brain venum, neraya use panna: GPT / Claude / Gemini Pro — token-ku kasu. Example: 1,000 normal chat ~ ₹10-50, heavy use monthly ₹1,000-3,000.
- 24/7 server, sync, backup venum: hosting kasu.
- Play Store publish venum: ₹2,080 one-time (personal use-ku theva illa).

## 5. Empire plan — thaniya katturathu
Layer 1: MONIXA Core (voice + brain switch + memory) — thani repo `monixa`
Layer 2: Skills (oru skill = oru folder, on/off pannalam)
Layer 3: Departments (Dev, Cyber, Design, Hardware, Robotics, Business — apparam thaniya add)
Layer 4: Un data (encrypted, un phone-la mattum, nee delete panna mudiyum)
Escape Tourisms ithula illa. Apparam nee sonna, athu Layer 2-la oru thani skill-a mattum varum.

## 6. Realistic promise
v0.1 free: pesi kekka mudiyum, bathil kedaikkum, nyabagam vechukkum.
v1.0: wake word, skills, offline basic commands.
Muse maari full-a aaga: time + paid brain + neraya skills venum. Athu oru journey, oru naal-la illa.
