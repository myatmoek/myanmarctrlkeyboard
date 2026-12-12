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
 * Typing order: characters are committed exactly in the order the user
 * taps them, which is Unicode logical order:
 * consonant -> medials (ျ ြ ွ ှ) -> vowel signs -> tone marks.
 * Stacked consonants (ပါဌ်ဆင့်): consonant + ္ + consonant, e.g. က + ္ + က = က္က.
 * Kinzi is typed in logical order as in standard Unicode text.
 * No reordering is performed, so stored text stays correct Unicode.
 */
class MyanmarImeService : InputMethodService(), KeyboardListener {

    private var keyboardView: KeyboardView? = null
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

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentWord.clear()
        keyboardView?.let { it.suggestions = emptyList(); refreshClipboard(it); it.refresh() }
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
            it.suggestions = SuggestionEngine.suggest(currentWord.toString())
            it.refresh()
        }
    }

    override fun onChar(text: String) {
        currentInputConnection?.commitText(text, 1)
        if (text == " " || text == "။" || text == "၊") currentWord.clear()
        else currentWord.append(text)
        updateSuggestions()
    }

    override fun onSpace() {
        currentInputConnection?.commitText(" ", 1)
        currentWord.clear(); updateSuggestions()
    }

    override fun onEnter() {
        val ic = currentInputConnection ?: return
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
        if (action != null && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            ic.commitText("\n", 1)
        }
        currentWord.clear(); updateSuggestions()
    }

    override fun onBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) ic.commitText("", 1)
        else ic.deleteSurroundingText(1, 0)
        if (currentWord.isNotEmpty()) currentWord.deleteCharAt(currentWord.lastIndex)
        updateSuggestions()
    }

    override fun onDeleteWord() {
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
        if (currentWord.isNotEmpty()) ic.deleteSurroundingText(currentWord.length, 0)
        ic.commitText("$word ", 1)
        currentWord.clear(); updateSuggestions()
    }

    override fun onPasteClipboard(text: String) {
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
