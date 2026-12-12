package com.moeekari.myanmarkeyboard

import android.content.Context
import android.graphics.Color

enum class KeyType { CHAR, SHIFT, BACKSPACE, SPACE, ENTER, LANG, SYM, EMOJI, CLIPBOARD, SETTINGS, ABC }
enum class Mode { MYANMAR, ENGLISH, SYMBOLS, EMOJI, CLIPBOARD }

data class Key(
    val main: String,
    val shift: String = "",
    val eng: String = "",
    val type: KeyType = KeyType.CHAR,
    val weight: Float = 1f,
    val alternatives: List<String> = emptyList()
) {
    val popupChars: List<String>
        get() = (listOf(main) + listOf(shift) + alternatives).filter { it.isNotEmpty() }.distinct()
}

object Layouts {
    private fun k(main: String, shift: String = "", eng: String = "", alt: List<String> = emptyList()) =
        Key(main, shift, eng, KeyType.CHAR, 1f, alt)

    // Gboard-style Myanmar Unicode layout (logical Unicode order when typed).
    val myanmarRows: List<List<Key>> = listOf(
        listOf(
            k("၁", "ဍ", "1"), k("၂", "", "2"), k("၃", "ဋ", "3"), k("၄", "", "4"),
            k("၅", "", "5"), k("၆", "", "6"), k("၇", "ရ", "7"), k("၈", "", "8"),
            k("၉", "", "9"), k("၀", "", "0")
        ),
        listOf(
            k("ဆ", "ဈ", "Q"), k("တ", "ဝ", "W"), k("န", "ဣ", "E"), k("မ", "", "R"),
            k("အ", "ဤ", "T", listOf("ဥ", "ဦ", "ဧ", "ဩ", "ဪ")), k("ပ", "", "Y"),
            k("က", "ဥ", "U"), k("င", "", "I"), k("သ", "ဿ", "O"),
            k("စ", "ဏ", "P"), k("ဟ", "ဧ", "[")
        ),
        listOf(
            k("ေ", "ဗ", "A"), k("ျ", "ှ", "S"), k("ိ", "ီ", "D"), k("်", "္", "F"),
            k("ါ", "ွ", "G"), k("့", "ံ", "H"), k("ြ", "ဲ", "J"), k("ု", "ဒ", "K"),
            k("ူ", "ဓ", "L"), k("း", "ဂ", ";")
        ),
        listOf(
            Key("⇧", type = KeyType.SHIFT, weight = 1.4f),
            k("ဖ", "ဇ", "Z"), k("ထ", "ဌ", "X"), k("ခ", "ဃ", "C"),
            k("လ", "ဠ", "V"), k("ဘ", "ယ", "B"), k("ည", "ဉ", "N"), k("ာ", "ဦ", "M"),
            Key("⌫", type = KeyType.BACKSPACE, weight = 1.4f)
        ),
        bottomRow("မြန်မာ")
    )

    val englishRows: List<List<Key>> = listOf(
        "1234567890".map { k(it.toString()) },
        "qwertyuiop".map { k(it.toString(), it.uppercaseChar().toString()) },
        "asdfghjkl".map { k(it.toString(), it.uppercaseChar().toString()) },
        listOf(Key("⇧", type = KeyType.SHIFT, weight = 1.4f)) +
            "zxcvbnm".map { k(it.toString(), it.uppercaseChar().toString()) } +
            listOf(Key("⌫", type = KeyType.BACKSPACE, weight = 1.4f)),
        bottomRow("English")
    )

    val symbolRows: List<List<Key>> = listOf(
        listOf("၁","၂","၃","၄","၅","၆","၇","၈","၉","၀").map { k(it) },
        listOf("@","#","\$","%","&","-","+","(",")","/").map { k(it) },
        listOf("*","\"","'",":",";","!","?",".",",","။").map { k(it) },
        listOf(Key("ABC", type = KeyType.ABC, weight = 1.4f)) +
            listOf("~","`","|","•","√","π","÷","×","=").map { k(it) } +
            listOf(Key("⌫", type = KeyType.BACKSPACE, weight = 1.4f)),
        bottomRow("သင်္ကေတ")
    )

    val emojis = listOf(
        "😀","😂","😊","😍","😘","😎","🤔","😢","😭","😡",
        "👍","👎","🙏","👏","💪","❤️","💙","💛","🔥","✨",
        "🎉","🌸","🌙","☀️","⭐","🍚","☕","⚽","🎵","📱",
        "✅","❌","⚠️","💯","🙂","😴","🤣","🥰","😇","🫡"
    )

    private fun bottomRow(spaceLabel: String): List<Key> = listOf(
        Key("?123", type = KeyType.SYM, weight = 1.5f),
        Key("၊", type = KeyType.CHAR, weight = 0.9f),
        Key(spaceLabel, type = KeyType.SPACE, weight = 4.2f),
        Key("။", type = KeyType.CHAR, weight = 0.9f),
        Key("⏎", type = KeyType.ENTER, weight = 1.5f)
    )

    fun rowsFor(mode: Mode): List<List<Key>> = when (mode) {
        Mode.MYANMAR -> myanmarRows
        Mode.ENGLISH -> englishRows
        Mode.SYMBOLS -> symbolRows
        else -> myanmarRows
    }
}

data class KeyboardTheme(
    val name: String, val bg: Int, val keyBg: Int, val keySpecialBg: Int,
    val text: Int, val subText: Int, val accent: Int, val toolbarBg: Int,
    /** Soft popup/preview surface — theme-matched, never bright yellow. */
    val popupBg: Int,
    /** Gentle highlight for the selected popup item / pressed key. */
    val popupSelectedBg: Int,
    val pressedBg: Int
)

object Themes {
    // Accents are muted (soft gold / slate) — the old saturated gold
    // (255,201,84) as a full popup/pressed fill was dizzying
    // (အဝါရောင်ကြီးက မျက်စိမူးစေတယ်). Popup surfaces match each
    // theme; selection is a gentle slate/blue/lavender highlight.
    val all = listOf(
        KeyboardTheme("Dark Navy", Color.rgb(24,26,38), Color.rgb(52,56,78), Color.rgb(70,76,105),
            Color.WHITE, Color.rgb(160,170,200), Color.rgb(196,174,132), Color.rgb(32,35,52),
            popupBg = Color.rgb(62,68,96), popupSelectedBg = Color.rgb(92,102,142),
            pressedBg = Color.rgb(82,88,118)),
        KeyboardTheme("Light", Color.rgb(238,240,245), Color.WHITE, Color.rgb(210,215,228),
            Color.rgb(30,32,44), Color.rgb(110,118,140), Color.rgb(146,118,72), Color.rgb(226,230,240),
            popupBg = Color.WHITE, popupSelectedBg = Color.rgb(205,216,238),
            pressedBg = Color.rgb(218,224,238)),
        KeyboardTheme("Blue", Color.rgb(13,38,76), Color.rgb(28,66,120), Color.rgb(40,88,150),
            Color.WHITE, Color.rgb(170,205,255), Color.rgb(188,172,138), Color.rgb(18,50,96),
            popupBg = Color.rgb(34,78,132), popupSelectedBg = Color.rgb(66,114,174),
            pressedBg = Color.rgb(54,104,164)),
        KeyboardTheme("Purple", Color.rgb(42,20,72), Color.rgb(76,42,120), Color.rgb(98,58,148),
            Color.WHITE, Color.rgb(215,195,255), Color.rgb(198,178,140), Color.rgb(54,28,90),
            popupBg = Color.rgb(88,54,132), popupSelectedBg = Color.rgb(126,92,172),
            pressedBg = Color.rgb(112,76,158))
    )
}

object Prefs {
    private const val NAME = "moe_ekari_keyboard"
    fun themeIndex(c: Context) = c.getSharedPreferences(NAME, Context.MODE_PRIVATE).getInt("theme", 0)
    fun setThemeIndex(c: Context, v: Int) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putInt("theme", v).apply()
    fun vibration(c: Context) = c.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean("vibration", true)
    fun setVibration(c: Context, v: Boolean) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putBoolean("vibration", v).apply()
    fun sound(c: Context) = c.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean("sound", false)
    fun setSound(c: Context, v: Boolean) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putBoolean("sound", v).apply()
    /** 0.7 .. 1.4 multiplier. Same prefs file/key read by IME + settings. */
    fun keyHeightScale(c: Context) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getFloat("key_height", 1f).coerceIn(0.7f, 1.4f)
    fun setKeyHeightScale(c: Context, v: Float) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putFloat("key_height", v.coerceIn(0.7f, 1.4f)).apply()

    /** English letter on Myanmar keys: default OFF (clean Gboard look). */
    fun showEnglishLetters(c: Context) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean("show_english", false)
    fun setShowEnglishLetters(c: Context, v: Boolean) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putBoolean("show_english", v).apply()

    /**
     * Secondary (shift/long-press) letter on the key face: default OFF.
     * Showing it on every key cluttered the main face
     * (ကီးပင်မမျက်နှာပြင်ကို ရှုပ်နေစေတယ်); long-press popup still
     * shows the alternatives. Settings switch can turn it back on.
     */
    fun showSecondaryLetters(c: Context) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean("show_secondary", false)
    fun setShowSecondaryLetters(c: Context, v: Boolean) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putBoolean("show_secondary", v).apply()

    /**
     * Live-update hook: fires in the IME process as soon as any setting
     * (slider in MainActivity, A-/A+ in toolbar) changes, so the open
     * keyboard re-measures immediately instead of using a cached height.
     * Caller must keep a strong reference to [listener].
     */
    fun registerListener(
        c: Context,
        listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener
    ) = c.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        .registerOnSharedPreferenceChangeListener(listener)

    fun unregisterListener(
        c: Context,
        listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener
    ) = c.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        .unregisterOnSharedPreferenceChangeListener(listener)
}
