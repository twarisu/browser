# ---- TW BROWSER ----
# JNI: TwNativeCore.nativeXxx symbols are resolved by name from C++.
-keepclasseswithmembernames,includedescriptorclasses class * { native <methods>; }
-keep class com.tw.browser.engine.TwNativeCore { *; }
-keep class com.tw.browser.engine.TwEngineBridge { *; }

# WebView JS bridges
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions, JavascriptInterface

# kotlinx.serialization models persisted to DataStore
-keep class com.tw.browser.data.** { *; }
-keepclassmembers class com.tw.browser.data.** { *** Companion; }
-keep,includedescriptorclasses class com.tw.browser.data.**$$serializer { *; }
-dontwarn kotlinx.serialization.**

# Keep enum names used by name in settings JSON
-keepclassmembers enum * { *; }
