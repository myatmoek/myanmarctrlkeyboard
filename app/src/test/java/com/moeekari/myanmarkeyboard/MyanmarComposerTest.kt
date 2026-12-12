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

    println("ALL PASS ($passCount checks)")
}
