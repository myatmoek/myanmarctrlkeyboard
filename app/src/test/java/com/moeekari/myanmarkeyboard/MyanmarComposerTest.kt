package com.moeekari.myanmarkeyboard
fun typeAll(vararg chars: String): String {
    val c = MyanmarComposer(); val out = StringBuilder()
    for (ch in chars) { val r = c.input(ch); out.append(r.commit) }
    out.append(c.flush()); return out.toString()
}
var passCount = 0
fun check(name: String, got: String, want: String) {
    val ok = got == want
    if (ok) passCount++
    println((if (ok) "PASS" else "FAIL") + " $name: got=$got want=$want codepoints=" + got.map { "U+%04X".format(it.code) })
    if (!ok) kotlin.system.exitProcess(1)
}
fun checkCodepoints(name: String, got: String, want: List<Int>) {
    val cps = got.map { it.code }
    val ok = cps == want
    if (ok) passCount++
    println((if (ok) "PASS" else "FAIL") + " $name: got=$got codepoints=" +
        cps.map { "U+%04X".format(it) } + " want=" + want.map { "U+%04X".format(it) })
    if (!ok) kotlin.system.exitProcess(1)
}
fun main() {
    // ---- previous cases (must keep passing) ----
    check("e-first", typeAll("ေ","က"), "ကေ")
    check("e-medial-ya", typeAll("ေ","က","ျ"), "ကျေ")
    check("e-ra-aa", typeAll("ေ","က","ြ","ာ"), "ကြော")
    check("mhwe", typeAll("ေ","မ","ွ","ှ","း"), "မွှေး")
    check("thaw-kya", typeAll("ေ","သ","ာ","က","ြ","ာ"), "သောကြာ")
    check("may-may", typeAll("ေ","မ","ေ","မ"), "မေမေ")
    check("consonant-first", typeAll("က","ေ"), "ကေ")
    check("kye", typeAll("ေ","က","ျ","း"), "ကျေး")
    check("stacked", typeAll("က","္","က","ူ"), "က္ကူ")
    check("kinzi", typeAll("မ","င","်","္","ဂ","လ","ာ"), "မင်္ဂလာ")
    check("myo", typeAll("မ","ြ","ိ","ု","့"), "မြို့")
    check("aung", typeAll("ေ","အ","ာ","င","်"), "အောင်း".dropLast(1))
    // backspace after pending e
    val c = MyanmarComposer(); c.input("ေ")
    val r = c.backspace(); check("backspace-pending-e", r?.composing ?: "null", "")
    check("backspace-empty-null", (c.backspace() == null).toString(), "true")
    // backspace removes last unit only: ေ က ျ -> backspace -> ကေ
    val c2 = MyanmarComposer(); c2.input("ေ"); c2.input("က"); c2.input("ျ")
    check("backspace-medial", c2.backspace()?.composing ?: "null", "ကေ")
    // flush pending e before boundary
    val c3 = MyanmarComposer(); c3.input("ေ"); check("flush-pending", c3.flush(), "ေ")

    // ---- 2026-12-12 second fix: user-reported sequences ----
    // 1. ေ + မ + ာ + င + ် = မောင် (final င+် stays in syllable)
    checkCodepoints("user-maung", typeAll("ေ","မ","ာ","င","်"),
        listOf(0x1019, 0x1031, 0x102C, 0x1004, 0x103A))
    // 2. ပ + ြ + င + ် + ေ + ပ + း = ပြင်ပေး
    //    (ေ typed before ပ, after asat-final syllable ပြင်)
    checkCodepoints("user-pyin-pay", typeAll("ပ","ြ","င","်","ေ","ပ","း"),
        listOf(0x1015, 0x103C, 0x1004, 0x103A, 0x1015, 0x1031, 0x1038))
    // 3. မ + ြ + တ + ် = မြတ်
    checkCodepoints("user-myat", typeAll("မ","ြ","တ","်"),
        listOf(0x1019, 0x103C, 0x1010, 0x103A))
    // 4. အ + ံ + ု = အုံ (ံ typed before ု, stored အ+ု+ံ); +း = အုံး
    checkCodepoints("user-aung-anusvara", typeAll("အ","ံ","ု"),
        listOf(0x1021, 0x102F, 0x1036))
    checkCodepoints("user-aung-anusvara-tone", typeAll("အ","ံ","ု","း"),
        listOf(0x1021, 0x102F, 0x1036, 0x1038))

    // ---- related ----
    check("kaung", typeAll("ေ","က","ာ","င","်"), "ကောင်")
    checkCodepoints("kaung-cp", typeAll("ေ","က","ာ","င","်"),
        listOf(0x1000, 0x1031, 0x102C, 0x1004, 0x103A))
    // No premature commit splitting a syllable: composing only.
    val c4 = MyanmarComposer()
    var commits = ""
    for (ch in listOf("ေ","မ","ာ","င","်")) commits += c4.input(ch).commit
    check("maung-no-early-commit", commits, "")
    check("maung-composing", c4.composingText, "မောင်")
    // Backspace step-by-step: မောင် -> မောင -> မော -> မေ -> ေ -> ""
    check("maung-bs1", c4.backspace()?.composing ?: "null", "မောင")
    check("maung-bs2", c4.backspace()?.composing ?: "null", "မော")
    check("maung-bs3", c4.backspace()?.composing ?: "null", "မေ")
    check("maung-bs4", c4.backspace()?.composing ?: "null", "ေ")
    check("maung-bs5", c4.backspace()?.composing ?: "null", "")
    // Backspace step-by-step: ပြင်ပေး -> ပြင်ပေ -> ပြင်ေ -> ပြင် -> ပြင -> ပြ
    val c5 = MyanmarComposer()
    for (ch in listOf("ပ","ြ","င","်","ေ","ပ","း")) c5.input(ch)
    check("pyinpay-composing", c5.composingText, "ပြင်ပေး")
    check("pyinpay-bs1", c5.backspace()?.composing ?: "null", "ပြင်ပေ")
    check("pyinpay-bs2", c5.backspace()?.composing ?: "null", "ပြင်ေ")
    check("pyinpay-bs3", c5.backspace()?.composing ?: "null", "ပြင်")
    check("pyinpay-bs4", c5.backspace()?.composing ?: "null", "ပြင")
    check("pyinpay-bs5", c5.backspace()?.composing ?: "null", "ပြ")
    // ---- 2026-12-12 third fix: Enter / newline decision ----
    fun enter(inputType: Int, imeOptions: Int): String {
        val (d, a) = EnterAction.decide(inputType, imeOptions)
        return if (d == EnterAction.Decision.NEWLINE) "NEWLINE" else "ACTION:$a"
    }
    val text = EnterAction.TYPE_CLASS_TEXT
    val multi = text or EnterAction.TYPE_TEXT_FLAG_MULTI_LINE
    val imeMulti = text or EnterAction.TYPE_TEXT_FLAG_IME_MULTI_LINE
    // Multiline always newline, even if app declares an action
    check("enter-multiline-done", enter(multi, EnterAction.ACTION_DONE), "NEWLINE")
    check("enter-multiline-send", enter(multi, EnterAction.ACTION_SEND), "NEWLINE")
    check("enter-ime-multiline-done", enter(imeMulti, EnterAction.ACTION_DONE), "NEWLINE")
    check("enter-multiline-none", enter(multi, EnterAction.ACTION_NONE), "NEWLINE")
    // Single-line with action -> perform it
    check("enter-single-search", enter(text, EnterAction.ACTION_SEARCH), "ACTION:3")
    check("enter-single-send", enter(text, EnterAction.ACTION_SEND), "ACTION:4")
    check("enter-single-done", enter(text, EnterAction.ACTION_DONE), "ACTION:6")
    check("enter-single-go", enter(text, EnterAction.ACTION_GO), "ACTION:2")
    check("enter-single-next", enter(text, EnterAction.ACTION_NEXT), "ACTION:5")
    // No action -> newline
    check("enter-single-none", enter(text, EnterAction.ACTION_NONE), "NEWLINE")
    check("enter-single-unspecified", enter(text, EnterAction.ACTION_UNSPECIFIED), "NEWLINE")
    check("enter-no-editor-info", enter(0, 0), "NEWLINE")
    // IME_FLAG_NO_ENTER_ACTION overrides any declared action
    check("enter-no-enter-action-flag",
        enter(text, EnterAction.FLAG_NO_ENTER_ACTION or EnterAction.ACTION_DONE), "NEWLINE")
    check("enter-no-enter-action-multiline",
        enter(multi, EnterAction.FLAG_NO_ENTER_ACTION or EnterAction.ACTION_SEND), "NEWLINE")

    // ---- 2026-12-12 fourth fix: delete one letter, keep typing ----
    // Sim mirrors MyanmarImeService exactly: resync-from-editor
    // before typing, token backspace while composing, ONE-codepoint
    // delete + re-adopt when committed. `text` = editor before cursor.
    class Sim {
        var committed = ""
        var composingInEditor = true
        val composer = MyanmarComposer()
        val editorText: String get() = committed + if (composingInEditor) composer.composingText else ""
        fun resync() {
            val beforeText: String = editorText
            if (composer.hasPending && !composer.isInSync(beforeText)) composer.reset()
            if (!composer.hasPending) {
                val adopted = composer.adoptTrailing(beforeText)
                if (adopted != null) committed = committed.dropLast(adopted.length)
            }
            composingInEditor = true
        }
        fun type(vararg chars: String) { for (ch in chars) { resync(); composer.input(ch) } }
        fun flush() { committed += composer.flush() }
        fun space() { flush(); committed += " " }
        fun commitRaw(s: String) { flush(); committed += s }
        fun backspace() {
            val beforeText: String = editorText
            if (composer.hasPending && !composer.isInSync(beforeText)) composer.reset()
            if (composer.backspace() != null) { composingInEditor = true; return }
            val len = MyanmarComposer.deleteOneCodepointLength(beforeText)
            if (len == 0) return
            committed = committed.dropLast(len)
            resync()
        }
        /** Cursor tapped elsewhere: composing region gone, tokens stale. */
        fun moveCursor(beforeCursor: String) {
            committed = beforeCursor; composingInEditor = false
        }
    }
    // a) မောင် backspace once, retype ် (composing and flushed)
    val sa = Sim(); sa.type("ေ","မ","ာ","င","်"); sa.backspace()
    check("fix4-a-bs", sa.editorText, "မောင"); sa.type("်")
    checkCodepoints("fix4-a-retype", sa.editorText, listOf(0x1019,0x1031,0x102C,0x1004,0x103A))
    val sa2 = Sim(); sa2.type("ေ","မ","ာ","င","်"); sa2.flush(); sa2.backspace()
    check("fix4-a2-bs-one-letter", sa2.editorText, "မောင"); sa2.type("်")
    check("fix4-a2-retype", sa2.editorText, "မောင်")
    // b) ပြင်ပေး backspace း retype; backspace twice retype ပ+း
    val sb = Sim(); sb.type("ပ","ြ","င","်","ေ","ပ","း"); sb.backspace()
    check("fix4-b-bs", sb.editorText, "ပြင်ပေ"); sb.type("း")
    check("fix4-b-retype", sb.editorText, "ပြင်ပေး")
    sb.backspace(); sb.backspace()
    check("fix4-b-bs2", sb.editorText, "ပြင်ေ"); sb.type("ပ","း")
    checkCodepoints("fix4-b-retype2", sb.editorText,
        listOf(0x1015,0x103C,0x1004,0x103A,0x1015,0x1031,0x1038))
    // b2) flushed: delete း then ေ (one codepoint each), type ေ+း
    val sb2 = Sim(); sb2.type("ပ","ြ","င","်","ေ","ပ","း"); sb2.flush()
    sb2.backspace(); check("fix4-b2-bs1", sb2.editorText, "ပြင်ပေ")
    sb2.backspace(); check("fix4-b2-bs2", sb2.editorText, "ပြင်ပ")
    sb2.type("ေ","း"); check("fix4-b2-retype", sb2.editorText, "ပြင်ပေး")
    // c) ကေ backspace, retype — no duplicated ေ
    val sc = Sim(); sc.type("ေ","က"); sc.backspace()
    check("fix4-c-bs", sc.editorText, "ေ"); sc.type("က")
    check("fix4-c-retype", sc.editorText, "ကေ")
    val sc2 = Sim(); sc2.type("ေ","က"); sc2.flush(); sc2.backspace()
    check("fix4-c2-bs", sc2.editorText, "က"); sc2.type("ေ")
    check("fix4-c2-retype", sc2.editorText, "ကေ")
    // d) flush with space, backspace into previous syllable, continue
    val sd = Sim(); sd.type("ေ","မ","ာ","င","်"); sd.space(); sd.backspace()
    check("fix4-d-bs-space", sd.editorText, "မောင်"); sd.backspace()
    check("fix4-d-bs-asat", sd.editorText, "မောင"); sd.type("်")
    check("fix4-d-retype", sd.editorText, "မောင်")
    // e) editor lost ာ (မေင်), typing ာ reorders back to မောင်
    val se = Sim(); se.committed = "မေင်"; se.type("ာ")
    checkCodepoints("fix4-e-reorder", se.editorText, listOf(0x1019,0x1031,0x102C,0x1004,0x103A))
    val se2 = Sim(); se2.committed = "ပြင်ပ"; se2.type("ေ","း")
    check("fix4-e2-reorder", se2.editorText, "ပြင်ပေး")
    // adopt identity guard + trailing segment boundaries
    check("fix4-adopt-nonidentity", MyanmarComposer().adopt("ေက").toString(), "false")
    check("fix4-trailing-space", MyanmarComposer.trailingSegment("မောင် "), "")
    check("fix4-trailing-latin", MyanmarComposer.trailingSegment("abcကေ"), "ကေ")
    check("fix4-delete-len-emoji",
        MyanmarComposer.deleteOneCodepointLength("ကေ😀").toString(), "2")
    check("fix4-delete-len-myanmar",
        MyanmarComposer.deleteOneCodepointLength("မောင်").toString(), "1")
    // f) cursor move: stale ကေ tokens must not be appended to
    val sf = Sim(); sf.type("ေ","က"); sf.moveCursor("မေင်"); sf.type("ာ")
    check("fix4-f-cursor-move", sf.editorText, "မောင်")
    val sf2 = Sim(); sf2.type("ေ","က"); sf2.moveCursor("hello "); sf2.type("က")
    check("fix4-f-cursor-boundary", sf2.editorText, "hello က")
    // anticipate: suggestion / paste / emoji, then keep typing
    val sg = Sim(); sg.commitRaw("မင်္ဂလာပါ "); sg.type("က")
    check("fix4-suggestion-then-type", sg.editorText, "မင်္ဂလာပါ က")
    val sp = Sim(); sp.commitRaw("မေင်"); sp.type("ာ")
    check("fix4-paste-then-type", sp.editorText, "မောင်")
    val sm = Sim(); sm.type("ေ","က"); sm.commitRaw("😀"); sm.backspace()
    check("fix4-emoji-bs", sm.editorText, "ကေ"); sm.type("း")
    check("fix4-emoji-bs-type", sm.editorText, "ကေး")
    val sm2 = Sim(); sm2.type("ေ","က"); sm2.commitRaw("😀"); sm2.type("က")
    check("fix4-emoji-boundary", sm2.editorText, "ကေ😀က")

    // ---- 2026-12-12 fifth fix: Gboard-style logic ----
    // Spacebar: tap = space, swipe/long-press = language toggle.
    check("fix5-space-tap",
        GboardLogic.spaceAction(0f, false).name, "SPACE")
    check("fix5-space-small-drift",
        GboardLogic.spaceAction(20f, false).name, "SPACE")
    check("fix5-space-swipe-right",
        GboardLogic.spaceAction(60f, false).name, "TOGGLE_LANGUAGE")
    check("fix5-space-swipe-left",
        GboardLogic.spaceAction(-60f, false).name, "TOGGLE_LANGUAGE")
    check("fix5-space-long-press",
        GboardLogic.spaceAction(0f, true).name, "TOGGLE_LANGUAGE")
    check("fix5-toggle-mm-en",
        GboardLogic.toggledIsMyanmar(true).toString(), "false")
    check("fix5-toggle-en-mm",
        GboardLogic.toggledIsMyanmar(false).toString(), "true")
    // Legacy intense themes map to soft palettes.
    check("fix5-theme-darknavy-softdark",
        GboardLogic.mapLegacyThemeIndex(0).toString(), "1")
    check("fix5-theme-light-light",
        GboardLogic.mapLegacyThemeIndex(1).toString(), "0")
    check("fix5-theme-blue-pastel",
        GboardLogic.mapLegacyThemeIndex(2).toString(), "2")
    check("fix5-theme-purple-pastel",
        GboardLogic.mapLegacyThemeIndex(3).toString(), "3")
    // Back in panels returns to typing; in typing it does not.
    check("fix5-back-emoji",
        GboardLogic.backReturnsToTyping("EMOJI").toString(), "true")
    check("fix5-back-clipboard",
        GboardLogic.backReturnsToTyping("CLIPBOARD").toString(), "true")
    check("fix5-back-typing",
        GboardLogic.backReturnsToTyping("MYANMAR").toString(), "false")
    // Bottom row: LANG immediately left of SPACE, ENTER far right.
    check("fix5-bottom-row-order",
        GboardLogic.bottomRowOrder.joinToString(","),
        "SYM_OR_ABC,COMMA,LANG,SPACE,PERIOD,ENTER")

    // ---- 2026-12-13 fix: ကလေး — ေ after a bare onset ----
    // Visual order က + ေ + လ + း: ေ belongs to လ, not bare က.
    checkCodepoints("fix6-kalay-visual", typeAll("က","ေ","လ","း"),
        listOf(0x1000, 0x101C, 0x1031, 0x1038))
    // Logical order က + လ + ေ + း gives the same stored text.
    checkCodepoints("fix6-kalay-logical", typeAll("က","လ","ေ","း"),
        listOf(0x1000, 0x101C, 0x1031, 0x1038))
    // အ + ေ + မ = အမေ, အ + ေ + ဖ = အဖေ (ေ to following onset)
    checkCodepoints("fix6-amay", typeAll("အ","ေ","မ"),
        listOf(0x1021, 0x1019, 0x1031))
    checkCodepoints("fix6-aphay", typeAll("အ","ေ","ဖ"),
        listOf(0x1021, 0x1016, 0x1031))
    // Next key tone / end: ေ stays with the previous onset.
    checkCodepoints("fix6-kay-tone", typeAll("က","ေ","း"),
        listOf(0x1000, 0x1031, 0x1038))
    check("fix6-kay-flush", typeAll("က","ေ"), "ကေ")
    val c6 = MyanmarComposer(); c6.input("က"); c6.input("ေ")
    check("fix6-kay-composing", c6.composingText, "ကေ")
    check("fix6-kay-flush-direct", c6.flush(), "ကေ")
    // က + ေ + လ = ကလေ (no tone yet)
    checkCodepoints("fix6-kalay-no-tone", typeAll("က","ေ","လ"),
        listOf(0x1000, 0x101C, 0x1031))
    // Delete း, retype း — composing and flushed/adopted.
    val c7 = MyanmarComposer()
    for (ch in listOf("က","ေ","လ","း")) c7.input(ch)
    check("fix6-kalay-composing", c7.composingText, "ကလေး")
    check("fix6-kalay-bs", c7.backspace()?.composing ?: "null", "ကလေ")
    c7.input("း")
    checkCodepoints("fix6-kalay-retype", c7.composingText,
        listOf(0x1000, 0x101C, 0x1031, 0x1038))
    val s6 = Sim(); s6.type("က","ေ","လ","း"); s6.flush(); s6.backspace()
    check("fix6-kalay-flushed-bs", s6.editorText, "ကလေ")
    s6.type("း")
    checkCodepoints("fix6-kalay-flushed-retype", s6.editorText,
        listOf(0x1000, 0x101C, 0x1031, 0x1038))
    // Neighbors: following consonant + ် is a final, ေ stays on က.
    checkCodepoints("fix6-kayin-final", typeAll("က","ေ","င","်"),
        listOf(0x1000, 0x1031, 0x1004, 0x103A))
    // မေမေ resync: logical text adopts (identity) and keeps typing.
    check("fix6-adopt-maymay", MyanmarComposer().adopt("မေမေ").toString(), "true")
    val s7 = Sim(); s7.committed = "မေမေ"; s7.type("း")
    check("fix6-maymay-then-tone", s7.editorText, "မေမေး")
    check("fix6-adopt-kalay", MyanmarComposer().adopt("ကလေး").toString(), "true")

    println("ALL PASS ($passCount checks)")
}
