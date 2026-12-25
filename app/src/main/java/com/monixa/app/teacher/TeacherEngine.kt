package com.monixa.app.teacher

import android.content.Context

/**
 * Teacher skill — MONIXA as a teacher that knows the skill packs.
 * Honest limit: no teacher knows literally everything.
 * Offline: lessons from the saved teacher pack + skill packs (v1/v2).
 * Online: Gemini + ResearchEngine can explain a NEW topic, then that lesson is saved
 * for offline reuse. That is how "knows everything" grows — one saved lesson at a time.
 * Style: simple Tamil/English mix, step-by-step, one example, one practice task, one quiz question.
 * Levels: beginner / intermediate / advanced. Default beginner.
 */
class TeacherEngine(private val context: Context) {
    private val progress = LearningProgress(context)

    private val offlineLessons = mapOf(
        "kotlin" to "Kotlin — Beginner\n1. Kotlin is the language for Android apps.\n2. Variable: val name = \"Monixa\" (change panna mudiyathu), var age = 25 (change pannalam).\n3. Function: fun greet() { println(\"Vanakkam\") }\n4. Null safety: String? means null irukkalam.\nExample: fun add(a: Int, b: Int) = a + b\nPractice: oru function ezhuthunga, 2 numbers-a add pannunga.\nQuiz: val vs var difference enna?",
        "android" to "Android — Beginner\n1. Activity = one screen. MainActivity is the first screen.\n2. Compose UI: Text, Button, Column, Row.\n3. Permission: mic, notification, alarm — user allow pannanum.\n4. APK: app build panni phone-la install pannurathu.\nPractice: Text(\"Vanakkam\")-a oru app-la kaattunga.\nQuiz: Activity enna?",
        "pcb" to "PCB repair chip level — Beginner\n1. First visual check: burnt part, loose solder, bulging capacitor irukka?\n2. Multimeter: continuity, voltage check pannunga. Power off-la continuity, power on-la voltage.\n3. ESD protection: static-a avoid pannunga.\n4. Soldering: correct temperature, clean tip, short time.\nSafety: mains power work qualified person mattum. Shorted board-a power on pannatheenga.\nPractice: oru old board-la capacitor-a identify pannunga.\nQuiz: Bulging capacitor enna problem kaattum?",
        "etios" to "Toyota Etios GD 2012 — Car\n1. Diesel 1.4L D-4D, 5-speed manual.\n2. Service: engine oil + filter 10,000 km / 12 months, air filter, coolant, brake fluid check.\n3. Symptom first: sound, smoke, vibration, warning light — note pannunga.\n4. Safety work brakes, airbag, fuel — qualified mechanic mattum.\nPractice: oil level, coolant level, tyre pressure check pannunga.\nQuiz: Engine oil eppo maathanum?",
        "seo" to "SEO — Beginner\n1. SEO = Google-la top-la varurathu.\n2. Technical: site speed, mobile friendly, title, H1.\n3. On-page: keyword, clear heading, price, contact button.\n4. Local SEO: Google Business Profile, reviews, address, phone correct-a irukkanum.\n5. Off-page: good links, social, reviews.\nPractice: oru page-ku title + H1 ezhuthunga.\nQuiz: Local SEO-la mukkiyam enna?",
        "hacking" to "Ethical hacking learning — Beginner\n1. Learning only, own system or written permission system mattum.\n2. Basics: Linux, networking, how web works, OWASP Top 10.\n3. Bug bounty: public program-la, scope-la mattum test pannunga, report ezhuthunga.\n4. Never: scanning, brute-force, exploit — app-la illa, real life-layum permission illama seiya koodathu. India IT Act 43/66.\nPractice: OWASP Top 10 list-a padikkalam.\nQuiz: Permission illama test panna enna aagum?",
        "robotics" to "Robotics — Beginner\n1. Brain: Arduino / ESP32. Sensor: input. Motor: output.\n2. Phone sends command via Bluetooth/Wi-Fi, board acts.\n3. Steps: circuit, code, upload, test small, then big.\n4. Firmware flashing normally PC venum.\nPractice: LED on/off pannunga ESP32-la.\nQuiz: Sensor enna seiyum?",
        "programming" to "Programming — Beginner\n1. Computer-ku step-by-step instruction kodukkurathu thaan programming.\n2. Start: variable, if/else, loop, function.\n3. Language: Kotlin for Android, Python for learning, JavaScript for web.\n4. Practice thaan mukkiyam — daily small code ezhuthunga.\nPractice: 1 to 10 print pannunga loop-la.\nQuiz: Loop enna seiyum?"
    )

    fun offlineLesson(topic: String): String {
        val key = offlineLessons.keys.firstOrNull { topic.lowercase().contains(it) }
            ?: return "Offline-la '$topic' pathi lesson innum save aagala. Online iruntha research panni explain pannuven, apparam athu offline-la save aagum. Skill pack update pannunga."
        val lesson = offlineLessons[key]
            ?: return "Offline-la '$topic' pathi lesson innum save aagala."
        progress.markLearned(key)
        return lesson + "\n\n[Offline lesson — saved pack-la irunthu. Online iruntha pudhu topic-a research panni save pannuven.]"
    }

    fun onlinePrompt(topic: String, level: String): String {
        return "Teach '$topic' to a beginner Android developer in simple Tamil + English mix. Level: $level. Format: 1) Simple definition 2) Step-by-step 3) One small example 4) Common mistakes 5) One practice task 6) One quiz question. Keep it short, practical, no hacking tools, no illegal steps."
    }

    fun quiz(topic: String): String {
        progress.markLearned(topic)
        return "Quiz — $topic\nQ1: Ithoda basic definition enna? (voice-la answer sollunga, naan check pannuven — online iruntha Gemini check pannum)\nQ2: Oru example sollunga.\nQ3: Common mistake onnu sollunga.\nProgress: ${progress.summary()}"
    }
}
