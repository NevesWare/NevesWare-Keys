-ignorewarnings
-dontwarn
-dontnote
# Mantém a ponte JavaScript <-> Android
-keepclassmembers class com.flowlabs.rsstockz.WebBridge {
    @android.webkit.JavascriptInterface <methods>;
}
