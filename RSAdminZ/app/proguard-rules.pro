-ignorewarnings
-dontwarn
-dontnote
# Mantém a ponte JavaScript <-> Android
-keepclassmembers class com.flowlabs.rsadminz.WebBridge {
    @android.webkit.JavascriptInterface <methods>;
}
