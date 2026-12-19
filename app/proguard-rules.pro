# Keep Room SQLite entities, math models, online sync models, and Plaid Link JS bridge intact under R8
-keepattributes *Annotation*
-keepattributes JavascriptInterface
-keep class com.geist.homekey.data.** { *; }
-keep class com.geist.homekey.domain.** { *; }
-keep class com.geist.homekey.network.** { *; }
-keep class com.geist.homekey.ui.components.PlaidJsBridge { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
