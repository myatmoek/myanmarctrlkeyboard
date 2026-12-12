package com.moeekari.myanmarkeyboard

/**
 * Pure (Android-free) decision logic for the Gboard-style behaviour,
 * so it can be unit-tested standalone with kotlinc:
 *  - spacebar swipe / long-press = switch Myanmar <-> English
 *    (language switch in the thumb zone, လက်မနဲ့ မဝေးအောင်)
 *  - legacy theme index -> new soft Gboard palette index
 *  - system Back in a panel returns to typing, not close the IME
 */
object GboardLogic {

    enum class SpaceAction { SPACE, TOGGLE_LANGUAGE }

    /** Horizontal swipe distance (dp) on the spacebar that toggles. */
    const val SPACE_SWIPE_THRESHOLD_DP = 48f

    /**
     * Decide what a spacebar press means on release.
     * Long-press, or a clear left/right swipe, switches language;
     * anything else is a normal space. Vertical drift is ignored so
     * glide-typing-ish touches do not toggle by accident.
     */
    fun spaceAction(dxDp: Float, longPressed: Boolean): SpaceAction =
        if (longPressed || kotlin.math.abs(dxDp) >= SPACE_SWIPE_THRESHOLD_DP)
            SpaceAction.TOGGLE_LANGUAGE else SpaceAction.SPACE

    /** Myanmar <-> English. */
    fun toggledIsMyanmar(isMyanmar: Boolean): Boolean = !isMyanmar

    /**
     * Old theme order was [Dark Navy, Light, Blue, Purple] with
     * intense saturated colours (အရောင်ရင့်တယ်). New order is
     * [Gboard Light, Soft Dark, Blue Pastel, Purple Pastel].
     * Map a stored legacy index to the closest new soft palette so
     * nobody is stuck with the old intense colours.
     */
    fun mapLegacyThemeIndex(old: Int): Int = when (old) {
        0 -> 1 // Dark Navy   -> Soft Dark
        1 -> 0 // Light       -> Gboard Light
        2 -> 2 // Blue        -> Blue Pastel
        3 -> 3 // Purple      -> Purple Pastel
        else -> 0
    }

    /** Panels where system Back should return to typing first. */
    fun backReturnsToTyping(modeName: String): Boolean =
        modeName == "EMOJI" || modeName == "CLIPBOARD" || modeName == "SYMBOLS"

    /**
     * Gboard bottom row, left to right. The 🌐 language key sits
     * immediately left of the spacebar (thumb zone); period right
     * of space; Enter far right.
     */
    val bottomRowOrder = listOf(
        "SYM_OR_ABC", "COMMA", "LANG", "SPACE", "PERIOD", "ENTER"
    )
}
