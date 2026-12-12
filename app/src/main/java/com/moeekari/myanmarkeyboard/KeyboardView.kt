package com.moeekari.myanmarkeyboard

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min

interface KeyboardListener {
    fun onChar(text: String)
    fun onBackspace()
    fun onDeleteWord()
    fun onEnter()
    fun onSpace()
    fun onOpenSettings()
    fun onPasteClipboard(text: String)
    fun onDeleteClipboard(text: String)
    fun onSuggestion(word: String)
    fun onKeyFeedback()
    /** Flush pending composing syllable (ေ-first) before mode change. */
    fun onFlushComposing()
    /** Key-height pref changed: IME window must re-measure/resize. */
    fun onKeyboardSizeChanged()
}

/**
 * Custom Canvas keyboard, near-identical to Gboard in look and
 * behaviour (fifth fix):
 *  - soft Gboard palettes (Light default / Soft Dark / pastels),
 *    flat rounded-rectangle keys, small gaps, subtle border,
 *    one clean main character per key (secondary hidden default)
 *  - bottom row ?123 | , | 🌐 | Space | . | Enter — language
 *    switch in the thumb zone; swipe or long-press the spacebar
 *    also toggles Myanmar <-> English
 *  - emoji/clipboard panels have a Gboard-style bottom bar with a
 *    big ⌨ ABC return button (bottom-left) and ⌫ (bottom-right),
 *    so getting back to typing is one obvious tap; system Back
 *    also returns to typing (see handleBack / IME onKeyDown)
 *  - suggestion strip Gboard-style text with dividers, fixed
 *    height (no နိမ့်/မြင့် jumping while typing)
 * Magnified preview + soft long-press popup bubble as before.
 */
class KeyboardView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var listener: KeyboardListener? = null
    var mode: Mode = Mode.MYANMAR
        private set
    private var previousMode: Mode = Mode.MYANMAR
    var shiftOn = false
        private set
    var capsLock = false
        private set
    var suggestions: List<String> = emptyList()
    var clipboardItems: List<String> = emptyList()

    private val theme: KeyboardTheme
        get() = Themes.all[Prefs.themeIndex(context).coerceIn(0, Themes.all.lastIndex)]

    private data class Placed(val key: Key, val rect: RectF)
    private var placed: List<Placed> = emptyList()
    private var toolbarRects: List<Pair<String, RectF>> = emptyList()
    private var suggestionRects: List<Pair<String, RectF>> = emptyList()
    private var emojiRects: List<Pair<String, RectF>> = emptyList()
    private var clipRects: List<Pair<String, RectF>> = emptyList()
    private var clipDeleteRects: List<Pair<String, RectF>> = emptyList()
    // Panel (emoji/clipboard) Gboard bottom bar + emoji category tabs.
    private var panelReturnRect: RectF? = null   // ⌨ ABC, bottom-left
    private var panelBackspaceRect: RectF? = null // ⌫, bottom-right
    private var panelSpaceRect: RectF? = null
    private var categoryRects: List<Pair<Int, RectF>> = emptyList()
    private var emojiCategory = 0 // 0 = 🕘 recent, 1.. = Layouts.emojiCategories
    private var panelBackspaceRepeating = false

    private var pressed: Placed? = null
    private var popupKey: Placed? = null
    private var popupIndex = 0
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var lastShiftTap = 0L
    private var backspaceRepeating = false
    private var spaceLongPressed = false

    private val handler = Handler(Looper.getMainLooper())
    private val longPressRunnable = Runnable {
        val p = pressed ?: return@Runnable
        when (p.key.type) {
            KeyType.BACKSPACE -> {
                backspaceRepeating = true
                handler.post(backspaceRepeat)
            }
            KeyType.CHAR -> if (p.key.popupChars.size > 1) {
                popupKey = p
                popupIndex = if (shiftOn || capsLock) min(1, p.key.popupChars.lastIndex) else 0
                listener?.onKeyFeedback()
                invalidate()
            }
            // Gboard: long-press spacebar switches language.
            KeyType.SPACE -> {
                spaceLongPressed = true
                listener?.onKeyFeedback(); listener?.onFlushComposing()
                toggleLanguage(); invalidate()
            }
            else -> Unit
        }
    }
    private val panelBackspaceRepeat = object : Runnable {
        override fun run() {
            if (panelBackspaceRepeating) {
                listener?.onBackspace()
                handler.postDelayed(this, 55)
            }
        }
    }
    private val panelBackspaceLongPress = Runnable {
        panelBackspaceRepeating = true
        handler.post(panelBackspaceRepeat)
    }
    private val backspaceRepeat = object : Runnable {
        override fun run() {
            if (backspaceRepeating) {
                listener?.onBackspace()
                handler.postDelayed(this, 55)
            }
        }
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    // Live settings updates: slider / A-/A+ change -> re-measure at once.
    // (Bug fix: previously nothing told the open IME window to resize,
    // so the height slider appeared to do nothing.)
    // Only the key-height pref may change the window height; theme /
    // toggles just redraw. Resizing on every pref change made the
    // keyboard jump နိမ့်/မြင့် while typing (fourth fix).
    private val prefsListener =
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            post {
                if (key == "key_height") {
                    requestLayout(); invalidate(); listener?.onKeyboardSizeChanged()
                } else invalidate()
            }
        }

    init { Prefs.registerListener(context, prefsListener) }

    override fun onDetachedFromWindow() {
        Prefs.unregisterListener(context, prefsListener)
        super.onDetachedFromWindow()
    }

    private val toolbarH get() = dp(44f)
    // FIXED height, always reserved even when empty. It used to be
    // 0 when there were no suggestions and 42dp when auto-compose
    // suggestions appeared, so the whole keyboard jumped up/down
    // (နိမ့်/မြင့်ဖြစ်) while typing. Now typing/suggestions/composing
    // never change the total height; only the user's size setting
    // (A-/A+, slider) does.
    private val suggestionH get() = dp(42f)
    private val rowH get() = dp(56f) * Prefs.keyHeightScale(context)
    // Gboard small gaps between flat keys.
    private val gap get() = dp(4f)

    /** A− / A+ in toolbar: persist new scale and resize immediately. */
    private fun resizeKeyboard(delta: Float) {
        Prefs.setKeyHeightScale(context, Prefs.keyHeightScale(context) + delta)
        requestLayout(); invalidate()
        listener?.onKeyboardSizeChanged()
    }

    /**
     * Combining vowel/medial marks rendered alone get a dotted circle
     * (◌ျ ◌ိ) from the shaping engine — cluttered. Prefixing ZWNJ gives
     * the mark an invisible base so it draws cleanly as ျ ိ ေ …
     * Display only; the committed character is unchanged.
     */
    private fun cleanLabel(s: String): String =
        if (s.length == 1 && s[0] in COMBINING_MARKS) "\u200C" + s else s

    fun setMode(newMode: Mode) {
        // previousMode = last TYPING mode only (Myanmar/English), so
        // ⌨ ABC / Back from emoji, clipboard or symbols always lands
        // on typing keys, never back on another panel.
        if (newMode == Mode.MYANMAR || newMode == Mode.ENGLISH) previousMode = newMode
        mode = newMode
        requestLayout(); invalidate()
    }
    fun toggleLanguage() {
        val currentIsMyanmar = when (mode) {
            Mode.MYANMAR -> true
            Mode.ENGLISH -> false
            else -> previousMode != Mode.ENGLISH
        }
        setMode(if (GboardLogic.toggledIsMyanmar(currentIsMyanmar))
            Mode.MYANMAR else Mode.ENGLISH)
        shiftOn = false; capsLock = false
    }

    /** One-tap return from emoji/clipboard/symbols to typing keys. */
    fun returnToTyping() {
        listener?.onFlushComposing()
        setMode(previousMode)
        invalidate()
    }

    /**
     * System Back: in emoji/clipboard/symbols it returns to the
     * typing keyboard instead of closing the IME (Gboard behaviour;
     * emoji သုံးပြီးရင် စာရိုက်တာ ပြန်ဖော်ရခက်တာ ပြင်).
     * Returns true if consumed.
     */
    fun handleBack(): Boolean {
        if (!GboardLogic.backReturnsToTyping(mode.name)) return false
        returnToTyping()
        return true
    }
    /** Redraw only — must NOT re-measure (height stays fixed typing). */
    fun refresh() { invalidate() }
    /** Re-measure + redraw: keyboard show / size setting only. */
    fun refreshLayout() { requestLayout(); invalidate() }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val rows = 5
        val h = (toolbarH + suggestionH + rows * rowH + (rows + 1) * gap + dp(8f)).toInt()
        setMeasuredDimension(w, h)
    }

    /** Gboard panel bottom bar rects, in the last (5th) row slot. */
    private fun layoutPanelBottomBar(yTop: Float) {
        val w = width.toFloat()
        val y = yTop + 4 * (rowH + gap)
        val abcW = w * 0.22f; val bsW = w * 0.18f
        panelReturnRect = RectF(gap, y, gap + abcW, y + rowH)
        panelBackspaceRect = RectF(w - gap - bsW, y, w - gap, y + rowH)
        panelSpaceRect = RectF(gap + abcW + gap, y, w - gap - bsW - gap, y + rowH)
    }

    private fun currentEmojis(): List<String> =
        if (emojiCategory == 0) {
            Prefs.recentEmojis(context).ifEmpty { Layouts.emojis.take(24) }
        } else Layouts.emojiCategories[emojiCategory - 1].second

    private fun layoutKeys() {
        placed = emptyList(); emojiRects = emptyList(); clipRects = emptyList(); clipDeleteRects = emptyList()
        panelReturnRect = null; panelBackspaceRect = null; panelSpaceRect = null
        categoryRects = emptyList()
        val w = width.toFloat()
        var y = toolbarH + suggestionH + gap
        if (mode == Mode.EMOJI) {
            // Gboard emoji panel, same total height as typing:
            // row 1 = category tabs (🕘 recent + categories),
            // rows 2-4 = emoji grid (8 x 3), row 5 = bottom bar
            // with big ⌨ ABC return (bottom-left) + ⌫ (bottom-right).
            val tabs = listOf("🕘") + Layouts.emojiCategories.map { it.first }
            val tw = (w - gap * (tabs.size + 1)) / tabs.size
            categoryRects = tabs.mapIndexed { i, _ ->
                i to RectF(gap + i * (tw + gap), y, gap + i * (tw + gap) + tw, y + rowH)
            }
            val cols = 8; val cw = (w - gap * (cols + 1)) / cols; val ch = rowH
            val gridY = y + rowH + gap
            emojiRects = currentEmojis().take(24).mapIndexed { i, e ->
                val col = i % cols; val row = i / cols
                e to RectF(gap + col * (cw + gap), gridY + row * (ch + gap),
                    gap + col * (cw + gap) + cw, gridY + row * (ch + gap) + ch)
            }
            layoutPanelBottomBar(y)
            return
        }
        if (mode == Mode.CLIPBOARD) {
            // 5 items in the first 4 row slots (slightly thinner
            // rows), row 5 = Gboard bottom bar with ⌨ ABC return +
            // ⌫. Panel switch never changes total height.
            val areaH = 4 * rowH + 3 * gap
            val itemH = (areaH - 4 * gap) / 5f
            clipRects = clipboardItems.take(5).mapIndexed { i, text ->
                text to RectF(gap, y + i * (itemH + gap), w - gap - dp(52f), y + i * (itemH + gap) + itemH)
            }
            clipDeleteRects = clipboardItems.take(5).mapIndexed { i, text ->
                text to RectF(w - gap - dp(46f), y + i * (itemH + gap), w - gap, y + i * (itemH + gap) + itemH)
            }
            layoutPanelBottomBar(y)
            return
        }
        val rows = Layouts.rowsFor(mode)
        val result = mutableListOf<Placed>()
        for (row in rows) {
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val avail = w - gap * (row.size + 1)
            var x = gap
            for (key in row) {
                val kw = avail * key.weight / totalWeight
                result.add(Placed(key, RectF(x, y, x + kw, y + rowH)))
                x += kw + gap
            }
            y += rowH + gap
        }
        placed = result
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val t = theme
        canvas.drawColor(t.bg)
        layoutKeys()
        drawToolbar(canvas, t)
        drawSuggestions(canvas, t)
        when (mode) {
            Mode.EMOJI -> drawEmoji(canvas, t)
            Mode.CLIPBOARD -> drawClipboard(canvas, t)
            else -> placed.forEach { drawKey(canvas, t, it, it == pressed) }
        }
        // magnified preview for a normal press
        pressed?.let { if (popupKey == null && it.key.type == KeyType.CHAR) drawPreview(canvas, t, it) }
        // long-press popup bubble
        popupKey?.let { drawPopup(canvas, t, it) }
    }

    private fun drawToolbar(canvas: Canvas, t: KeyboardTheme) {
        // Gboard toolbar: flat icons on the keyboard background, no
        // boxed buttons. 🌐 language moved to the bottom row thumb
        // zone; clipboard/emoji/size/settings stay here.
        paint.color = t.toolbarBg
        canvas.drawRect(0f, 0f, width.toFloat(), toolbarH, paint)
        val items = listOf(
            "📋" to "clip", "😊" to "emoji",
            "A−" to "smaller", "A+" to "bigger", "⚙" to "settings"
        )
        val bw = dp(52f); var x = gap
        val rects = mutableListOf<Pair<String, RectF>>()
        for ((icon, id) in items) {
            val r = RectF(x, dp(4f), x + bw, toolbarH - dp(4f))
            rects.add(id to r)
            val active = (id == "emoji" && mode == Mode.EMOJI) ||
                (id == "clip" && mode == Mode.CLIPBOARD)
            if (active) {
                paint.color = t.popupSelectedBg
                canvas.drawRoundRect(r, dp(18f), dp(18f), paint)
            }
            drawCentered(canvas, icon, r.centerX(), r.centerY(), dp(19f), t.text, bold = false)
            x += bw + gap
        }
        toolbarRects = rects
        val label = when (mode) {
            Mode.MYANMAR -> "မြန်မာ"; Mode.ENGLISH -> "English"
            Mode.SYMBOLS -> "သင်္ကေတ"; Mode.EMOJI -> "Emoji"; Mode.CLIPBOARD -> "Clipboard (နောက်ဆုံး ၅ ခု)"
        }
        textPaint.textAlign = Paint.Align.RIGHT
        drawText(canvas, label, width - dp(16f), toolbarH / 2, dp(16f), t.subText, bold = false)
        textPaint.textAlign = Paint.Align.CENTER
    }

    private fun drawSuggestions(canvas: Canvas, t: KeyboardTheme) {
        suggestionRects = emptyList()
        // Reserved strip: draw its background even when empty so the
        // fixed-height area looks intentional, not like a gap.
        paint.color = t.toolbarBg
        canvas.drawRect(0f, toolbarH, width.toFloat(), toolbarH + suggestionH, paint)
        if (suggestions.isEmpty()) return
        // Gboard style: plain centred text, thin dividers, no pills.
        val y = toolbarH
        val w = width / max(1, suggestions.size).toFloat()
        suggestionRects = suggestions.mapIndexed { i, s ->
            s to RectF(i * w, y, (i + 1) * w, y + suggestionH)
        }
        suggestionRects.forEachIndexed { i, (s, r) ->
            if (i > 0) {
                paint.color = t.keyBorder
                canvas.drawRect(r.left, y + dp(10f), r.left + dp(1f),
                    y + suggestionH - dp(10f), paint)
            }
            drawCentered(canvas, s, r.centerX(), r.centerY(), dp(18f), t.text,
                bold = i == suggestions.size / 2)
        }
    }

    private fun displayChar(key: Key): String = when {
        key.type == KeyType.SHIFT && capsLock -> "⇪"
        key.type == KeyType.CHAR && (shiftOn || capsLock) && key.shift.isNotEmpty() -> key.shift
        else -> key.main
    }

    private fun drawKey(canvas: Canvas, t: KeyboardTheme, p: Placed, isPressed: Boolean) {
        val special = p.key.type != KeyType.CHAR
        paint.color = when {
            // Gentle pressed highlight — not a big yellow block.
            isPressed -> t.pressedBg
            p.key.type == KeyType.SHIFT && (shiftOn || capsLock) -> t.pressedBg
            special -> t.keySpecialBg
            else -> t.keyBg
        }
        // Gboard flat key: small radius, subtle shadow + border in
        // light themes, no heavy drop shadow.
        paint.setShadowLayer(dp(1.5f), 0f, dp(1f), Color.argb(45, 0, 0, 0))
        canvas.drawRoundRect(p.rect, dp(7f), dp(7f), paint)
        paint.clearShadowLayer()
        paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(1f)
        paint.color = t.keyBorder
        canvas.drawRoundRect(p.rect, dp(7f), dp(7f), paint)
        paint.style = Paint.Style.FILL
        val label = displayChar(p.key)
        val size = when {
            p.key.type == KeyType.SPACE -> dp(15f)
            label.length > 2 -> dp(15f)
            else -> dp(22f)
        }
        // Spacebar shows the language name small/gray, Gboard style;
        // shift/backspace/enter glyphs are plain (not bold-heavy).
        val mainColor = if (p.key.type == KeyType.SPACE) t.subText else t.text
        val bold = p.key.type == KeyType.CHAR
        drawCentered(canvas, cleanLabel(label), p.rect.centerX(), p.rect.centerY() + dp(2f), size, mainColor, bold = bold)
        // Secondary (shift/long-press) char: hidden by default so the
        // key face stays clean with only the main character centred.
        // Optional Settings toggle ("ဒုတိယအက္ခရာ ပြရန်") shows it
        // small and muted (subText, never yellow). Long-press popup
        // shows the alternatives either way.
        if (p.key.type == KeyType.CHAR && p.key.shift.isNotEmpty() && !shiftOn && !capsLock &&
            Prefs.showSecondaryLetters(context)) {
            drawCentered(canvas, cleanLabel(p.key.shift), p.rect.right - dp(11f), p.rect.top + dp(12f), dp(11f), t.subText, bold = false)
        }
        // English letter bottom-left: optional setting, default OFF
        // (Gboard Myanmar keys don't show it — less clutter).
        if (p.key.eng.isNotEmpty() && Prefs.showEnglishLetters(context)) {
            drawCentered(canvas, p.key.eng, p.rect.left + dp(10f), p.rect.bottom - dp(10f), dp(10f), t.subText, bold = false)
        }
    }

    private fun drawPreview(canvas: Canvas, t: KeyboardTheme, p: Placed) {
        val w = max(p.rect.width() * 1.5f, dp(72f)); val h = dp(84f)
        var left = p.rect.centerX() - w / 2
        left = left.coerceIn(dp(4f), width - w - dp(4f))
        val bottom = p.rect.top - dp(6f); val top = bottom - h
        val r = RectF(left, top, left + w, bottom)
        paint.color = t.popupBg
        paint.setShadowLayer(dp(10f), 0f, dp(5f), Color.argb(110, 0, 0, 0))
        canvas.drawRoundRect(r, dp(18f), dp(18f), paint)
        paint.clearShadowLayer()
        paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(1f); paint.color = t.subText
        canvas.drawRoundRect(r, dp(18f), dp(18f), paint)
        paint.style = Paint.Style.FILL
        drawCentered(canvas, cleanLabel(displayChar(p.key)), r.centerX(), r.centerY(), dp(40f), t.text, bold = true)
    }

    private fun popupRects(p: Placed): List<RectF> {
        val chars = p.key.popupChars
        val cellW = dp(58f); val cellH = dp(72f)
        val totalW = cellW * chars.size
        var left = p.rect.centerX() - totalW / 2
        left = left.coerceIn(dp(4f), max(dp(4f), width - totalW - dp(4f)))
        val bottom = p.rect.top - dp(8f); val top = bottom - cellH
        return chars.indices.map { i -> RectF(left + i * cellW, top, left + (i + 1) * cellW, bottom) }
    }

    private fun drawPopup(canvas: Canvas, t: KeyboardTheme, p: Placed) {
        val rects = popupRects(p)
        if (rects.isEmpty()) return
        val bubble = RectF(rects.first().left, rects.first().top, rects.last().right, rects.last().bottom)
        paint.color = t.popupBg
        paint.setShadowLayer(dp(14f), 0f, dp(7f), Color.argb(120, 0, 0, 0))
        canvas.drawRoundRect(bubble, dp(20f), dp(20f), paint)
        paint.clearShadowLayer()
        paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(1f); paint.color = t.subText
        canvas.drawRoundRect(bubble, dp(20f), dp(20f), paint)
        paint.style = Paint.Style.FILL
        p.key.popupChars.forEachIndexed { i, ch ->
            val r = rects[i]
            if (i == popupIndex) {
                // Gentle theme highlight, not a full yellow block.
                paint.color = t.popupSelectedBg
                val sel = RectF(r.left + dp(4f), r.top + dp(5f), r.right - dp(4f), r.bottom - dp(5f))
                canvas.drawRoundRect(sel, dp(14f), dp(14f), paint)
            }
            drawCentered(canvas, cleanLabel(ch), r.centerX(), r.centerY(),
                if (i == popupIndex) dp(34f) else dp(28f),
                t.text, bold = true)
        }
    }

    /** Gboard panel bottom bar: ⌨ ABC | Space | ⌫, big thumb targets. */
    private fun drawPanelBottomBar(canvas: Canvas, t: KeyboardTheme) {
        panelReturnRect?.let { r ->
            paint.color = t.keySpecialBg
            canvas.drawRoundRect(r, dp(7f), dp(7f), paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(1f)
            paint.color = t.keyBorder
            canvas.drawRoundRect(r, dp(7f), dp(7f), paint)
            paint.style = Paint.Style.FILL
            drawCentered(canvas, "⌨ ABC", r.centerX(), r.centerY(), dp(19f), t.text, bold = true)
        }
        panelSpaceRect?.let { r ->
            paint.color = t.keyBg
            canvas.drawRoundRect(r, dp(7f), dp(7f), paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(1f)
            paint.color = t.keyBorder
            canvas.drawRoundRect(r, dp(7f), dp(7f), paint)
            paint.style = Paint.Style.FILL
            val label = if (previousMode == Mode.ENGLISH) "English" else "မြန်မာ"
            drawCentered(canvas, label, r.centerX(), r.centerY(), dp(15f), t.subText, bold = false)
        }
        panelBackspaceRect?.let { r ->
            paint.color = if (panelBackspaceRepeating) t.pressedBg else t.keySpecialBg
            canvas.drawRoundRect(r, dp(7f), dp(7f), paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(1f)
            paint.color = t.keyBorder
            canvas.drawRoundRect(r, dp(7f), dp(7f), paint)
            paint.style = Paint.Style.FILL
            drawCentered(canvas, "⌫", r.centerX(), r.centerY(), dp(22f), t.text, bold = false)
        }
    }

    private fun drawEmoji(canvas: Canvas, t: KeyboardTheme) {
        // Category tabs (🕘 recent first), selected = soft highlight.
        val tabs = listOf("🕘") + Layouts.emojiCategories.map { it.first }
        for ((i, r) in categoryRects) {
            if (i == emojiCategory) {
                paint.color = t.popupSelectedBg
                canvas.drawRoundRect(r, dp(18f), dp(18f), paint)
            }
            drawCentered(canvas, tabs[i], r.centerX(), r.centerY(), dp(22f), t.text, bold = false)
        }
        for ((e, r) in emojiRects) {
            drawCentered(canvas, e, r.centerX(), r.centerY(), dp(28f), t.text, bold = false)
        }
        drawPanelBottomBar(canvas, t)
    }

    private fun drawClipboard(canvas: Canvas, t: KeyboardTheme) {
        if (clipboardItems.isEmpty()) {
            drawCentered(canvas, "Clipboard မှာ ဘာမှမရှိသေးပါ — စာကူးလိုက်ရင် ဒီမှာ နောက်ဆုံး ၅ ခု သိမ်းပေးမယ်",
                width / 2f, toolbarH + suggestionH + dp(70f), dp(17f), t.subText, bold = false)
            drawPanelBottomBar(canvas, t)
            return
        }
        textPaint.textAlign = Paint.Align.LEFT
        for ((text, r) in clipRects) {
            paint.color = t.keyBg
            canvas.drawRoundRect(r, dp(10f), dp(10f), paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(1f)
            paint.color = t.keyBorder
            canvas.drawRoundRect(r, dp(10f), dp(10f), paint)
            paint.style = Paint.Style.FILL
            val shown = if (text.length > 42) text.take(42) + "…" else text
            drawText(canvas, shown, r.left + dp(14f), r.centerY(), dp(17f), t.text, bold = false)
        }
        textPaint.textAlign = Paint.Align.CENTER
        for ((_, r) in clipDeleteRects) {
            paint.color = t.keySpecialBg
            canvas.drawRoundRect(r, dp(10f), dp(10f), paint)
            drawCentered(canvas, "✕", r.centerX(), r.centerY(), dp(20f), t.subText, bold = true)
        }
        drawPanelBottomBar(canvas, t)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x; val y = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = x; downY = y; downTime = System.currentTimeMillis()
                spaceLongPressed = false
                // toolbar / suggestions / panels first
                toolbarRects.firstOrNull { it.second.contains(x, y) }?.let {
                    listener?.onKeyFeedback()
                    when (it.first) {
                        "clip" -> { listener?.onFlushComposing()
                            setMode(if (mode == Mode.CLIPBOARD) previousMode else Mode.CLIPBOARD) }
                        "emoji" -> { listener?.onFlushComposing()
                            setMode(if (mode == Mode.EMOJI) previousMode else Mode.EMOJI) }
                        "lang" -> { listener?.onFlushComposing(); toggleLanguage() }
                        "smaller" -> resizeKeyboard(-0.05f)
                        "bigger" -> resizeKeyboard(+0.05f)
                        "settings" -> { listener?.onFlushComposing(); listener?.onOpenSettings() }
                    }
                    return true
                }
                suggestionRects.firstOrNull { it.second.contains(x, y) }?.let {
                    listener?.onSuggestion(it.first); return true
                }
                // Panel bottom bar first (emoji + clipboard): big
                // ⌨ ABC return bottom-left, space centre, ⌫ right.
                if (mode == Mode.EMOJI || mode == Mode.CLIPBOARD) {
                    if (panelReturnRect?.contains(x, y) == true) {
                        listener?.onKeyFeedback(); returnToTyping(); return true
                    }
                    if (panelBackspaceRect?.contains(x, y) == true) {
                        listener?.onKeyFeedback(); listener?.onBackspace()
                        handler.postDelayed(panelBackspaceLongPress, 400)
                        invalidate(); return true
                    }
                    if (panelSpaceRect?.contains(x, y) == true) {
                        listener?.onKeyFeedback(); listener?.onSpace(); return true
                    }
                }
                if (mode == Mode.EMOJI) {
                    categoryRects.firstOrNull { it.second.contains(x, y) }?.let {
                        listener?.onKeyFeedback(); emojiCategory = it.first
                        invalidate(); return true
                    }
                    emojiRects.firstOrNull { it.second.contains(x, y) }?.let {
                        // Gboard: tapping emoji inserts and STAYS in
                        // the panel; ⌨ ABC / Back returns to typing.
                        listener?.onKeyFeedback(); listener?.onChar(it.first)
                        Prefs.addRecentEmoji(context, it.first)
                    }
                    return true
                }
                if (mode == Mode.CLIPBOARD) {
                    clipDeleteRects.firstOrNull { it.second.contains(x, y) }?.let {
                        listener?.onDeleteClipboard(it.first); return true
                    }
                    clipRects.firstOrNull { it.second.contains(x, y) }?.let {
                        listener?.onPasteClipboard(it.first); setMode(previousMode); return true
                    }
                    return true
                }
                pressed = placed.firstOrNull { it.rect.contains(x, y) }
                if (pressed != null) {
                    listener?.onKeyFeedback()
                    handler.postDelayed(longPressRunnable, 350)
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                popupKey?.let { p ->
                    val rects = popupRects(p)
                    val idx = rects.indexOfFirst { x >= it.left && x < it.right }
                    if (idx >= 0 && idx != popupIndex) { popupIndex = idx; invalidate() }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                handler.removeCallbacks(panelBackspaceLongPress)
                handler.removeCallbacks(panelBackspaceRepeat)
                panelBackspaceRepeating = false
                val wasRepeating = backspaceRepeating
                backspaceRepeating = false
                handler.removeCallbacks(backspaceRepeat)
                val p = pressed
                val pop = popupKey
                pressed = null; popupKey = null
                if (event.actionMasked == MotionEvent.ACTION_UP && p != null && !wasRepeating) {
                    // swipe-left on backspace deletes a word
                    if (p.key.type == KeyType.BACKSPACE && downX - x > dp(70f)) {
                        listener?.onDeleteWord()
                    } else if (p.key.type == KeyType.SPACE) {
                        // Gboard spacebar: swipe left/right or
                        // long-press toggles language; tap = space.
                        // (Long-press already toggled on the timer;
                        // spaceAction keeps release from also
                        // inserting a space.)
                        val dxDp = (x - downX) / resources.displayMetrics.density
                        when (GboardLogic.spaceAction(dxDp, spaceLongPressed)) {
                            GboardLogic.SpaceAction.TOGGLE_LANGUAGE ->
                                if (!spaceLongPressed) {
                                    listener?.onFlushComposing(); toggleLanguage()
                                }
                            GboardLogic.SpaceAction.SPACE -> listener?.onSpace()
                        }
                        spaceLongPressed = false
                    } else if (pop != null) {
                        val ch = pop.key.popupChars.getOrNull(popupIndex) ?: pop.key.main
                        commitChar(ch)
                    } else {
                        handleKey(p.key)
                    }
                }
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun commitChar(ch: String) {
        listener?.onChar(ch)
        if (shiftOn && !capsLock) shiftOn = false
    }

    private fun handleKey(key: Key) {
        when (key.type) {
            KeyType.CHAR -> commitChar(displayChar(key))
            KeyType.SPACE -> listener?.onSpace()
            KeyType.ENTER -> listener?.onEnter()
            KeyType.BACKSPACE -> listener?.onBackspace()
            KeyType.SHIFT -> {
                val now = System.currentTimeMillis()
                if (now - lastShiftTap < 350) { capsLock = !capsLock; shiftOn = capsLock }
                else { shiftOn = !shiftOn; if (!shiftOn) capsLock = false }
                lastShiftTap = now
            }
            KeyType.SYM -> { listener?.onFlushComposing(); setMode(Mode.SYMBOLS) }
            KeyType.ABC -> { listener?.onFlushComposing(); setMode(previousMode) }
            KeyType.LANG -> { listener?.onFlushComposing(); toggleLanguage() }
            KeyType.EMOJI -> { listener?.onFlushComposing(); setMode(Mode.EMOJI) }
            KeyType.CLIPBOARD -> { listener?.onFlushComposing(); setMode(Mode.CLIPBOARD) }
            KeyType.SETTINGS -> { listener?.onFlushComposing(); listener?.onOpenSettings() }
        }
        invalidate()
    }

    private fun drawCentered(canvas: Canvas, s: String, cx: Float, cy: Float, size: Float, color: Int, bold: Boolean) {
        textPaint.textSize = size; textPaint.color = color
        textPaint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        val fm = textPaint.fontMetrics
        canvas.drawText(s, cx, cy - (fm.ascent + fm.descent) / 2, textPaint)
    }
    private fun drawText(canvas: Canvas, s: String, x: Float, cy: Float, size: Float, color: Int, bold: Boolean) {
        textPaint.textSize = size; textPaint.color = color
        textPaint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        val fm = textPaint.fontMetrics
        canvas.drawText(s, x, cy - (fm.ascent + fm.descent) / 2, textPaint)
    }
    private fun dp(v: Float) = v * resources.displayMetrics.density

    companion object {
        private val COMBINING_MARKS = setOf(
            'ျ', 'ြ', 'ွ', 'ှ', 'ိ', 'ီ', 'ု', 'ူ', 'ေ', 'ဲ',
            'ံ', '့', 'း', '်', '္', 'ာ', 'ါ'
        )
    }
}
