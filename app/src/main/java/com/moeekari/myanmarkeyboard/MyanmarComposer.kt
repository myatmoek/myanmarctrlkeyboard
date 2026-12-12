package com.moeekari.myanmarkeyboard

/**
 * Myanmar visual-order composing engine (pure Kotlin, no Android deps —
 * unit-testable standalone).
 *
 * မြန်မာစာ ရေးနည်းအတိုင်း သဝေထိုး (ေ U+1031) ကို ဗျည်းရှေ့က
 * အရင်ရိုက်လို့ရတယ်။ ဥပမာ ေ + က = ကေ ၊ ေ + က + ျ = ကျေ ၊
 * ေ + က + ြ + ာ = ကြော ၊ ေ + မ + ွ + ှ + း = မွှေး ။
 * သိမ်းတဲ့အခါ Unicode logical order အမှန်နဲ့ သိမ်းပေးတယ်:
 *   ဗျည်း (+ ္ + ဆင့်ဗျည်း) + ဗျည်းတွဲ (ျ ြ ွ ှ) + ေ
 *   + သရ (ိ ီ ု ူ ဲ ာ ါ) + အသတ်/ကင်းစီး + အသံ (ံ ့ း)
 *
 * Consonant-first (Unicode order) typing also still works: က + ေ = ကေ.
 *
 * Usage: feed one tapped character at a time to [input]; apply the
 * returned [Result]: commit [Result.commit] (if any), then show
 * [Result.composing] via setComposingText. Call [flush] on
 * space/punctuation/enter/emoji/language-switch and finish composing.
 * [backspace] removes the last typed unit of the current syllable and
 * returns null when there is nothing composing (caller then deletes
 * committed text).
 */
class MyanmarComposer {

    data class Result(val commit: String, val composing: String)

    /** Tapped tokens of the syllable currently being composed. */
    private val tokens = mutableListOf<String>()

    val hasPending: Boolean get() = tokens.isNotEmpty()
    val composingText: String get() = render(tokens)

    fun reset() = tokens.clear()

    /** Finish the current syllable; returns its correct Unicode text. */
    fun flush(): String {
        val text = render(tokens)
        tokens.clear()
        return text
    }

    fun input(ch: String): Result {
        if (ch.length != 1 || !isMyanmarSyllableChar(ch[0])) {
            // Boundary (space, punctuation, digit, emoji, Latin…):
            // caller commits flush() first, then the boundary char.
            return Result(flush(), "")
        }
        val c = ch[0]
        if (isConsonant(c) && startsNewSyllable()) {
            val done = flush()
            tokens.add(ch)
            return Result(done, render(tokens))
        }
        if (c == E_VOWEL && hasE() && hasBase()) {
            // Second ေ after a finished e-syllable starts a new syllable.
            val done = flush()
            tokens.add(ch)
            return Result(done, render(tokens))
        }
        tokens.add(ch)
        return Result("", render(tokens))
    }

    /** Remove last typed unit. Null = nothing composing. */
    fun backspace(): Result? {
        if (tokens.isEmpty()) return null
        tokens.removeAt(tokens.lastIndex)
        return Result("", render(tokens))
    }

    // ---- syllable state derived from tokens ---------------------------

    private fun hasBase() = tokens.any { isConsonant(it[0]) }
    private fun hasE() = tokens.any { it[0] == E_VOWEL }

    /**
     * A new consonant starts a new syllable unless we are waiting for a
     * stacked consonant after ္ (virama), or no consonant yet
     * (pending ေ / medials typed first).
     */
    private fun startsNewSyllable(): Boolean {
        if (!hasBase()) return false
        return tokens.lastOrNull()?.get(0) != VIRAMA
    }

    private fun render(toks: List<String>): String {
        if (toks.isEmpty()) return ""
        var base: Char? = null
        val stacked = mutableListOf<Char>()
        val medials = mutableListOf<Char>()
        var eVowel = false
        val vowels = mutableListOf<Char>()
        var anusvara = false          // ံ
        var kinziAsat = false         // ် before ္ + stacked (ကင်းစီး)
        var finalAsat = false         // ် at syllable end
        var viramaPending = false
        val tones = mutableListOf<Char>()   // ့ း
        val others = mutableListOf<Char>()

        for (tok in toks) {
            val c = tok[0]
            when {
                isConsonant(c) -> when {
                    base == null -> base = c
                    viramaPending -> { stacked.add(c); viramaPending = false }
                    else -> others.add(c) // should not happen (new syllable)
                }
                c == E_VOWEL -> eVowel = true
                c in MEDIALS -> if (c !in medials) medials.add(c)
                c == VIRAMA -> {
                    // င + ် + ္ + ဂ : asat typed before virama is kinzi.
                    if (finalAsat) { kinziAsat = true; finalAsat = false }
                    viramaPending = true
                }
                c == ASAT -> finalAsat = true
                c == ANUSVARA -> anusvara = true
                c in TONES -> if (c !in tones) tones.add(c)
                c in VOWEL_SIGNS -> if (c !in vowels) vowels.add(c)
                else -> others.add(c)
            }
        }

        if (base == null) {
            // Only pending marks typed so far (e.g. ေ first): show as typed.
            return toks.joinToString("")
        }
        val sb = StringBuilder()
        sb.append(base)
        if (kinziAsat) sb.append(ASAT)
        for (s in stacked) { sb.append(VIRAMA); sb.append(s) }
        if (viramaPending) sb.append(VIRAMA)
        medials.sortedBy { MEDIALS.indexOf(it) }.forEach { sb.append(it) }
        if (eVowel) sb.append(E_VOWEL)
        vowels.sortedBy { vowelRank(it) }.forEach { sb.append(it) }
        if (anusvara) sb.append(ANUSVARA)
        if (finalAsat) sb.append(ASAT)
        tones.sortedBy { TONES.indexOf(it) }.forEach { sb.append(it) }
        others.forEach { sb.append(it) }
        return sb.toString()
    }

    private fun vowelRank(c: Char): Int = when (c) {
        'ိ', 'ီ' -> 0
        'ု', 'ူ' -> 1
        'ဲ' -> 2
        'ာ', 'ါ' -> 3
        else -> 4
    }

    companion object {
        const val E_VOWEL = 'ေ'      // U+1031 သဝေထိုး
        const val ASAT = '်'         // U+103A
        const val VIRAMA = '္'       // U+1039
        const val ANUSVARA = 'ံ'     // U+1036
        val MEDIALS = listOf('ျ', 'ြ', 'ွ', 'ှ')          // U+103B..103E
        val VOWEL_SIGNS = listOf('ာ', 'ါ', 'ိ', 'ီ', 'ု', 'ူ', 'ဲ')
        val TONES = listOf('့', 'း')                        // U+1037, U+1038

        /** က..အ, independent vowels ဣ..ဪ, ဿ. */
        fun isConsonant(c: Char): Boolean =
            c in 'က'..'အ' || c in 'ဣ'..'ဪ' || c == 'ဿ'

        fun isMyanmarSyllableChar(c: Char): Boolean =
            isConsonant(c) || c == E_VOWEL || c in MEDIALS ||
                c in VOWEL_SIGNS || c in TONES ||
                c == ASAT || c == VIRAMA || c == ANUSVARA
    }
}
