# ============================================
# NoteTakingApp ProGuard Rules for Release
# ============================================

# Keep annotation attributes
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep Room database entities and DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <methods>;
    @androidx.room.* <fields>;
}
-dontwarn androidx.room.paging.**

# Keep Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Keep Gson models
-keep class com.example.notetakingapp.data.model.** { *; }
-keepclassmembers class com.example.notetakingapp.data.model.** { *; }

# Keep Google Drive API classes
-keep class com.google.api.services.drive.** { *; }
-keep class com.google.api.client.googleapis.** { *; }
-dontwarn com.google.api.services.drive.**
-dontwarn com.google.api.client.googleapis.**

# Keep OkHttp and Retrofit
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

-keep class retrofit2.** { *; }
-dontwarn retrofit2.**

# Keep ML Kit
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# Keep Markwon
-keep class io.noties.markwon.** { *; }
-dontwarn io.noties.markwon.**

# Keep Coil image loader
-keep class coil.** { *; }
-dontwarn coil.**

# Keep iText7 for PDF generation
-keep class com.itextpdf.** { *; }
-dontwarn com.itextpdf.**

# Keep MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }
-dontwarn com.github.mikephil.charting.**

# Keep Sora Editor
-keep class io.github.Rosemoe.sora_editor.** { *; }
-dontwarn io.github.Rosemoe.sora_editor.**

# Keep Biometric authentication
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# Keep DataStore
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# Keep WorkManager
-keep class androidx.work.** { *; }
-dontwarn androidx.work.**

# Keep Jetpack Compose
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Keep Material Design 3
-keep class com.google.android.material.** { *; }

# Keep ViewBinding generated classes
-keep class com.example.notetakingapp.databinding.** { *; }

# Keep Activities
-keep class com.example.notetakingapp.**Activity { *; }
-keep class com.example.notetakingapp.BaseActivity { *; }

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Optimize code
-optimizations !code/simplification/arithmetic,!code/allocation/variable
-optimizationpasses 5
-allowaccessmodification

# Keep enum classes
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Parcelable implementations
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# Keep Serializable classes
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep javax.naming classes for HTTP SSL hostname verification
-dontwarn javax.naming.**
-dontwarn org.ietf.jgss.**
-dontwarn org.slf4j.impl.StaticLoggerBinder

# Keep Apache HTTP client classes
-keep class org.apache.http.** { *; }
-dontwarn org.apache.http.**

# Keep SLF4J
-dontwarn org.slf4j.**
-keep class org.slf4j.** { *; }
