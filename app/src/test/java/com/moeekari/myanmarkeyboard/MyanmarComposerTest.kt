package com.moeekari.myanmarkeyboard
fun typeAll(vararg chars: String): String {
    val c = MyanmarComposer(); val out = StringBuilder()
    for (ch in chars) { val r = c.input(ch); out.append(r.commit) }
    out.append(c.flush()); return out.toString()
}
fun check(name: String, got: String, want: String) {
    val ok = got == want
    println((if (ok) "PASS" else "FAIL") + " $name: got=$got want=$want codepoints=" + got.map { "U+%04X".format(it.code) })
    if (!ok) kotlin.system.exitProcess(1)
}
fun main() {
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
    println("ALL PASS")
}
