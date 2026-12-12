# မိုးဧကရီ Keyboard — Myanmar Unicode Keyboard (Source Code)

Android Myanmar Unicode keyboard, written in **Kotlin** with
`InputMethodService` (IME) and a custom Canvas `KeyboardView`.
Design follows the Gboard-style layout image: dark navy background,
rounded keys, white main character, small **gold** shift/long-press
character at the top-right of each key, small English key letter at
the bottom-left.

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
- **Beautiful long-press popup**: magnified key preview on press;
  long-press opens a rounded popup bubble with gold accent and shadow
  above the key — slide your finger to choose, release to commit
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
- Toolbar: 📋 clipboard · 😊 emoji · 🌐 language · ⚙ settings

**Not included (by request):** no Zawgyi↔Unicode converter,
no voice typing.

## Myanmar typing order / စာရိုက်တဲ့ အစဉ်

Characters are committed in exactly the order tapped — Unicode
logical order: consonant → medials (ျ ြ ွ ှ) → vowel signs → tone
marks. No reordering is done, so the stored text is correct Unicode.

- Stacked consonants (ပါဌ်ဆင့်): consonant + **္** + consonant,
  e.g. က + ္ + က = **က္က** (္ is Shift/long-press of ်)
- Kinzi (ကင်းစီး) is typed in standard Unicode logical order.
- Example: မ + ြ + ိ + ု + ့ = **မြို့**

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
