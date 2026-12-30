package com.monixa.app.voice

/**
 * Converts common Tanglish words to Tamil script before speaking, so the
 * Tamil TTS voice pronounces them correctly instead of reading Latin letters
 * as English. Display text stays Tanglish; only the spoken text changes.
 */
object TanglishToTamil {
    private val words = mapOf(
        "naan" to "நான்", "neenga" to "நீங்க", "unga" to "உங்க", "ungalukku" to "உங்களுக்கு",
        "sollunga" to "சொல்லுங்க", "kekkuren" to "கேக்குறேன்", "irukku" to "இருக்கு",
        "illa" to "இல்ல", "aachu" to "ஆச்சு", "aagum" to "ஆகும்", "pannunga" to "பண்ணுங்க",
        "panniten" to "பண்ணிட்டேன்", "mudiyum" to "முடியும்", "mudiyala" to "முடியல",
        "enna" to "என்ன", "eppadi" to "எப்படி", "ippo" to "இப்போ", "apparam" to "அப்புறம்",
        "intha" to "இந்த", "antha" to "அந்த", "konjam" to "கொஞ்சம்", "romba" to "ரொம்ப",
        "nalla" to "நல்ல", "seri" to "சரி", "ok" to "ஓகே", "time" to "டைம்",
        "screen" to "ஸ்கிரீன்", "click" to "கிளிக்", "scroll" to "ஸ்க்ரோல்",
        "keela" to "கீழ", "mela" to "மேல", "back" to "பேக்", "home" to "ஹோம்",
        "permission" to "பர்மிஷன்", "online" to "ஆன்லைன்", "offline" to "ஆஃப்லைன்",
        "key" to "கீ", "save" to "சேவ்", "monixa" to "மோனிக்ஸா", "vanakkam" to "வணக்கம்",
        "kelunga" to "கேளுங்க", "paarunga" to "பாருங்க", "theriyala" to "தெரியல",
        "venum" to "வேணும்", "vendaam" to "வேண்டாம்", "poga" to "போக", "ponen" to "போனேன்",
        "vandhuchu" to "வந்துச்சு", "ketta" to "கேட்டா", "sonna" to "சொன்னா"
    )

    fun convert(text: String): String {
        var out = text
        for ((tanglish, tamil) in words) {
            out = out.replace(Regex("(?i)\\b$tanglish\\b"), tamil)
        }
        return out
    }
}
