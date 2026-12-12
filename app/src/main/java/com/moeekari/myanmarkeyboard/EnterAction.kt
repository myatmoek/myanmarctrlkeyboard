package com.moeekari.myanmarkeyboard

/**
 * Pure decision logic for the Enter key (no Android dependencies,
 * so it is unit-testable standalone with kotlinc).
 *
 * စာကြောင်းနောက်တစ်ကြောင်း ကူးလို့ရဖို့: Enter must insert a
 * newline in multiline fields even when the app also sets an editor
 * action (DONE/SEND/…). The editor action is performed only in a
 * single-line field that asks for one (search/send/done/go/next),
 * and never when the app sets IME_FLAG_NO_ENTER_ACTION.
 *
 * Constant values mirror android.view.inputmethod.EditorInfo and
 * android.text.InputType.
 */
object EnterAction {
    // EditorInfo.IME_ACTION_*
    const val ACTION_UNSPECIFIED = 0
    const val ACTION_NONE = 1
    const val ACTION_GO = 2
    const val ACTION_SEARCH = 3
    const val ACTION_SEND = 4
    const val ACTION_NEXT = 5
    const val ACTION_DONE = 6
    const val ACTION_PREVIOUS = 7
    const val MASK_ACTION = 0x000000ff
    const val FLAG_NO_ENTER_ACTION = 0x40000000

    // InputType
    const val TYPE_NULL = 0
    const val TYPE_MASK_CLASS = 0x0000000f
    const val TYPE_CLASS_TEXT = 1
    const val TYPE_TEXT_FLAG_MULTI_LINE = 0x00020000
    const val TYPE_TEXT_FLAG_IME_MULTI_LINE = 0x00040000

    enum class Decision { NEWLINE, EDITOR_ACTION }

    /** Returns the decision and, for EDITOR_ACTION, the action id. */
    fun decide(inputType: Int, imeOptions: Int): Pair<Decision, Int> {
        val action = imeOptions and MASK_ACTION
        // App explicitly says Enter is not an action key -> newline.
        if (imeOptions and FLAG_NO_ENTER_ACTION != 0) {
            return Decision.NEWLINE to action
        }
        // Multiline text field -> Enter always makes a new line,
        // whatever action the app also declared.
        val isText = inputType and TYPE_MASK_CLASS == TYPE_CLASS_TEXT
        val isMultiline = inputType and
            (TYPE_TEXT_FLAG_MULTI_LINE or TYPE_TEXT_FLAG_IME_MULTI_LINE) != 0
        if (isText && isMultiline) return Decision.NEWLINE to action
        // Single-line field asking for an action -> perform it.
        return when (action) {
            ACTION_GO, ACTION_SEARCH, ACTION_SEND,
            ACTION_NEXT, ACTION_DONE, ACTION_PREVIOUS ->
                Decision.EDITOR_ACTION to action
            else -> Decision.NEWLINE to action // NONE / UNSPECIFIED / unknown
        }
    }
}
