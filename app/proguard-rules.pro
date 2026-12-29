# Strip verbose and debug logging calls in release builds while preserving info/warn/error logs.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
