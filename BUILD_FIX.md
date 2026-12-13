# KM Keyboard build error ပြင်နည်း (2026-12-13 စစ်ပြီး)

## Error အကြောင်းရင်း
GitHub Actions log (2026-12-12 screenshot) —
`:app:processDebugResources` မှာ resource linking ကျတယ်:
- `style/Theme.MaterialComponents.DayNight.NoActionBar` မတွေ့
- `attr/colorPrimary`, `colorPrimaryVariant`, `colorOnPrimary`, `colorSecondary` မတွေ့

အဓိပ္ပာယ်က GitHub ပေါ်က `themes.xml` က Material Components theme သုံးထားပေမယ့်
`app/build.gradle` dependencies မှာ Material library မပါလို့ပါ။ Code error မဟုတ်ဘူး၊
dependency တစ်ကြောင်း လိုနေတာပါ။

မှတ်ချက်: ဒီ local copy (`~/workspace/myanmar-keyboard/`) ရဲ့ themes.xml ကတော့
`android:Theme.Material.NoActionBar` သုံးထားလို့ Material မလိုဘူး — GitHub ပေါ်က
version နဲ့ local version ကွာနေတယ်။

## ပြင်နည်း (နှစ်မျိုးထဲက တစ်မျိုး)

### နည်း ၁ — dependency ထည့်တာ (အလွယ်ဆုံး၊ theme အတိုင်းထား)
`app/build.gradle` ရဲ့ dependencies ထဲ ဒီတစ်ကြောင်း ထည့်ပါ:

```gradle
dependencies {
    implementation 'androidx.core:core-ktx:1.13.1'
    implementation 'com.google.android.material:material:1.12.0'
}
```

compileSdk 35 / AGP 8.5.2 နဲ့ ကိုက်တယ် (material 1.12.0 က compileSdk 34+ လိုတယ်)။

### နည်း ၂ — theme ကို android: ပြန်ပြောင်းတာ (dependency မလို)
`app/src/main/res/values/themes.xml` မှာ parent ကို
`android:Theme.Material.NoActionBar` ပြောင်းပြီး `colorPrimary` စတဲ့ item တွေကို
`android:colorAccent` စသဖြင့် `android:` prefix တပ်ပါ။ Local copy က ဒီပုံစံပါ။

## ပြင်ပြီးရင်
GitHub repo `myatmoek/myanmarctrlkeyboard` မှာ commit ပြီးရင် Actions ကို
Re-run လုပ်ပါ။ နောက် error ထပ်ပေါ်ရင် log screenshot ပို့ပါ — တစ်ဆင့်ချင်း လိုက်ပြင်မယ်။
