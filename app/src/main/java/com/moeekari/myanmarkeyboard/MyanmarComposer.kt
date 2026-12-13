package com.moeekari.myanmarkeyboard

/**
 * Myanmar visual-order composing engine (pure Kotlin, no Android deps —
 * unit-testable standalone).
 *
 * မြန်မာစာ ရေးနည်းအတိုင်း ရိုက်လို့ရတယ်၊ သိမ်းတဲ့အခါ Unicode
 * logical order အမှန်နဲ့ စီပေးတယ်:
 *
 *   ေ + မ + ာ + င + ်           = မောင်  (မ ေ ာ င ်)
 *   ပ + ြ + င + ် + ေ + ပ + း   = ပြင်ပေး (ပ ြ င ် ပ ေ း)
 *   မ + ြ + တ + ်               = မြတ်  (မ ြ တ ်)
 *   အ + ံ + ု (+ း)             = အုံ (အုံး) (အ ု ံ း)
 *   ေ + က = ကေ ၊ ေ + က + ျ = ကျေ ၊ ေ + က + ြ + ာ = ကြော
 *   ေ + မ + ွ + ှ + း = မွှေး ၊ က + ေ = ကေ (consonant-first)
 *   က + ေ + လ + း = ကလေး (က လ ေ း) — visual order: the ေ
 *   belongs to လ, not to the bare က before it (see below).
 *
 * Syllable-aware rules (2026-12-12 second fix):
 *  - A consonant followed by asat (်) is the FINAL consonant of the
 *    current syllable (မော + င + ် = မောင်), never a new syllable
 *    onset — so the syllable is never committed/split early.
 *  - သဝေထိုး (ေ) typed after a syllable that ended with
 *    final+asat starts the NEXT syllable (ပြင် + ေ + ပ + း =
 *    ပြင်ပေး); it is not absorbed into the finished syllable.
 *  - Anusvara (ံ) typed before a vowel sign is stored after it
 *    (အ + ံ + ု = အုံ, stored အ ု ံ).
 *
 * Bare-onset rule (2026-12-13 fix — ကလေး): ေ typed after a bare
 * onset (consonant with no vowel yet, e.g. က + ေ) is ambiguous
 * until the next key. If the next key is a consonant ONSET, the ေ
 * belongs to that following consonant as a new syllable
 * (က + ေ + လ + း = ကလေး, အ + ေ + မ = အမေ) — visual writing
 * order wins. If the next key is a tone/vowel, or the segment
 * ends/flushes, the ေ stays with the previous onset
 * (က + ေ = ကေ, က + ေ + း = ကေး). A following consonant + ် is
 * a final consonant, not an onset, so က + ေ + င + ် = ကေင်
 * keeps the ေ on က. A syllable that already has ေ never gives
 * it up (ေ + မ + ေ + မ = မေမေ).
 *  - Stored order per syllable: onset (+ ္ + stacked, kinzi
 *    င + ် + ္ + ဂ) → medials (ျ ြ ွ ှ) → ေ → vowel signs
 *    (ိ ီ ု ူ ဲ ာ ါ) → ံ → final consonant + ် → tones (့ း).
 *
 * The whole composing segment (word) is re-parsed from the tapped
 * tokens on every key, so an intermediate state such as မောင
 * becomes မောင် as soon as ် arrives. Nothing is committed until
 * [flush] (space / punctuation / enter / emoji / language switch),
 * which avoids editors mangling a syllable that was committed in
 * pieces. [backspace] removes the last tapped unit.
 *
 * Resync (2026-12-12 fourth fix — တစ်လုံးဖျက်ပြီး ဆက်ရေးရင်
 * မှားကုန်တာ): tokens only exist while composing. Once flushed,
 * the old IME deleted a whole grapheme cluster and the next vowel
 * started a fresh segment, so e.g. editor မေင် + ာ became မေင်ာ
 * (wrong order). Now the IME checks [isInSync] against the real
 * editor text before the cursor and, when not composing,
 * [adoptTrailing] pulls the trailing Myanmar segment back into
 * the composer (only if re-rendering it is an exact identity, so
 * adoption can never corrupt text). Continuing to type then
 * reorders into that syllable: မေင် + ာ = မောင် again. Backspace
 * on committed text deletes ONE codepoint (တစ်လုံး), then adopts
 * what remains the same way.
 */
class MyanmarComposer {

    data class Result(val commit: String, val composing: String)

    /** Tapped tokens of the segment currently being composed. */
    private val tokens = mutableListOf<String>()

    val hasPending: Boolean get() = tokens.isNotEmpty()
    val composingText: String get() = render(tokens)

    fun reset() = tokens.clear()

    /** Finish composing; returns the correct Unicode text. */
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
        tokens.add(ch)
        return Result("", render(tokens))
    }

    /** Remove last typed unit. Null = nothing composing. */
    fun backspace(): Result? {
        if (tokens.isEmpty()) return null
        tokens.removeAt(tokens.lastIndex)
        return Result("", render(tokens))
    }

    /**
     * True if the editor text before the cursor still ends with our
     * composing text. False = cursor moved / app committed or edited
     * behind our back; caller must [reset] and resync from the editor
     * instead of trusting stale tokens.
     */
    fun isInSync(beforeCursor: String): Boolean =
        tokens.isEmpty() || beforeCursor.endsWith(composingText)

    /**
     * Load already-committed logical-order [text] as tokens.
     * Returns false (and changes nothing) unless re-rendering the
     * tokens reproduces [text] exactly — adoption is then guaranteed
     * not to alter the user's text, it only makes the segment
     * editable/reorderable again.
     */
    fun adopt(text: String): Boolean {
        if (text.isEmpty() || text.any { !isMyanmarSyllableChar(it) }) return false
        val loaded = text.map { it.toString() }
        if (render(loaded) == text) {
            tokens.clear(); tokens.addAll(loaded)
            return true
        }
        // Stored text is logical order, tapped tokens are visual
        // order, and the bare-onset rule reads them differently:
        // logical မေမေ (မ ေ မ ေ) re-parsed as taps would give
        // မမေေ. Retry with each ေ moved before its onset
        // (ေမ ေမ), which renders back to exactly မေမေ. Only used
        // when the as-is load is not an identity, so backspace
        // token semantics for ordinary words are unchanged, and
        // adoption still never alters the user's text.
        val visual = eBeforeOnset(loaded)
        if (render(visual) != text) return false
        tokens.clear(); tokens.addAll(visual)
        return true
    }

    /** Move each ေ before the onset (+ medials) it follows. */
    private fun eBeforeOnset(loaded: List<String>): List<String> {
        val out = mutableListOf<String>()
        for (tok in loaded) {
            if (tok[0] == E_VOWEL && out.isNotEmpty() &&
                (isConsonant(out.last()[0]) || out.last()[0] in MEDIALS)
            ) {
                var at = out.lastIndex
                while (at >= 0 && out[at][0] in MEDIALS) at--
                if (at >= 0 && isConsonant(out[at][0])) {
                    out.add(at, tok); continue
                }
            }
            out.add(tok)
        }
        return out
    }

    /**
     * Adopt the trailing Myanmar segment of [beforeCursor] (the word
     * right before the cursor). Returns the adopted text so the
     * caller can delete it from the editor and re-show it as
     * composing text, or null if there is nothing safe to adopt
     * (boundary char before cursor, or identity check failed).
     */
    fun adoptTrailing(beforeCursor: String): String? {
        val segment = trailingSegment(beforeCursor)
        if (segment.isEmpty()) return null
        return if (adopt(segment)) segment else null
    }

    // ---- syllable parsing --------------------------------------------

    private class Syllable {
        var onset: Char? = null
        val stacked = mutableListOf<Char>()   // after ္ (incl. kinzi ဂ)
        val medials = mutableListOf<Char>()
        var eVowel = false                    // ေ (typed before or after onset)
        val vowels = mutableListOf<Char>()
        var anusvara = false                  // ံ
        var finalConsonant: Char? = null      // e.g. င in မောင်
        var finalAsat = false                 // ်
        var kinziVirama = false               // င + ် + ္ + ဂ
        var viramaPending = false             // ္ typed, stacked not yet
        val tones = mutableListOf<Char>()     // ့ း
        val raw = mutableListOf<Char>()       // marks with no onset yet

        val closed: Boolean
            get() = finalAsat || tones.isNotEmpty()

        fun render(): String {
            val base = onset ?: return raw.joinToString("")
            val sb = StringBuilder()
            sb.append(base)
            if (kinziVirama) {
                // မင်္ဂ: မ + င + ် + ္ + ဂ — final+asat+virama+stacked
                // must stay in exactly this order.
                finalConsonant?.let { sb.append(it) }
                if (finalAsat) sb.append(ASAT)
                sb.append(VIRAMA)
                stacked.forEach { sb.append(it) }
                if (viramaPending && stacked.isEmpty()) { /* ္ already appended */ }
            } else {
                for (s in stacked) { sb.append(VIRAMA); sb.append(s) }
                if (viramaPending) sb.append(VIRAMA)
            }
            medials.sortedBy { MEDIALS.indexOf(it) }.forEach { sb.append(it) }
            if (eVowel) sb.append(E_VOWEL)
            vowels.sortedBy { vowelRank(it) }.forEach { sb.append(it) }
            if (anusvara) sb.append(ANUSVARA)
            if (!kinziVirama) {
                finalConsonant?.let { sb.append(it) }
                if (finalAsat) sb.append(ASAT)
            }
            tones.sortedBy { TONES.indexOf(it) }.forEach { sb.append(it) }
            return sb.toString()
        }
    }

    private fun render(toks: List<String>): String {
        if (toks.isEmpty()) return ""
        val syllables = mutableListOf(Syllable())
        fun cur() = syllables.last()
        fun newSyllable(): Syllable = Syllable().also { syllables.add(it) }

        for ((i, tok) in toks.withIndex()) {
            val c = tok[0]
            val next = toks.getOrNull(i + 1)?.get(0)
            val afterNext = toks.getOrNull(i + 2)?.get(0)
            when {
                c == E_VOWEL -> {
                    val s = cur()
                    when {
                        // ေ first: pending for the coming onset.
                        s.onset == null -> { s.eVowel = true; s.raw.add(c) }
                        // Bare onset + ေ + consonant onset: the ေ
                        // belongs to the FOLLOWING consonant
                        // (က+ေ+လ+း = ကလေး, အ+ေ+မ = အမေ), not to
                        // the bare syllable before it. Guards: a
                        // following consonant + ် is a final, not an
                        // onset (က+ေ+င+် = ကေင် keeps ေ on က), and
                        // a pending virama means the next consonant
                        // is stacked into this syllable (က+္+ေ+က =
                        // က္ကေ). Tone/vowel/end after ေ falls through
                        // to the assign-below case (ကေး, ကေ flush).
                        !s.eVowel && s.vowels.isEmpty() &&
                            s.finalConsonant == null && !s.closed &&
                            !s.viramaPending &&
                            next != null && isConsonant(next) &&
                            afterNext != ASAT ->
                            newSyllable().also { it.eVowel = true; it.raw.add(c) }
                        // Consonant-first က + ေ: belongs to this syllable
                        // only if it has no ေ/vowel/final/tone yet.
                        !s.eVowel && s.vowels.isEmpty() &&
                            s.finalConsonant == null && !s.closed -> s.eVowel = true
                        // ေ after a finished syllable (ပြင် + ေပ…,
                        // မေ + မေ…) starts the next syllable.
                        else -> newSyllable().also { it.eVowel = true; it.raw.add(c) }
                    }
                }
                isConsonant(c) -> {
                    val s = cur()
                    when {
                        s.viramaPending -> {
                            s.stacked.add(c); s.viramaPending = false
                        }
                        s.onset == null -> s.onset = c
                        // Consonant + ် = final consonant of THIS
                        // syllable: မော+င+်, ပ+ြ+င+်, မ+ြ+တ+်.
                        // (Also kinzi င+်+္+ဂ and bare က+က+် —
                        // codepoints are the same either way.)
                        next == ASAT && s.finalConsonant == null &&
                            !s.finalAsat && s.tones.isEmpty() ->
                            s.finalConsonant = c
                        else -> newSyllable().onset = c
                    }
                }
                c in MEDIALS -> {
                    val s = cur()
                    if (s.onset != null && s.closed) {
                        newSyllable().also { it.medials.add(c); it.raw.add(c) }
                    } else {
                        if (c !in s.medials) s.medials.add(c)
                        if (s.onset == null) s.raw.add(c)
                    }
                }
                c == VIRAMA -> {
                    val s = cur()
                    if (s.finalAsat) s.kinziVirama = true
                    s.viramaPending = true
                    if (s.onset == null) s.raw.add(c)
                }
                c == ASAT -> {
                    val s = cur()
                    // Final consonant already collected, or asat on
                    // the onset itself (က်). Either way this syllable.
                    s.finalAsat = true
                    if (s.onset == null) s.raw.add(c)
                }
                c == ANUSVARA -> {
                    val s = cur()
                    s.anusvara = true
                    if (s.onset == null) s.raw.add(c)
                }
                c in VOWEL_SIGNS -> {
                    val s = cur()
                    if (c !in s.vowels) s.vowels.add(c)
                    if (s.onset == null) s.raw.add(c)
                }
                c in TONES -> {
                    val s = cur()
                    if (c !in s.tones) s.tones.add(c)
                    if (s.onset == null) s.raw.add(c)
                }
                else -> cur().raw.add(c)
            }
        }
        return syllables.joinToString("") { it.render() }
    }

    companion object {
        const val E_VOWEL = 'ေ'      // U+1031 သဝေထိုး
        const val ASAT = '်'         // U+103A
        const val VIRAMA = '္'       // U+1039
        const val ANUSVARA = 'ံ'     // U+1036
        val MEDIALS = listOf('ျ', 'ြ', 'ွ', 'ှ')          // U+103B..103E
        val VOWEL_SIGNS = listOf('ာ', 'ါ', 'ိ', 'ီ', 'ု', 'ူ', 'ဲ')
        val TONES = listOf('့', 'း')                        // U+1037, U+1038

        fun vowelRank(c: Char): Int = when (c) {
            'ိ', 'ီ' -> 0
            'ု', 'ူ' -> 1
            'ဲ' -> 2
            'ာ', 'ါ' -> 3
            else -> 4
        }

        /** က..အ, independent vowels ဣ..ဪ, ဿ. */
        fun isConsonant(c: Char): Boolean =
            c in 'က'..'အ' || c in 'ဣ'..'ဪ' || c == 'ဿ'

        fun isMyanmarSyllableChar(c: Char): Boolean =
            isConsonant(c) || c == E_VOWEL || c in MEDIALS ||
                c in VOWEL_SIGNS || c in TONES ||
                c == ASAT || c == VIRAMA || c == ANUSVARA

        /** Max chars pulled back into composing on resync. */
        const val MAX_ADOPT = 32

        /**
         * Trailing run of Myanmar syllable chars in [text] (stops at
         * space / ၊ / ။ / digit / Latin / emoji), capped at
         * [MAX_ADOPT]. Empty when the cursor is at a boundary, so a
         * fresh word never swallows the previous one across a space.
         */
        fun trailingSegment(text: String): String {
            var start = text.length
            while (start > 0 && text.length - start < MAX_ADOPT &&
                isMyanmarSyllableChar(text[start - 1])
            ) start--
            // Truncated mid-segment: only adopt from a consonant
            // onset, never from a mark whose base stayed in the editor.
            if (start > 0 && isMyanmarSyllableChar(text[start - 1]) &&
                start < text.length && !isConsonant(text[start])
            ) return ""
            return text.substring(start)
        }

        /**
         * UTF-16 length of ONE codepoint at the end of [before] —
         * backspace deletes တစ်လုံး (one letter), not a whole
         * syllable cluster; a surrogate pair (emoji) counts as one.
         */
        fun deleteOneCodepointLength(before: String): Int {
            if (before.isEmpty()) return 0
            val last = before[before.lastIndex]
            return if (last.isLowSurrogate() && before.length >= 2 &&
                before[before.lastIndex - 1].isHighSurrogate()
            ) 2 else 1
        }
    }
}
