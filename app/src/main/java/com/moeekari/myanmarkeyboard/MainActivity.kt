package com.moeekari.myanmarkeyboard

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.*

/** Settings screen built with plain Android Views (no extra UI deps). */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            setBackgroundColor(Color.rgb(24, 26, 38))
        }
        fun title(text: String, size: Float = 24f) = TextView(this).apply {
            this.text = text; textSize = size; setTextColor(Color.WHITE)
            setPadding(0, 24, 0, 12)
        }
        fun note(text: String) = TextView(this).apply {
            this.text = text; textSize = 15f; setTextColor(Color.rgb(190, 198, 225))
            setPadding(0, 6, 0, 12)
        }
        fun button(text: String, action: () -> Unit) = Button(this).apply {
            this.text = text; setOnClickListener { action() }
        }

        root.addView(title(getString(R.string.settings_title), 28f))
        root.addView(note("၁။ Keyboard ကို အရင် Enable လုပ်ပါ။  ၂။ ပြီးရင် Choose မှာ မိုးဧကရီ Keyboard ကို ရွေးပါ။"))
        root.addView(button(getString(R.string.enable_keyboard)) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        root.addView(button(getString(R.string.choose_keyboard)) {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })

        root.addView(title(getString(R.string.theme)))
        val themeGroup = RadioGroup(this)
        Themes.all.forEachIndexed { index, theme ->
            themeGroup.addView(RadioButton(this).apply {
                text = theme.name; setTextColor(Color.WHITE)
                isChecked = Prefs.themeIndex(this@MainActivity) == index
                setOnClickListener { Prefs.setThemeIndex(this@MainActivity, index) }
            })
        }
        root.addView(themeGroup)

        root.addView(title("အခြား ဆက်တင်"))
        root.addView(Switch(this).apply {
            text = getString(R.string.vibration); setTextColor(Color.WHITE)
            isChecked = Prefs.vibration(this@MainActivity)
            setOnCheckedChangeListener { _, v -> Prefs.setVibration(this@MainActivity, v) }
        })
        root.addView(Switch(this).apply {
            text = getString(R.string.sound); setTextColor(Color.WHITE)
            isChecked = Prefs.sound(this@MainActivity)
            setOnCheckedChangeListener { _, v -> Prefs.setSound(this@MainActivity, v) }
        })

        root.addView(title(getString(R.string.key_height)))
        // 70% .. 140%. Writing the pref fires the IME's prefs listener,
        // so an open keyboard resizes live; it also re-reads on show.
        val heightLabel = note("")
        fun showHeight(scale: Float) {
            heightLabel.text = "ကီးဘုတ် အရွယ်: ${(scale * 100).toInt()}%  " +
                "(keyboard toolbar က A− / A+ နဲ့လည်း ချိန်လို့ရတယ်)"
        }
        showHeight(Prefs.keyHeightScale(this))
        root.addView(heightLabel)
        root.addView(SeekBar(this).apply {
            max = 70 // 0.7x .. 1.4x
            progress = ((Prefs.keyHeightScale(this@MainActivity) - 0.7f) * 100)
                .toInt().coerceIn(0, 70)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val scale = 0.7f + p / 100f
                    Prefs.setKeyHeightScale(this@MainActivity, scale)
                    showHeight(scale)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) = Unit
            })
        })
        root.addView(Switch(this).apply {
            text = "မြန်မာကီးပေါ် English စာလုံး ပြမယ်"; setTextColor(Color.WHITE)
            isChecked = Prefs.showEnglishLetters(this@MainActivity)
            setOnCheckedChangeListener { _, v ->
                Prefs.setShowEnglishLetters(this@MainActivity, v)
            }
        })
        root.addView(Switch(this).apply {
            // Default OFF: secondary letters cluttered the key face.
            // Long-press popup still shows them either way.
            text = "ဒုတိယအက္ခရာ ပြရန်"; setTextColor(Color.WHITE)
            isChecked = Prefs.showSecondaryLetters(this@MainActivity)
            setOnCheckedChangeListener { _, v ->
                Prefs.setShowSecondaryLetters(this@MainActivity, v)
            }
        })
        root.addView(note("ပိတ်ထားရင် ကီးပေါ်မှာ အဓိကအက္ခရာတစ်ခုပဲ ရှင်းရှင်းပေါ်မယ်။ " +
            "ဒုတိယအက္ခရာတွေကို ကီးကြာကြာနှိပ် popup မှာ ကြည့်လို့ရတယ်။"))

        root.addView(title("စမ်းရိုက်ရန်"))
        root.addView(EditText(this).apply {
            hint = getString(R.string.test_hint)
            setTextColor(Color.WHITE); setHintTextColor(Color.rgb(150, 160, 190))
            minLines = 3
            // Multiline field: Enter must insert a new line here
            // (စာကြောင်းနောက်တစ်ကြောင်း ကူးလို့ရရမယ်).
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = android.view.inputmethod.EditorInfo.IME_FLAG_NO_ENTER_ACTION
            gravity = android.view.Gravity.TOP
        })
        root.addView(note("Clipboard: ကူးထားတဲ့ စာနောက်ဆုံး ၅ ခုကို keyboard toolbar က 📋 မှာ သိမ်းထားပေးပါတယ်။"))

        setContentView(ScrollView(this).apply { addView(root) })
    }
}
