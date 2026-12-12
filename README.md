# မိုးဧကရီ Keyboard — Myanmar Unicode Keyboard (Source Code)

Android Myanmar Unicode keyboard, written in **Kotlin** with
`InputMethodService` (IME) and a custom Canvas `KeyboardView`.
Design follows the Gboard-style layout image: dark navy background,
rounded keys, and **one clean main character per key** — secondary
shift/long-press letters and English letters are hidden by default
(they cluttered the key face; both can be turned back on in
Settings, and long-press popup always shows the alternatives).
Popup/preview colours are soft theme tones, never bright yellow.

> App name is **မိုးဧကရီ Keyboard** — rename it any time in
> `app/src/main/res/values/strings.xml` (`app_name`).
> Package: `com.moeekari.myanmarkeyboard`

## Features / ပါဝင်တဲ့ လုပ်ဆောင်ချက်များ

- **Myanmar Unicode layout (Gboard style)**
  - Digits: ၁ ၂ ၃ ၄ ၅ ၆ ၇ ၈ ၉ ၀ (long-press: ၁→ဍ, ၃→ဋ, ၇→ရ)
  - ဆ(ဈ) တ(ဝ) န(ဣ) မ အ(ဤ) ပ က(ဥ) င သ(ဿ) စ(ဏ) ဟ(ဧ)
  - ေ(ဗ) ျ(ှ) ိ(ီ) ်(္) ါ(ွ) ့(ံ) ြ(ဲ) ု(ဒ) ူ(ဓ) း(ဂ)
  - ဖ(ဇ) ထ(ဌ) ခ(ဃ) လ(ဠ) ဘ(ယ) ည(ဉ) ာ(ဦ)
  - Bottom: `?123` ၊ Space (မြန်မာ) ။ Enter
- **English QWERTY** layout, language toggle (🌐 in toolbar)
- **Shift**: tap once = next char shifted, double-tap = Caps Lock
- **Long-press popup**: magnified key preview on press; long-press
  opens a rounded, soft theme-matched popup bubble (gentle slate /
  blue / lavender selection highlight, no bright yellow fill) above
  the key — slide your finger to choose, release to commit
- **Enter / စာကြောင်းအသစ်**: in multiline fields Enter always
  inserts a new line; in single-line fields it performs the app's
  editor action (search/send/done/go/next) when one is set, and
  `IME_FLAG_NO_ENTER_ACTION` is always respected
- **Backspace**: tap = delete, long-press = repeat delete,
  swipe-left on backspace = delete word
- **Number/symbol page** (`?123`)
- **Emoji panel** (😊 in toolbar) — basic emoji grid
- **Clipboard history**: keeps the **last 5** copied items
  (persisted in SharedPreferences), 📋 toolbar panel, tap to paste,
  ✕ to delete an item. Listens for clipboard changes while the IME
  is active and also checks the clipboard when the keyboard shows.
- **Word suggestions**: small built-in Burmese word list, prefix
  completion strip above the keys, tap to commit. (Simple by design —
  not a full dictionary/language model.)
- **Themes**: Dark Navy (default, as in the design image), Light,
  Blue, Purple — selectable in Settings, persisted
- **Settings**: enable/choose keyboard buttons, theme picker,
  vibration toggle, key-sound toggle, key-height slider, test field
- Toolbar: 📋 clipboard · 😊 emoji · 🌐 language · A−/A+ size · ⚙ settings

**Not included (by request):** no Zawgyi↔Unicode converter,
no voice typing.

## Myanmar typing order / စာရိုက်တဲ့ အစဉ်

မြန်မာစာရေးနည်းအတိုင်း **သဝေထိုး (ေ) ကို ဗျည်းရှေ့က အရင်
ရိုက်လို့ရပါတယ်**။ သိမ်းတဲ့အခါ Unicode logical order အမှန်နဲ့
အလိုအလျောက် စီပေးပါတယ် (`MyanmarComposer.kt`):

| ရိုက်တဲ့အစဉ် | ရတဲ့စာ |
|---|---|
| ေ + က | ကေ |
| ေ + က + ျ | ကျေ |
| ေ + က + ြ + ာ | ကြော |
| ေ + မ + ွ + ှ + း | မွှေး |
| ေ + သ + ာ + က + ြ + ာ | သောကြာ |
| ေ + မ + ေ + မ | မေမေ |
| က + ေ (ဗျည်းအရင်) | ကေ |
| ေ + မ + ာ + င + ် | မောင် |
| ပ + ြ + င + ် + ေ + ပ + း | ပြင်ပေး |
| မ + ြ + တ + ် | မြတ် |
| အ + ံ + ု | အုံ |
| အ + ံ + ု + း | အုံး |
| ေ + က + ာ + င + ် | ကောင် |

- Stored order: onset (+ **္** + stacked / kinzi) → medials
  (ျ ြ ွ ှ) → **ေ** → vowel signs → **ံ** → final consonant + **်**
  → tones (့ း). ံ ကို ု ရှေ့က ရိုက်ရင်လည်း (အ+ံ+ု) သိမ်းတဲ့အခါ
  အ+ု+ံ အစဉ်မှန် ဖြစ်သွားပါတယ်။
- Stacked (ပါဌ်ဆင့်): က + **္** + က = **က္က**
  (္ is Shift/long-press of ်)
- Kinzi (ကင်းစီး): မ + င + ် + ္ + ဂ + လ + ာ = **မင်္ဂလာ**
- Example: မ + ြ + ိ + ု + ့ = **မြို့**
- Backspace deletes the last typed unit of the composing syllable
  first (pending ေ included), then whole grapheme clusters.
- Space / ၊ / ။ / Enter / emoji / language switch flushes the
  pending syllable first, in correct Unicode order.

## Changelog

### 2026-12-12 third fix (Enter / popup အရောင် / ဒုတိယအက္ခရာ)
- **စာကြောင်းနောက်တစ်ကြောင်း ကူးမရတာ ပြင်**: အရင်က Enter က
  editor action (DONE/SEND…) ရှိရင် အမြဲ အဲ့ဒါကိုပဲ လုပ်နေလို့
  multiline field တွေမှာ စာကြောင်းအသစ် မရဘူး။ အခု
  `EnterAction.kt` (pure decision logic) က — multiline
  (`TYPE_TEXT_FLAG_MULTI_LINE` / `IME_MULTI_LINE`) ဆိုရင် action
  ရှိရှိ မရှိရှိ **newline အမြဲ**၊ `IME_FLAG_NO_ENTER_ACTION`
  ပါရင်လည်း newline၊ single-line မှာ search/send/done/go/next
  action ရှိမှသာ editor action လုပ်တယ်၊ action မရှိရင် newline။
  Composing syllable (သဝေထိုး-first) ကို အရင် flush လုပ်ပြီး
  suggestion strip ကိုလည်း ရှင်းပေးတယ် (Enter ကို မပိတ်ဘူး)။
  Action ကို app က မကိုင်ရင် / `TYPE_NULL` editor ဆိုရင်
  KEYCODE_ENTER key event fallback ပို့တယ်။ Settings ရဲ့
  စမ်းရိုက်ရန် field ကိုလည်း multiline အဖြစ် သတ်မှတ်ထားတယ်။
- **Popup အဝါရောင်ကြီး မျက်စိမူးတာ ပြင်**: saturated gold
  (255,201,84) ကို popup ရွေးထားတဲ့နေရာ / နှိပ်ထားတဲ့ကီး /
  shift-active fill အဖြစ် သုံးနေတာ ဖြုတ်ပြီး — theme အလိုက်
  နူးညံ့တဲ့ အရောင်တွေ (Dark Navy: slate, Light: pale blue,
  Blue: soft blue, Purple: lavender) ပြောင်းထားတယ်။ Popup /
  preview surface က theme နဲ့ ကိုက်ညီပြီး stroke က ပါးပါး
  muted အရောင်၊ accent ကိုလည်း muted gold အဖြစ် လျှော့ထားတယ်။
- **ဒုတိယအက္ခရာတွေ ကီးမျက်နှာပြင် ရှုပ်တာ ပြင်**: shift /
  long-press ဒုတိယအက္ခရာကို ကီးပေါ်မှာ **default မပြတော့ဘူး**
  — အဓိကအက္ခရာတစ်ခုပဲ အလယ်မှာ ရှင်းရှင်းပေါ်တယ်။
  Settings မှာ **"ဒုတိယအက္ခရာ ပြရန်"** switch (default OFF)
  ထည့်ထားပြီး ဖွင့်ရင် သေးသေး muted အရောင်နဲ့ ပြတယ်
  (အဝါမဟုတ်ဘူး)။ ကြာကြာနှိပ် popup မှာတော့ အမြဲ ကြည့်လို့ရတယ်။
  English စာလုံးလည်း default OFF အတိုင်းပဲ။
- Tests: composer 36 ခု + Enter decision 14 ခု = **50/50 PASS**
  (kotlinc standalone: multiline+done/send→newline,
  single-line search/send/done/go/next→action, no-action→newline,
  NO_ENTER_ACTION flag→newline)။ Main Kotlin sources compile
  clean against android-35 `android.jar` (vibrator deprecation
  warning ပဲ)။

### 2026-12-12 second fix (မောင် / ပြင်ပေး)
- User စမ်းပြီး ပထမနှစ်တန်း မှားနေတယ်လို့ ပြောတဲ့ sequences
  ပြင်ပြီး: **ေ+မ+ာ+င+်=မောင်**, **ပ+ြ+င+်+ေ+ပ+း=ပြင်ပေး**,
  **မ+ြ+တ+်=မြတ်**, **အ+ံ+ု=အုံ** (အ+ံ+ု+း=အုံး)။
- Root causes: (1) အသတ်ဗျည်း (င/တ + ်) ကို syllable အသစ်
  onset လို့ မှားယူပြီး syllable ကို စောစော commit ခွဲထုတ်နေတာ၊
  (2) အသတ်နဲ့ ဆုံးတဲ့ syllable (ပြင်) နောက်က ေ ကို အဲ့ဒီ
  syllable ထဲ မှားထည့်မိပြီး င+ေ+် ဖြစ်သွားတာ။
- Fix: `MyanmarComposer` ကို syllable-aware parser အဖြစ်
  ပြန်ရေးပြီး — ဗျည်း+် ဆိုရင် လက်ရှိ syllable ရဲ့ final,
  final+် နောက်က ေ ဆိုရင် နောက် syllable အစ, ံ ကို ု နောက်မှာ
  သိမ်း, segment တစ်ခုလုံးကို composing အဖြစ် ထားပြီး
  space/၊/။ မှ commit လုပ်တယ် (syllable မခွဲတော့ဘူး)။
- Tests: `MyanmarComposerTest.kt` — အရင် 16 ခုအပါအဝင်
  **36/36 PASS** (kotlinc standalone, exact codepoints စစ်ပြီး:
  မောင် U+1019 U+1031 U+102C U+1004 U+103A,
  ပြင်ပေး U+1015 U+103C U+1004 U+103A U+1015 U+1031 U+1038)။
  Main Kotlin sources compile clean against android-35
  `android.jar` (pre-existing vibrator deprecation warning ပဲ)။

### 2026-12-12 fix
- **သဝေထိုး ရှေ့ကရိုက်မရတာ ပြင်**: new `MyanmarComposer.kt`
  visual-order composing engine (see typing table above), wired
  into `MyanmarImeService` with `setComposingText`. Tests:
  `app/src/test/.../MyanmarComposerTest.kt` — all cases pass
  (run standalone with kotlinc, no Android needed).
- **အရွယ်အစားချိန်တာ အလုပ်မလုပ်တာ ပြင်**: root cause was the
  open IME window never re-measuring — the slider wrote the pref
  but nothing told the keyboard window to resize. Now:
  Settings slider (70%–140%, with % label) → `Prefs`
  (`moe_ekari_keyboard` / `key_height`) → `KeyboardView` prefs
  listener → `requestLayout()` + `MyanmarImeService.resizeImeWindow()`
  (window `setLayout(MATCH_PARENT, WRAP_CONTENT)`); prefs also
  re-read in `onStartInputView`/`onWindowShown`. Toolbar **A− / A+**
  buttons resize live too.
- **Design cleanup (ရှပ်နေတာ ပြင်)**: dotted circle ◌ removed
  from vowel/medial key labels (ZWNJ display prefix, committed
  char unchanged); English letter on Myanmar keys now optional,
  **default OFF** (Settings switch); gold shift/long-press char
  smaller (11.5dp, top-right corner, clear of main char); main
  char 25dp→23dp; key gap 6dp→7dp; toolbar icons tidier
  (50dp buttons, 19dp icons) with A−/A+ added.

## How to open / build in Android Studio

1. Install **Android Studio** (latest stable) with JDK 17.
2. **File → Open…** and select this folder (`myanmar-keyboard/`).
3. Let Gradle sync (it downloads AGP 8.5.2 / Kotlin 2.0.20 and
   AndroidX Core; internet needed for the first sync).
4. Connect a phone (USB debugging) or start an emulator
   (API 24+), then **Run ▶** the `app` configuration.
5. On the phone: open the app → **Enable** → turn on
   မိုးဧကရီ Keyboard → **Choose** → select it as the current keyboard.
6. For a release build, use **Build → Generate Signed App Bundle / APK**
   in Android Studio with your own keystore.

This package is **source code only** — no APK/AAB is included, and it
has not been tested on a physical phone yet. Please test typing,
popup selection, and clipboard behaviour on a real device.

## File map

```
myanmar-keyboard/
├── settings.gradle / build.gradle / gradle.properties
├── README.md
└── app/
    ├── build.gradle
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/moeekari/myanmarkeyboard/
        │   ├── MyanmarImeService.kt   IME service, clipboard listener,
        │   │                          suggestions, vibration/sound
│   │   ├── MyanmarComposer.kt  သဝေထိုး-first composing engine
        │   │   ├── EnterAction.kt      Enter newline vs editor-action logic
        │   ├── KeyboardView.kt        Canvas keyboard, key preview,
        │   │                          long-press popup, panels, toolbar
        │   ├── KeyLayout.kt           Myanmar/English/symbol layouts,
        │   │                          themes, preferences
        │   ├── Stores.kt              ClipboardStore (last 5),
        │   │                          SuggestionEngine (word list)
        │   └── MainActivity.kt        Settings screen (plain Views)
        └── res/
            ├── xml/method.xml         IME declaration + subtypes
            ├── values/strings.xml     App name & labels (rename here)
            ├── values/themes.xml
            └── drawable/ic_launcher.xml
```

## Known limitations

- Suggestion list is small and prefix-based only.
- Clipboard capture depends on Android clipboard access rules:
  the IME reads the clipboard when it is shown / while active;
  background capture by other apps may be restricted by Android.
- Emoji panel is a basic fixed grid (no categories / skin tones).
- No glide/swipe typing, no voice typing, no Zawgyi conversion.
- Popup/preview rendering and key sizes should be checked on
  different screen sizes; adjust `rowH` / `dp()` values in
  `KeyboardView.kt` if needed.
