# Retain annotations & signature attributes required for kotlinx.serialization metadata
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep kotlinx.serialization fields and Companion serializer methods for reflective lookup
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class *$Companion {
    public kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# WorkManager & Room database implementations for reflective instantiation
-keep class androidx.work.impl.WorkDatabase_Impl {
    public <init>();
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}