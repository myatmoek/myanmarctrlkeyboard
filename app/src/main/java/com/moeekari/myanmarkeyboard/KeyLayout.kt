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
        bottomRow("မြန်မာ", comma = "၊", commaAlt = listOf(",", "။", "."),
            period = "။", periodAlt = listOf(".", "၊", ","))
    )

    val englishRows: List<List<Key>> = listOf(
        "1234567890".map { k(it.toString()) },
        "qwertyuiop".map { k(it.toString(), it.uppercaseChar().toString()) },
        "asdfghjkl".map { k(it.toString(), it.uppercaseChar().toString()) },
        listOf(Key("⇧", type = KeyType.SHIFT, weight = 1.4f)) +
            "zxcvbnm".map { k(it.toString(), it.uppercaseChar().toString()) } +
            listOf(Key("⌫", type = KeyType.BACKSPACE, weight = 1.4f)),
        bottomRow("English", comma = ",", commaAlt = listOf("၊", "!", "?"),
            period = ".", periodAlt = listOf("။", ",", "?"))
    )

    val symbolRows: List<List<Key>> = listOf(
        listOf("၁","၂","၃","၄","၅","၆","၇","၈","၉","၀").map { k(it) },
        listOf("@","#","\$","%","&","-","+","(",")","/").map { k(it) },
        listOf("*","\"","'",":",";","!","?",".",",","။").map { k(it) },
        listOf(Key("ABC", type = KeyType.ABC, weight = 1.4f)) +
            listOf("~","`","|","•","√","π","÷","×","=").map { k(it) } +
            listOf(Key("⌫", type = KeyType.BACKSPACE, weight = 1.4f)),
        bottomRow("သင်္ကေတ", comma = "၊", commaAlt = listOf(",", "."),
            period = "။", periodAlt = listOf(".", ","),
            symLabel = "ABC", symType = KeyType.ABC)
    )

    val emojis = listOf(
        "😀","😂","😊","😍","😘","😎","🤔","😢","😭","😡",
        "👍","👎","🙏","👏","💪","❤️","💙","💛","🔥","✨",
        "🎉","🌸","🌙","☀️","⭐","🍚","☕","⚽","🎵","📱",
        "✅","❌","⚠️","💯","🙂","😴","🤣","🥰","😇","🫡"
    )

    /** Gboard-style emoji categories: tab icon -> emojis (24 max shown). */
    val emojiCategories: List<Pair<String, List<String>>> = listOf(
        "😀" to listOf("😀","😂","🤣","😊","🙂","😍","😘","🥰","😎","😇",
            "🤔","😴","😢","😭","😡","🫡","😅","😉","😋","😌","😏","🙄","😬","🤗"),
        "👍" to listOf("👍","👎","🙏","👏","💪","👌","✌️","🤞","👋","🫶",
            "👀","🧠","👂","👃","👄","🦶","🙌","👐","🤲","✋","🖐️","☝️","👆","👇"),
        "❤️" to listOf("❤️","💙","💛","💚","💜","🧡","🖤","🤍","💔","💕",
            "💞","💓","💗","💖","💘","💝","🔥","✨","⭐","🌟","💫","⚡","☀️","🌙"),
        "🎉" to listOf("🎉","🎊","🎁","🎂","🌸","🌺","🌻","🌹","🍀","🎵",
            "🎶","📱","💻","📷","✈️","🚗","🏠","💰","💎","🏆","🥇","🎯","🧸","🎈"),
        "🍚" to listOf("🍚","🍜","🍞","🍰","☕","🍵","🥤","🍺","🍎","🍌",
            "🍇","🍓","🥭","🌶️","🍗","🍔","🍕","🍟","🍦","🍫","🍬","🥚","🧀","🥗"),
        "⚽" to listOf("⚽","🏀","🎾","🏸","🏓","🥊","🏋️","🚴","🏊","🎣",
            "♟️","🎲","🃏","🎮","🎤","🎸","🎹","📚","✏️","📌","✅","❌","⚠️","💯")
    )

    /**
     * Gboard bottom row (thumb zone): ?123 | , | 🌐 | Space | . | Enter.
     * 🌐 language switch is immediately left of the spacebar so the
     * thumb reaches it without going to the toolbar
     * (မြန်မာ-အင်္ဂလိပ် ပြောင်းရတာ လက်မနဲ့ဝေးတယ်). Spacebar shows
     * the language name; swipe/long-press on it also toggles.
     * Myanmar keeps ၊ / ။ primary, ASCII punctuation on long-press.
     */
    private fun bottomRow(
        spaceLabel: String, comma: String, commaAlt: List<String>,
        period: String, periodAlt: List<String>,
        symLabel: String = "?123", symType: KeyType = KeyType.SYM
    ): List<Key> = listOf(
        Key(symLabel, type = symType, weight = 1.35f),
        Key(comma, type = KeyType.CHAR, weight = 0.8f, alternatives = commaAlt),
        Key("🌐", type = KeyType.LANG, weight = 0.9f),
        Key(spaceLabel, type = KeyType.SPACE, weight = 3.7f),
        Key(period, type = KeyType.CHAR, weight = 0.8f, alternatives = periodAlt),
        Key("↵", type = KeyType.ENTER, weight = 1.35f)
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
    val pressedBg: Int,
    /** Subtle key border (Gboard light theme); transparent-ish on dark. */
    val keyBorder: Int
)

object Themes {
    // Gboard-like SOFT palettes (fifth fix: themes အရောင်ရင့်တယ်).
    // Old Dark Navy / saturated Blue / Purple are gone. New order:
    // [Gboard Light (default), Soft Dark, Blue Pastel, Purple Pastel].
    // Stored legacy indices are mapped in Prefs.themeIndex via
    // GboardLogic.mapLegacyThemeIndex, so nobody keeps intense colours.
    val all = listOf(
        // Gboard Light: #F1F3F4 bg, white keys, #DADCE0 borders,
        // special keys light gray, text #202124.
        KeyboardTheme("Light (Gboard)", Color.rgb(241,243,244), Color.WHITE,
            Color.rgb(218,220,224), Color.rgb(32,33,36), Color.rgb(95,99,104),
            Color.rgb(26,115,232), Color.rgb(241,243,244),
            popupBg = Color.WHITE, popupSelectedBg = Color.rgb(211,227,253),
            pressedBg = Color.rgb(218,220,224), keyBorder = Color.rgb(218,220,224)),
        // Soft Dark: Gboard dark #202124 bg, #303134 keys — not pitch
        // black, not saturated navy.
        KeyboardTheme("Dark (အရောင်ပျော့)", Color.rgb(32,33,36), Color.rgb(48,49,52),
            Color.rgb(40,42,45), Color.rgb(232,234,237), Color.rgb(154,160,166),
            Color.rgb(138,180,248), Color.rgb(32,33,36),
            popupBg = Color.rgb(48,49,52), popupSelectedBg = Color.rgb(60,74,99),
            pressedBg = Color.rgb(60,64,67), keyBorder = Color.rgb(60,64,67)),
        // Blue Pastel: pale blue bg, white keys.
        KeyboardTheme("Blue Pastel", Color.rgb(232,240,254), Color.WHITE,
            Color.rgb(210,227,252), Color.rgb(32,33,36), Color.rgb(95,99,104),
            Color.rgb(26,115,232), Color.rgb(232,240,254),
            popupBg = Color.WHITE, popupSelectedBg = Color.rgb(210,227,252),
            pressedBg = Color.rgb(210,227,252), keyBorder = Color.rgb(199,215,245)),
        // Purple Pastel: pale lavender bg, white keys.
        KeyboardTheme("Purple Pastel", Color.rgb(243,232,253), Color.WHITE,
            Color.rgb(233,216,253), Color.rgb(32,33,36), Color.rgb(95,99,104),
            Color.rgb(147,52,230), Color.rgb(243,232,253),
            popupBg = Color.WHITE, popupSelectedBg = Color.rgb(233,216,253),
            pressedBg = Color.rgb(233,216,253), keyBorder = Color.rgb(220,199,245))
    )
}

object Prefs {
    private const val NAME = "moe_ekari_keyboard"
    /**
     * Theme index in the NEW soft order [Light, Soft Dark, Blue
     * Pastel, Purple Pastel]; default 0 = Gboard Light. A stored
     * legacy index (old intense themes) is migrated once via
     * GboardLogic.mapLegacyThemeIndex and re-saved, so existing
     * users land on the closest soft palette automatically.
     */
    fun themeIndex(c: Context): Int {
        val p = c.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        if (!p.contains("theme")) return 0
        val stored = p.getInt("theme", 0)
        if (p.getBoolean("theme_v2", false)) return stored.coerceIn(0, Themes.all.lastIndex)
        val mapped = GboardLogic.mapLegacyThemeIndex(stored)
        p.edit().putInt("theme", mapped).putBoolean("theme_v2", true).apply()
        return mapped
    }
    fun setThemeIndex(c: Context, v: Int) =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putInt("theme", v.coerceIn(0, Themes.all.lastIndex))
            .putBoolean("theme_v2", true).apply()

    /** Recent emojis, most recent first, max 24 (Gboard 🕘 tab). */
    fun recentEmojis(c: Context): List<String> =
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString("recent_emojis", "").orEmpty()
            .split("\u0001").filter { it.isNotEmpty() }
    fun addRecentEmoji(c: Context, emoji: String) {
        val next = (listOf(emoji) + recentEmojis(c).filter { it != emoji }).take(24)
        c.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putString("recent_emojis", next.joinToString("\u0001")).apply()
    }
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
