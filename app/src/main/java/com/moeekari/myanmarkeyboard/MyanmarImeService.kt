package com.moeekari.myanmarkeyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.view.inputmethod.EditorInfo

/**
 * Myanmar Unicode IME.
 *
 * Typing order (မြန်မာစာရေးနည်း): သဝေထိုး (ေ) ကို ဗျည်းရှေ့က
 * အရင်ရိုက်လို့ရတယ် — ေ+က=ကေ, ေ+က+ြ+ာ=ကြော, ေ+မ+ွ+ှ+း=မွှေး,
 * ေ+မ+ာ+င+်=မောင်, ပ+ြ+င+်+ေ+ပ+း=ပြင်ပေး, မ+ြ+တ+်=မြတ်,
 * အ+ံ+ု=အုံ. [MyanmarComposer] is syllable-aware: a consonant
 * followed by ် is the final of the current syllable, ေ after a
 * final+asat syllable starts the next syllable, and ံ typed
 * before ု is stored after it. It holds the segment as composing
 * text (no early commit splitting a syllable) and stores correct
 * Unicode logical order: onset (+္+stacked / kinzi) -> medials
 * (ျ ြ ွ ှ) -> ေ -> vowel signs -> ံ -> final + ် -> tones (့ း).
 * Consonant-first typing (က+ေ) also works. Stacked (ပါဌ်ဆင့်):
 * က + ္ + က = က္က. Kinzi: မ+င+်+္+ဂ+လ+ာ = မင်္ဂလာ.
 */
class MyanmarImeService : InputMethodService(), KeyboardListener {

    private var keyboardView: KeyboardView? = null
    private val composer = MyanmarComposer()
    /** Committed part of the word being typed (for suggestions). */
    private var currentWord = StringBuilder()
    private var clipboardManager: ClipboardManager? = null
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { captureClipboard() }

    override fun onCreate() {
        super.onCreate()
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipListener)
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(clipListener)
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val view = KeyboardView(this)
        view.listener = this
        keyboardView = view
        refreshClipboard(view)
        return view
    }

    override fun onStartInput(info: EditorInfo?, restarting: Boolean) {
        super.onStartInput(info, restarting)
        // New field / restarted input: never carry stale tokens over.
        composer.reset(); currentWord.clear()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        composer.reset(); currentWord.clear()
        // Re-read prefs (theme/height) every time the keyboard shows,
        // so a slider change in Settings applies without reinstall.
        // This (and the size setting) is the ONLY time we re-measure;
        // typing/suggestions must not resize the window (နိမ့်/မြင့်).
        keyboardView?.let {
            it.suggestions = emptyList(); refreshClipboard(it); it.refreshLayout()
        }
        resizeImeWindow()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        keyboardView?.refreshLayout()
        resizeImeWindow()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        // Keyboard hiding: finish composing in the editor, drop tokens.
        try { currentInputConnection?.finishComposingText() } catch (e: Exception) { }
        composer.reset(); currentWord.clear()
        super.onFinishInputView(finishingInput)
    }

    /**
     * Cursor moved / selection changed. If the editor no longer has a
     * composing region (candidatesStart == -1) while we hold tokens,
     * the user tapped elsewhere or the app committed behind our back:
     * drop the stale tokens. The text stays in the editor as-is; the
     * next keystroke resyncs by adopting the segment before the
     * (new) cursor, so typing never appends to a stale syllable.
     */
    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd,
            candidatesStart, candidatesEnd)
        if (composer.hasPending && candidatesStart == -1) {
            composer.reset(); currentWord.clear(); updateSuggestions()
        }
    }

    /**
     * Force the IME window to re-measure at the current key-height
     * scale. Without this the window keeps its old height and the
     * Settings slider / toolbar A-/A+ appear to do nothing.
     */
    private fun resizeImeWindow() {
        val view = keyboardView ?: return
        view.layoutParams = android.widget.FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
        view.requestLayout()
        try {
            window?.window?.setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
        } catch (e: Exception) { /* window not ready yet; next show resizes */ }
    }

    override fun onKeyboardSizeChanged() = resizeImeWindow()

    /**
     * System Back while a panel is open returns to the typing
     * keyboard instead of closing the IME (Gboard behaviour).
     * In typing mode Back keeps its normal system meaning.
     */
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (keyCode == android.view.KeyEvent.KEYCODE_BACK &&
            keyboardView?.handleBack() == true) return true
        return super.onKeyDown(keyCode, event)
    }

    /** Commit any pending composing syllable (e.g. ေ typed first). */
    override fun onFlushComposing() = flushComposer()

    private fun flushComposer() {
        if (!composer.hasPending) return
        val before = currentInputConnection
            ?.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (!composer.isInSync(before)) {
            // Editor text is the truth; stale tokens must not be
            // committed on top of it.
            composer.reset(); return
        }
        val text = composer.flush()
        val ic = currentInputConnection
        if (ic != null) {
            // Composing text already shows the correct Unicode syllable;
            // finishing keeps it. Fall back to commit if needed.
            if (!ic.finishComposingText()) ic.commitText(text, 1)
        }
        currentWord.append(text)
    }

    private fun captureClipboard() {
        val clip = clipboardManager?.primaryClip ?: return
        if (clip.itemCount == 0) return
        val text = clip.getItemAt(0).coerceToText(this)?.toString() ?: return
        ClipboardStore.add(this, text)
        keyboardView?.let { refreshClipboard(it) }
    }

    private fun refreshClipboard(view: KeyboardView) {
        // Also check current clipboard on show, in case it changed while
        // another keyboard / app was in front.
        val clip = clipboardManager?.primaryClip
        if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(this)?.toString()?.let { ClipboardStore.add(this, it) }
        }
        view.clipboardItems = ClipboardStore.items(this)
        view.invalidate()
    }

    private fun updateSuggestions() {
        keyboardView?.let {
            it.suggestions =
                SuggestionEngine.suggest(currentWord.toString() + composer.composingText)
            it.refresh() // redraw only; strip height is fixed/reserved
        }
    }

    /**
     * Resync composer with the REAL editor text before the cursor
     * (fourth fix: တစ်လုံးဖျက်ပြီး ဆက်ရေးရင် မှားကုန်တာ).
     *  - Composing but editor no longer ends with our composing text
     *    (cursor moved, app edited/committed): drop stale tokens.
     *  - Not composing: adopt the trailing Myanmar segment back into
     *    composing (identity-checked in the composer), deleting it
     *    from the editor and re-showing it as composing text, so the
     *    next vowel/medial/tone reorders INTO that syllable instead
     *    of being appended after it in wrong order (မေင်+ာ=မောင်,
     *    not မေင်ာ). At a boundary (space/emoji/digit) nothing is
     *    adopted, so a new word starts clean.
     */
    private fun resyncFromEditor() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (composer.hasPending && !composer.isInSync(before)) {
            composer.reset(); currentWord.clear()
        }
        if (!composer.hasPending) {
            val adopted = composer.adoptTrailing(before) ?: return
            ic.deleteSurroundingText(adopted.length, 0)
            ic.setComposingText(composer.composingText, 1)
            // Adopted text is composing now, not committed word part.
            val word = currentWord.toString()
            if (word.endsWith(adopted)) {
                currentWord.delete(word.length - adopted.length, word.length)
            }
        }
    }

    override fun onChar(text: String) {
        val ic = currentInputConnection ?: return
        val isSyllableChar = text.length == 1 &&
            MyanmarComposer.isMyanmarSyllableChar(text[0])
        if (isSyllableChar) {
            // Never trust stale tokens / never append a mark after a
            // flushed syllable: resync from editor text first.
            resyncFromEditor()
            val r = composer.input(text)
            if (r.commit.isNotEmpty()) {
                ic.commitText(r.commit, 1)
                currentWord.append(r.commit)
            }
            if (r.composing.isNotEmpty()) ic.setComposingText(r.composing, 1)
            else if (r.commit.isEmpty()) ic.finishComposingText()
        } else {
            // Space-like, punctuation ၊ ။, digits, emoji, Latin, paste text:
            // flush pending ေ/syllable first, in correct Unicode order.
            flushComposer()
            ic.commitText(text, 1)
            if (text == " " || text == "။" || text == "၊" ||
                text.any { !MyanmarComposer.isMyanmarSyllableChar(it) && it != ' ' }
            ) currentWord.clear() else currentWord.append(text)
        }
        updateSuggestions()
    }

    override fun onSpace() {
        flushComposer()
        currentInputConnection?.commitText(" ", 1)
        currentWord.clear(); updateSuggestions()
    }

    override fun onEnter() {
        // Flush pending composing syllable (သဝေထိုး-first etc.) first,
        // so Enter never eats it, then decide newline vs editor action.
        flushComposer()
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        val (decision, action) = EnterAction.decide(
            info?.inputType ?: 0, info?.imeOptions ?: 0
        )
        when (decision) {
            EnterAction.Decision.EDITOR_ACTION -> {
                // If the app does not handle the action, fall back to a
                // real Enter key event so the press is never swallowed.
                if (!ic.performEditorAction(action)) sendEnterKeyEvent()
            }
            EnterAction.Decision.NEWLINE -> {
                // စာကြောင်းအသစ်: multiline fields always get "\n".
                // TYPE_NULL editors may ignore commitText, so send the
                // hardware Enter key event there instead.
                if ((info?.inputType ?: 0) == EnterAction.TYPE_NULL) {
                    sendEnterKeyEvent()
                } else {
                    ic.commitText("\n", 1)
                }
            }
        }
        currentWord.clear()
        keyboardView?.suggestions = emptyList()
        updateSuggestions()
    }

    private fun sendEnterKeyEvent() {
        val ic = currentInputConnection ?: return
        ic.sendKeyEvent(android.view.KeyEvent(
            android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(android.view.KeyEvent(
            android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_ENTER))
    }

    override fun onBackspace() {
        val ic = currentInputConnection ?: return
        // Desync check first: if the editor no longer ends with our
        // composing text, tokens are stale — drop them and delete
        // from the real editor text below.
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (composer.hasPending && !composer.isInSync(before)) {
            composer.reset(); currentWord.clear()
        }
        // 1) Delete last typed unit of the composing syllable first
        //    (e.g. pending ေ, or medial after ေ+က+ျ -> ကေ).
        //    Continuing to type afterwards re-parses the remaining
        //    tokens, so order stays correct.
        val r = composer.backspace()
        if (r != null) {
            if (r.composing.isEmpty()) ic.setComposingText("", 1)
            else ic.setComposingText(r.composing, 1)
            updateSuggestions()
            return
        }
        // 2) Committed text: selection, else ONE codepoint
        //    (တစ်လုံး — one letter). It used to delete a whole
        //    grapheme cluster/syllable, so deleting one mistake and
        //    continuing corrupted the word.
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            currentWord.clear()
        } else {
            val len = MyanmarComposer.deleteOneCodepointLength(before)
            if (len == 0) { updateSuggestions(); return }
            ic.deleteSurroundingText(len, 0)
            if (currentWord.isNotEmpty()) currentWord.deleteCharAt(currentWord.lastIndex)
            // 3) Adopt what remains of the syllable/word back into
            //    composing, so the next typed vowel/medial/tone
            //    reorders into it (မောင် -် -> မောင, type ် -> မောင်;
            //    မေင် + ာ -> မောင်) instead of appending after it.
            //    Repeated backspace then deletes adopted tokens one
            //    by one. No adoption across a space/emoji boundary.
            resyncFromEditor()
        }
        updateSuggestions()
    }

    override fun onDeleteWord() {
        composer.reset()
        currentInputConnection?.finishComposingText()
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(64, 0)?.toString() ?: return
        if (before.isEmpty()) return
        val trimmed = before.trimEnd()
        val lastSpace = trimmed.lastIndexOf(' ')
        val deleteCount = if (lastSpace >= 0) before.length - lastSpace - 1 else before.length
        ic.deleteSurroundingText(maxOf(1, deleteCount), 0)
        currentWord.clear(); updateSuggestions()
    }

    override fun onSuggestion(word: String) {
        val ic = currentInputConnection ?: return
        val composingLen = composer.composingText.length
        composer.reset()
        if (composingLen > 0) ic.setComposingText("", 1)
        if (currentWord.isNotEmpty()) ic.deleteSurroundingText(currentWord.length, 0)
        ic.commitText("$word ", 1)
        currentWord.clear(); updateSuggestions()
    }

    override fun onPasteClipboard(text: String) {
        flushComposer()
        currentInputConnection?.commitText(text, 1)
        currentWord.clear(); updateSuggestions()
    }

    override fun onDeleteClipboard(text: String) {
        ClipboardStore.remove(this, text)
        keyboardView?.let { it.clipboardItems = ClipboardStore.items(this); it.invalidate() }
    }

    override fun onOpenSettings() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    override fun onKeyFeedback() {
        if (Prefs.vibration(this)) {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION") vibrator?.vibrate(18)
            }
        }
        if (Prefs.sound(this)) {
            val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audio?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 0.4f)
        }
    }
}
