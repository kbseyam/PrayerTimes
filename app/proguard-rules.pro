# ==============================================================================
# Application ProGuard & R8 Optimization Rules
# ==============================================================================
# Note: Dependencies like kotlinx.serialization, WorkManager, Room, Hilt, and
# Jetpack Compose supply embedded consumer rules that R8 processes automatically.
# ==============================================================================

# Preserve line numbers and source file names in obfuscated stack traces for logcat/crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve zero-argument constructors on Glance ActionCallback implementations for RunCallbackAction
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
