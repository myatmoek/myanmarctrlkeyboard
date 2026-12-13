# KM Keyboard — Myanmar Unicode Keyboard (Source Code)

Android Myanmar Unicode keyboard, written in **Kotlin** with
`InputMethodService` (IME) and a custom Canvas `KeyboardView`.
Look and behaviour are near-identical to **Gboard**: soft Light
(default) / Soft Dark / pastel themes, flat rounded-rectangle keys
with small gaps and subtle borders, **one clean main character per
key** — secondary
shift/long-press letters and English letters are hidden by default
(they cluttered the key face; both can be turned back on in
Settings, and long-press popup always shows the alternatives).
Popup/preview colours are soft theme tones, never bright yellow.

> App name is **KM Keyboard** — rename it any time in
> `app/src/main/res/values/strings.xml` (`app_name`).
> Package: `com.moeekari.myanmarkeyboard`

## Features / ပါဝင်တဲ့ လုပ်ဆောင်ချက်များ

- **Myanmar Unicode layout (Gboard style)**
  - Digits: ၁ ၂ ၃ ၄ ၅ ၆ ၇ ၈ ၉ ၀ (long-press: ၁→ဍ, ၃→ဋ, ၇→ရ)
  - ဆ(ဈ) တ(ဝ) န(ဣ) မ အ(ဤ) ပ က(ဥ) င သ(ဿ) စ(ဏ) ဟ(ဧ)
  - ေ(ဗ) ျ(ှ) ိ(ီ) ်(္) ါ(ွ) ့(ံ) ြ(ဲ) ု(ဒ) ူ(ဓ) း(ဂ)
  - ဖ(ဇ) ထ(ဌ) ခ(ဃ) လ(ဠ) ဘ(ယ) ည(ဉ) ာ(ဦ)
  - Bottom (Gboard): `?123` ၊ 🌐 Space (မြန်မာ) ။ ↵ — 🌐 language
    switch is immediately left of the spacebar (thumb zone);
    swipe or long-press the spacebar also toggles Myanmar/English
- **English QWERTY** layout, language toggle 🌐 in the bottom row
  next to the spacebar (also spacebar swipe / long-press)
- **Shift**: tap once = next char shifted, double-tap = Caps Lock
- **Long-press popup**: magnified key preview on press; long-press
  opens a rounded, soft theme-matched popup bubble (gentle slate /
  blue / lavender selection highlight, no bright yellow fill) above
  the key — slide your finger to choose, release to commit
- **Enter / စာကြောင်းအသစ်**: in multiline fields Enter always
  inserts a new line; in single-line fields it performs the app's
  editor action (search/send/done/go/next) when one is set, and
  `IME_FLAG_NO_ENTER_ACTION` is always respected
- **Backspace**: tap = delete **one letter** (တစ်လုံး), long-press
  = repeat delete, swipe-left on backspace = delete word. After
  deleting one letter you can keep typing — the remaining syllable
  is resynced from the editor and the next vowel/medial/tone
  reorders into it correctly (မောင် −်→ မောင +်→ မောင်;
  မေင် +ာ→ မောင်, never မေင်ာ)
- **Fixed keyboard height**: the suggestion strip height is always
  reserved (even when empty), so auto-compose/suggestions never
  make the keyboard jump နိမ့်/မြင့် while typing; only the size
  setting (A−/A+, slider) changes the height
- **Number/symbol page** (`?123`)
- **Emoji panel** (😊 in toolbar) — Gboard style: category tabs
  (🕘 recent first), emoji grid, and a bottom bar with a big
  **⌨ ABC** return button (bottom-left), space, and ⌫
  (bottom-right). Tapping an emoji inserts it and stays in the
  panel; ⌨ ABC or system Back returns to typing in one tap.
  Clipboard panel has the same ⌨ ABC / ⌫ bottom bar.
- **Clipboard history**: keeps the **last 5** copied items
  (persisted in SharedPreferences), 📋 toolbar panel, tap to paste,
  ✕ to delete an item. Listens for clipboard changes while the IME
  is active and also checks the clipboard when the keyboard shows.
- **Word suggestions**: small built-in Burmese word list, prefix
  completion strip above the keys, tap to commit. (Simple by design —
  not a full dictionary/language model.)
- **Themes** (soft Gboard palettes, အရောင်မရင့်): Light (Gboard,
  default), Dark (အရောင်ပျော့, #202124), Blue Pastel, Purple
  Pastel — selectable in Settings, persisted. Old intense-theme
  choices are migrated to the closest soft palette automatically.
- **Settings**: enable/choose keyboard buttons, theme picker,
  vibration toggle, key-sound toggle, key-height slider, test field
- Toolbar: 📋 clipboard · 😊 emoji · A−/A+ size · ⚙ settings
  (🌐 language is in the bottom row, thumb zone)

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
  first (pending ေ included), then **one codepoint at a time**
  (တစ်လုံး) from committed text — and the remaining segment is
  adopted back into composing, so continuing to type always
  produces correct Unicode order. Cursor moves / edits by the app
  are detected by comparing against the real editor text before
  the cursor; stale tokens are dropped and resynced, never
  appended to.
- Space / ၊ / ။ / Enter / emoji / language switch flushes the
  pending syllable first, in correct Unicode order.

## Changelog

### 2026-12-13 fix (ကလေး — သဝေထိုး အသံထွက်မှားကပ်တာ)
- **ကလေး ရိုက်ရင် ကေလး ဖြစ်နေတာ ပြင်**: က + ေ + လ + း
  လို စာရေးနည်းအတိုင်း ရိုက်ရင် သဝေထိုး (ေ) က ရှေ့က အသံထွက်မရှိ
  သေးတဲ့ က ဆီ ကပ်သွားပြီး ကေလး ဖြစ်နေတာ။ အခု ဗျည်းတစ်ခုတည်း
  ရှိသေးတဲ့နောက် ေ ရိုက်ပြီး နောက်မှာ ဗျည်းထပ်ရိုက်ရင် ေ က
  နောက်ဗျည်းရဲ့ အသံထွက်အသစ် ဖြစ်တယ် —
  က + ေ + လ + း = **ကလေး**၊ အ + ေ + မ = **အမေ**၊
  အ + ေ + ဖ = **အဖေ**၊ က + ေ + လ = **ကလေ**။
- နောက်ကီး း/့ လို အသံ၊ သရဖြစ်ရင်၊ ဒါမှမဟုတ် အဲ့ဒီမှာပဲ
  ဆုံးရင် ေ က ရှေ့ဗျည်းမှာပဲ နေတယ် — က + ေ + း = **ကေး**၊
  က + ေ = **ကေ**။ နောက်ဗျည်းက အသတ် (်) ပါရင် အသံထွက်အသစ်
  မဟုတ်ဘဲ အသတ်ဗျည်းဖြစ်လို့ က + ေ + င + ် = **ကေင်** အတိုင်း
  ေ က က မှာပဲ နေတယ်။ ေ ပါပြီးသား အသံထွက်က ေ ကို
  မလွှတ်ဘူး — ေ + မ + ေ + မ = **မေမေ** အရင်အတိုင်း။
- ကလေး ကို း ဖျက်ပြီး း ပြန်ရိုက်တာ (composing ရော၊
  flush ပြီးသားကို ပြန်ယူပြီးရော) မှန်အောင် စမ်းထားတယ်။
  သိမ်းပြီးသား မေမေ ကို ပြန်ယူ (adopt) တဲ့အခါ စာသား
  မပြောင်းဘဲ ဆက်ရိုက်လို့ရအောင်လည်း ပြင်ထားတယ်။
- Tests: အရင် 97 ခု + ကလေး regression 18 ခု =
  **115/115 PASS** (kotlinc standalone)။ Main Kotlin
  android-35 `android.jar` နဲ့ compile သန့် (အရင် vibrator
  deprecation warning တစ်ခုပဲ)။ ဖုန်းအစစ်မှာ မစမ်းရသေးပါ —
  ဖုန်းမှာ က+ေ+လ+း၊ အ+ေ+မ၊ က+ေ+း ရိုက်ကြည့်ပါ။

### 2026-12-12 fifth fix (Gboard ပုံစံနီးပါး)
- **Themes အရောင်ရင့်တာ ပြင်**: အရင် Dark Navy / Blue / Purple
  အရောင်ရင့်တွေ ဖြုတ်ပြီး Gboard အရောင်ပျော့တွေ ပြောင်းတယ် —
  Light (Gboard, default, အဖြူကီး + မီးခိုးဖျော့နောက်ခံ),
  Dark (အရောင်ပျော့ #202124), Blue Pastel, Purple Pastel။
  အရင် theme ရွေးထားတာတွေကို အနီးဆုံး အရောင်ပျော့ဆီ
  အလိုအလျောက် ပြောင်းပေးတယ်။ ကီးပုံစံ Gboard အတိုင်း
  flat, ထောင့်ဝိုင်းသေး, ကြားကွက်သေး, border ဖျော့ဖျော့။
- **အီမိုဂျီသုံးပြီးရင် စာရိုက်တာ ပြန်ဖော်ရခက်တာ ပြင်**:
  Emoji panel အောက်မှာ Gboard ပုံစံ အောက်ဘားပါတယ် —
  ဘယ်ဘက်အောက်မှာ **⌨ ABC** ခလုတ်ကြီး (တစ်ချက်နှိပ်ရင်
  စာရိုက်ကီးဘုတ် ပြန်ရောက်), အလယ်မှာ Space, ညာဘက်မှာ ⌫။
  အပေါ်မှာ category tab တွေ (🕘 နောက်ဆုံးသုံးထားတာ အရင်)။
  Emoji နှိပ်ရင် ထည့်ပြီး panel မှာပဲ ဆက်နေတယ် (Gboard အတိုင်း)။
  ဖုန်း Back ခလုတ်နှိပ်ရင်လည်း keyboard မပိတ်ဘဲ စာရိုက်တာဆီ
  ပြန်ရောက်တယ်။ Clipboard panel မှာလည်း ⌨ ABC / ⌫ အောက်ဘား
  အတူတူပါတယ်။ Panel အမြင့်က စာရိုက်ကီးဘုတ်နဲ့ အတူတူပဲ
  (နိမ့်/မြင့် မဖြစ်)။
- **မြန်မာ-အင်္ဂလိပ် ပြောင်းရတာ လက်မနဲ့ဝေးတာ ပြင်**:
  🌐 ကို toolbar ကနေ အောက်တန်း spacebar ဘေး လက်မနားကို
  ရွှေ့တယ် — အောက်တန်း Gboard အတိုင်း
  `?123 | ၊ | 🌐 | Space (မြန်မာ/English) | ။ | ↵`။
  Spacebar ကို ဘယ်/ညာ ပွတ်ဆွဲရင်၊ ကြာကြာနှိပ်ရင်လည်း
  language ပြောင်းတယ်။ မြန်မာမှာ ၊ ။ အဓိက၊ , . ကို
  ကြာကြာနှိပ် popup မှာရတယ်။
- Suggestion strip ကို Gboard ပုံစံ စာသားနဲ့ မျဉ်းခွဲပဲ ပြတယ်
  (pill အကွက်တွေ မပါတော့), အမြင့်ပုံသေက အရင်အတိုင်း။
- Tests: အရင် 82 ခု + Gboard logic 15 ခု = **97/97 PASS**
  (spacebar swipe/long-press, theme migration, Back panel,
  bottom-row order)။ Main Kotlin android-35 နဲ့ compile သန့်။

### 2026-12-12 fourth fix (အမြင့် နိမ့်/မြင့် / တစ်လုံးဖျက်ပြီး ဆက်ရေးရင် မှားတာ)
- **အော်တိုစာစီပေးရင် ကီးဘုတ် နိမ့်/မြင့်ဖြစ်တာ ပြင်**: အကြောင်းရင်းက
  suggestion strip အမြင့်က suggestion မရှိရင် 0dp၊ ရှိရင် 42dp
  ဖြစ်နေပြီး စာရိုက်တိုင်း `refresh()` က `requestLayout()` ခေါ်နေလို့
  window တစ်ခုလုံး ခုန်နေတာ။ အခု strip အမြင့် **42dp အမြဲ
  ကြိုထားတယ်** (မရှိရင် ဗလာနေရာအဖြစ် background ပဲ ဆွဲတယ်)၊
  `refresh()` က redraw ပဲလုပ်တယ် (`refreshLayout()` က keyboard
  ပြချိန်နဲ့ size setting ပြောင်းချိန်မှာပဲ)၊ prefs listener ကလည်း
  `key_height` ပြောင်းမှသာ resize လုပ်တယ် (theme/toggle က redraw
  ပဲ)။ Emoji/clipboard panel ကလည်း ၅ တန်း အမြင့်အတိုင်းပဲ
  (clipboard item အမြင့်ကို key row အမြင့်နဲ့ ကိုက်အောင် ညှိထားတယ်)
  — panel ပြောင်းလည်း အမြင့်မခုန်ဘူး။ အမြင့်ပြောင်းနိုင်တာက
  A−/A+ နဲ့ Settings slider ပဲ ရှိတော့တယ်။
- **စာရေးရင်း မှားလို့ဖျက်ရင် တစ်လုံးတည်းဖျက်ပြီး ဆက်ရေးရင်
  မှားကုန်တာ ပြင်**: အကြောင်းရင်းနှစ်ခု — (၁) commit ပြီးသားစာကို
  backspace က grapheme cluster တစ်ခုလုံး (syllable တစ်ခုလုံး)
  ဖျက်နေတာ၊ (၂) composer token က composing အတွင်းပဲရှိပြီး
  flush ပြီးရင် နောက် vowel က segment အသစ်အနေနဲ့ နောက်က
  ကပ်သွားလို့ အစဉ်မှားတာ (ဥပမာ မေင်+ာ=မေင်ာ)။ အခု —
  backspace က **တစ်လုံး (codepoint တစ်ခု)** ပဲ ဖျက်တယ်
  (emoji ဆိုရင် surrogate pair တစ်ခုလုံး = တစ်လုံး)၊ ပြီးရင်
  ကျန်တဲ့ segment ကို editor စာကနေ ပြန်ယူ (adopt) ပြီး composing
  အဖြစ် ထားတယ် — ဒါကြောင့် မောင်−်→မောင+်→မောင်၊
  ပြင်ပေး−း→ပြင်ပေ+း→ပြင်ပေး၊ မေင်+ာ→မောင် အစဉ်မှန် ပြန်ဖြစ်တယ်။
  စာရိုက်တိုင်းလည်း editor ထဲက cursor ရှေ့စာနဲ့ တိုက်စစ်တယ်
  (`isInSync`) — cursor ရွှေ့တာ / app က ပြင်တာရှိရင် token အဟောင်းကို
  ပစ်ပြီး editor စာကနေ resync လုပ်တယ် (`onUpdateSelection` မှာလည်း
  composing region ပျောက်ရင် token ရှင်းတယ်)။ Adopt လုပ်တာက
  re-render လုပ်ရင် မူလစာအတိုင်း အတိအကျ ပြန်ရမှသာ လုပ်တယ်
  (identity check) — စာကို ဘယ်တော့မှ မပျက်စေဘူး။ Space/emoji/
  digit နောက်မှာတော့ adopt မလုပ်ဘူး၊ စာလုံးအသစ် သန့်သန့်စတယ်။
  Suggestion နှိပ်ပြီး / paste လုပ်ပြီး / emoji ဖျက်ပြီး ဆက်ရိုက်တာလည်း
  အတူတူပဲ မှန်တယ်။
- Tests: အရင် 50 ခု + editor-simulation 32 ခု = **82/82 PASS**
  (kotlinc standalone: မောင်/ပြင်ပေး/ကေ backspace+retype composing
  ရော flushed ရော၊ space နောက် backspace ဝင်ဖျက်ပြီး ဆက်ရိုက်၊
  မေင်+ာ reorder exact codepoints၊ cursor-move stale token၊
  suggestion/paste/emoji နောက် ဆက်ရိုက်)။ Main Kotlin sources
  compile clean against android-35 `android.jar` (vibrator
  deprecation warning ပဲ)။ အမြင့်မခုန်တာက code inspection နဲ့
  စစ်ထားတာ — ဖုန်းမှာ တကယ်စမ်းဖို့ လိုသေးတယ်။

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
   KM Keyboard → **Choose** → select it as the current keyboard.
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
│   │   ├── GboardLogic.kt      Spacebar swipe/long-press, theme
│   │   │                       migration, panel Back logic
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
- Emoji panel has categories + recent, but no skin tones / search.
- No glide/swipe typing, no voice typing, no Zawgyi conversion.
- Popup/preview rendering and key sizes should be checked on
  different screen sizes; adjust `rowH` / `dp()` values in
  `KeyboardView.kt` if needed.
