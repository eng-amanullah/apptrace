# AppTrace Consumer ProGuard / R8 Rules
# Automatically packaged into host apps when building debug variants.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Device Studio plugins & reflection-discovered entry points
-keep class com.apptrace.** implements com.apptrace.feature.inspector.devtools.DeviceStudioPlugin { *; }
-keep class com.apptrace.leaks.utils.LeakWatcher { *; }
-keep class com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker { *; }
-keep class com.apptrace.data.bestpractices.AppTraceBestPracticesAnalyzer { *; }
-keep class com.apptrace.domain.model.** { *; }
-keep class com.apptrace.domain.bestpractices.** { *; }
