# Project-specific R8 rules.
#
# R8 full mode (the AGP default) plus the consumer rules that Retrofit,
# kotlinx.serialization, Compose, Room, Hilt and Navigation ship already cover every
# reflective requirement in this app. There are deliberately NO blanket
# "-keep class <library>.** { *; }" rules here: keeping whole libraries in place stops
# R8 shrinking, optimising and obfuscating them, which is exactly what dragged the
# Play Console "DEX code optimisation" score down to ~17%.

# Keep readable stack traces; the uploaded mapping file deobfuscates them for crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ---- OkHttp ----
# Optional TLS providers that are referenced but not bundled on Android.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
