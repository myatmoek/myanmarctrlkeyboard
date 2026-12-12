package com.moeekari.myanmarkeyboard

import android.content.Context
import org.json.JSONArray

/** Keeps the last 5 copied texts, persisted in SharedPreferences. */
object ClipboardStore {
    private const val NAME = "moe_ekari_clipboard"
    private const val KEY = "items"
    const val MAX_ITEMS = 5

    fun items(context: Context): List<String> {
        val raw = context.getSharedPreferences(NAME, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.optString(it) }.filter { it.isNotEmpty() }
        } catch (e: Exception) { emptyList() }
    }

    fun add(context: Context, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val updated = (listOf(clean) + items(context).filter { it != clean }).take(MAX_ITEMS)
        save(context, updated)
    }

    fun remove(context: Context, text: String) = save(context, items(context).filter { it != text })
    fun clear(context: Context) = save(context, emptyList())

    private fun save(context: Context, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }
}

/**
 * Very small built-in suggestion list. It suggests completions for the
 * current composing word by prefix match. This is intentionally simple —
 * it is not a full dictionary / language model.
 */
object SuggestionEngine {
    private val words = listOf(
        "မင်္ဂလာပါ", "ကျေးဇူးတင်ပါတယ်", "ကျေးဇူးပါ", "နေကောင်းလား", "နေကောင်းပါတယ်",
        "ဟုတ်ကဲ့", "ဟုတ်တယ်", "မဟုတ်ဘူး", "ရပါတယ်", "မရဘူး",
        "သွားမယ်", "လာမယ်", "စားမယ်", "သောက်မယ်", "အိပ်မယ်",
        "ဒီနေ့", "မနက်ဖြန်", "မနေ့က", "အခု", "နောက်မှ",
        "မြန်မာ", "ရန်ကုန်", "မန္တလေး", "မိုးဧကရီ", "ကဒ်",
        "ဂဏန်း", "မနက်", "ညနေ", "တနင်္လာ", "အင်္ဂါ",
        "ဗုဒ္ဓဟူး", "ကြာသပတေး", "သောကြာ", "စနေ", "တနင်္ဂနွေ",
        "ချစ်တယ်", "သတိရတယ်", "စောင့်ပါ", "ခဏလေး", "ပြီးပြီ"
    )

    fun suggest(currentWord: String, limit: Int = 3): List<String> {
        if (currentWord.isEmpty()) return emptyList()
        return words.filter { it.startsWith(currentWord) && it != currentWord }.take(limit)
    }
}
