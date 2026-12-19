# Keep Room SQLite entities, math models, and online sync models intact under R8
-keepattributes *Annotation*
-keep class com.geist.homekey.data.** { *; }
-keep class com.geist.homekey.domain.** { *; }
-keep class com.geist.homekey.network.** { *; }
