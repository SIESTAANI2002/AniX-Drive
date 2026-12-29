# Keep NextLib FFmpeg JNI decoders and Media3 extension classes
-keep class io.github.anilbeesetti.nextlib.** { *; }
-dontwarn io.github.anilbeesetti.nextlib.**

# Keep Retrofit & Moshi models / generated adapters / reflection fallback
-keep class com.animesh.anix.drive.data.remote.model.** { *; }
-keep class com.animesh.anix.drive.data.download.**JsonAdapter { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * extends com.squareup.moshi.JsonAdapter {
    public <init>(...);
}
-keepnames class com.animesh.anix.drive.data.remote.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Keep Serializable playlist/intent models
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
-keep class com.animesh.anix.drive.ui.player.VideoPlaylistEntry { *; }
-keep class com.animesh.anix.drive.ui.player.VideoLaunchOrigin { *; }

# Keep WorkManager CoroutineWorkers
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Preserve line numbers for readable crash diagnostics without inflating DEX
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep WebView @JavascriptInterface callbacks for AniX CAD, AniX Excel, and AniX Doc
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.animesh.anix.drive.ui.viewer.DwgJsBridge { *; }
-keep class com.animesh.anix.drive.ui.viewer.OfflineAssetWebViewHelper { *; }
-keep class com.mjrfusion.docxion.** { *; }

# Keep UniFFI Kotlin bindings and JNA native bridge for libartefact.so
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class com.chethan616.clearpdf.core.** { *; }
-dontwarn java.awt.**
