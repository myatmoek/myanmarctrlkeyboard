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
 * Custom Canvas keyboard matching the Gboard-style design:
 * dark navy, rounded keys, one clean main character per key
 * (secondary shift/long-press letter hidden by default — it
 * cluttered the face; long-press popup still shows alternatives),
 * magnified key preview and a soft theme-matched long-press popup
 * bubble (slide to select, release to commit). No bright yellow
 * fills: popup/pressed/selected colours are gentle theme tones.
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

    private var pressed: Placed? = null
    private var popupKey: Placed? = null
    private var popupIndex = 0
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var lastShiftTap = 0L
    private var backspaceRepeating = false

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
            else -> Unit
        }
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
    private val gap get() = dp(7f)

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
        if (newMode != Mode.EMOJI && newMode != Mode.CLIPBOARD) previousMode = newMode
        mode = newMode
        requestLayout(); invalidate()
    }
    fun toggleLanguage() {
        setMode(if (mode == Mode.MYANMAR) Mode.ENGLISH else Mode.MYANMAR)
        shiftOn = false; capsLock = false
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

    private fun layoutKeys() {
        placed = emptyList(); emojiRects = emptyList(); clipRects = emptyList(); clipDeleteRects = emptyList()
        val w = width.toFloat()
        var y = toolbarH + suggestionH + gap
        if (mode == Mode.EMOJI) {
            val cols = 8; val cw = (w - gap * (cols + 1)) / cols; val ch = rowH
            emojiRects = Layouts.emojis.mapIndexed { i, e ->
                val col = i % cols; val row = i / cols
                e to RectF(gap + col * (cw + gap), y + row * (ch + gap),
                    gap + col * (cw + gap) + cw, y + row * (ch + gap) + ch)
            }
            return
        }
        if (mode == Mode.CLIPBOARD) {
            // 5 items fit exactly in the 5-row key area: panel switch
            // never changes total height either.
            val itemH = rowH
            clipRects = clipboardItems.mapIndexed { i, text ->
                text to RectF(gap, y + i * (itemH + gap), w - gap - dp(52f), y + i * (itemH + gap) + itemH)
            }
            clipDeleteRects = clipboardItems.mapIndexed { i, text ->
                text to RectF(w - gap - dp(46f), y + i * (itemH + gap), w - gap, y + i * (itemH + gap) + itemH)
            }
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
        paint.color = t.toolbarBg
        canvas.drawRect(0f, 0f, width.toFloat(), toolbarH, paint)
        val items = listOf(
            "📋" to "clip", "😊" to "emoji", "🌐" to "lang",
            "A−" to "smaller", "A+" to "bigger", "⚙" to "settings"
        )
        val bw = dp(50f); var x = gap
        val rects = mutableListOf<Pair<String, RectF>>()
        for ((icon, id) in items) {
            val r = RectF(x, dp(5f), x + bw, toolbarH - dp(5f))
            rects.add(id to r)
            paint.color = t.keyBg
            canvas.drawRoundRect(r, dp(12f), dp(12f), paint)
            drawCentered(canvas, icon, r.centerX(), r.centerY(), dp(19f), t.text, bold = false)
            x += bw + gap
        }
        toolbarRects = rects
        val label = when (mode) {
            Mode.MYANMAR -> "မြန်မာ"; Mode.ENGLISH -> "English"
            Mode.SYMBOLS -> "သင်္ကေတ"; Mode.EMOJI -> "Emoji"; Mode.CLIPBOARD -> "Clipboard (နောက်ဆုံး ၅ ခု)"
        }
        textPaint.textAlign = Paint.Align.RIGHT
        drawText(canvas, label, width - dp(16f), toolbarH / 2, dp(18f), t.accent, bold = true)
        textPaint.textAlign = Paint.Align.CENTER
    }

    private fun drawSuggestions(canvas: Canvas, t: KeyboardTheme) {
        suggestionRects = emptyList()
        // Reserved strip: draw its background even when empty so the
        // fixed-height area looks intentional, not like a gap.
        paint.color = t.toolbarBg
        canvas.drawRect(0f, toolbarH, width.toFloat(), toolbarH + suggestionH, paint)
        if (suggestions.isEmpty()) return
        val y = toolbarH
        val w = width / max(1, suggestions.size).toFloat()
        suggestionRects = suggestions.mapIndexed { i, s ->
            s to RectF(i * w + gap, y + dp(4f), (i + 1) * w - gap, y + suggestionH - dp(4f))
        }
        for ((s, r) in suggestionRects) {
            paint.color = t.keySpecialBg
            canvas.drawRoundRect(r, dp(14f), dp(14f), paint)
            drawCentered(canvas, s, r.centerX(), r.centerY(), dp(19f), t.text, bold = true)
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
        // soft shadow
        paint.setShadowLayer(dp(3f), 0f, dp(2f), Color.argb(90, 0, 0, 0))
        canvas.drawRoundRect(p.rect, dp(12f), dp(12f), paint)
        paint.clearShadowLayer()
        val mainColor = t.text
        val label = displayChar(p.key)
        val size = when {
            p.key.type == KeyType.SPACE -> dp(18f)
            label.length > 2 -> dp(16f)
            else -> dp(23f)
        }
        drawCentered(canvas, cleanLabel(label), p.rect.centerX(), p.rect.centerY() + dp(2f), size, mainColor, bold = true)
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

    private fun drawEmoji(canvas: Canvas, t: KeyboardTheme) {
        for ((e, r) in emojiRects) {
            paint.color = t.keyBg
            canvas.drawRoundRect(r, dp(12f), dp(12f), paint)
            drawCentered(canvas, e, r.centerX(), r.centerY(), dp(28f), t.text, bold = false)
        }
    }

    private fun drawClipboard(canvas: Canvas, t: KeyboardTheme) {
        if (clipboardItems.isEmpty()) {
            drawCentered(canvas, "Clipboard မှာ ဘာမှမရှိသေးပါ — စာကူးလိုက်ရင် ဒီမှာ နောက်ဆုံး ၅ ခု သိမ်းပေးမယ်",
                width / 2f, toolbarH + suggestionH + dp(70f), dp(17f), t.subText, bold = false)
            return
        }
        textPaint.textAlign = Paint.Align.LEFT
        for ((text, r) in clipRects) {
            paint.color = t.keyBg
            canvas.drawRoundRect(r, dp(14f), dp(14f), paint)
            val shown = if (text.length > 42) text.take(42) + "…" else text
            drawText(canvas, shown, r.left + dp(14f), r.centerY(), dp(17f), t.text, bold = false)
        }
        textPaint.textAlign = Paint.Align.CENTER
        for ((_, r) in clipDeleteRects) {
            paint.color = t.keySpecialBg
            canvas.drawRoundRect(r, dp(14f), dp(14f), paint)
            drawCentered(canvas, "✕", r.centerX(), r.centerY(), dp(20f), t.subText, bold = true)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x; val y = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = x; downY = y; downTime = System.currentTimeMillis()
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
                if (mode == Mode.EMOJI) {
                    emojiRects.firstOrNull { it.second.contains(x, y) }?.let {
                        listener?.onKeyFeedback(); listener?.onChar(it.first)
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
