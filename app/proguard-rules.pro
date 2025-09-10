# Add project specific ProGuard rules here.

# Keep line numbers for debugging
-keepattributes SourceFile,LineNumberTable

# Keep the BuildConfig
-keep class com.best.deskclock.BuildConfig { *; }

# Keep all custom Timer and Alarm classes
-keep class com.best.deskclock.data.** { *; }
-keep class com.best.deskclock.timer.** { *; }
-keep class com.best.deskclock.alarms.** { *; }

# Keep voice recording related classes
-keep class com.best.deskclock.timer.VoiceRecorder { *; }
-keep class com.best.deskclock.timer.AudioNormalizer { *; }
-keep class com.best.deskclock.timer.TimerRecordingStorage { *; }
-keep class com.best.deskclock.alarms.AlarmRecordingStorage { *; }

# Keep Fragments
-keep class * extends androidx.fragment.app.Fragment { *; }

# Keep View constructors for XML inflation
-keepclassmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Keep Parcelable implementations
-keepclassmembers class * implements android.os.Parcelable {
    static ** CREATOR;
}

# ExoPlayer
-keep class com.google.android.exoplayer2.** { *; }
-dontwarn com.google.android.exoplayer2.**

# Material Components
-keep class com.google.android.material.** { *; }

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}