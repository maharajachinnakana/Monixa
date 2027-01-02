package com.monixa.app.voice

/**
 * Splits a sentence into Tamil parts and English parts so each part is read by the
 * right voice. Tamil-script text goes to the Tamil voice; plain English (Latin)
 * words go to the Indian-English voice.
 */
object LangSplit {
    data class Seg(val text: String, val lang: String) // lang = "ta" or "en"

    private fun isIndic(c: Char): Boolean = c in '\u0B80'..'\u0BFF' || c in '\u0D00'..'\u0D7F'

    fun split(text: String): List<Seg> {
        val out = mutableListOf<Seg>()
        val cur = StringBuilder()
        var curLang: String? = null
        // Tokens are whitespace separated; punctuation and digits stay with the token.
        for (token in text.split(Regex("(?<=\\s)|(?=\\s)"))) {
            if (token.isBlank()) { cur.append(token); continue }
            val lang = when {
                token.any { isIndic(it) } -> "ta"
                token.any { it.isLetter() } -> "en"
                else -> curLang ?: "en"
            }
            if (curLang != null && lang != curLang && cur.isNotBlank()) {
                out.add(Seg(cur.toString().trim(), curLang))
                cur.setLength(0)
            }
            curLang = lang
            cur.append(token)
        }
        if (cur.isNotBlank()) out.add(Seg(cur.toString().trim(), curLang ?: "en"))
        return out.filter { it.text.isNotBlank() && it.text.any { c -> c.isLetterOrDigit() } }
    }
}
