# AYZAL ProGuard rules for code shrinking and optimization

# Keep application class
-keep class com.ayzal.app.** { *; }

# Keep Compose annotations
-keep class androidx.compose.runtime.** { *; }
-keep class androidx.compose.ui.** { *; }
-keep class androidx.compose.material3.** { *; }

# Keep Media3 classes
-keep class androidx.media3.** { *; }

# Keep Room entities and DAOs
-keep class com.ayzal.database.** { *; }
-keep class androidx.room.** { *; }

# Keep DataStore
-keep class androidx.datastore.** { *; }

# Keep provider adapters
-keep class com.ayzal.provider.** { *; }

# Keep sync classes
-keep class com.ayzal.sync.** { *; }

# Keep auth classes
-keep class com.ayzal.auth.** { *; }

# Keep QR code classes
-keep class com.ayzal.qrcode.** { *; }

# Keep catalog classes
-keep class com.ayzal.catalog.** { *; }

# Keep feature classes
-keep class com.ayzal.feature.** { *; }

# Keep models
-keep class com.ayzal.core.model.** { *; }

# Retrofit
-keep class retrofit2.** { *; }
-keepattributes Signature
-keepattributes Exceptions
-keep class com.squareup.moshi.** { *; }

# OkHttp
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Google Play Services Auth
-keep class com.google.android.gms.auth.** { *; }

# ZXing QR code
-keep class com.google.zxing.** { *; }
-keep class com.journeyapps.** { *; }

# Remove logging in release builds
-assumenosideeffects class android.util.Log {
    int v(java.lang.String, java.lang.String);
    int d(java.lang.String, java.lang.String);
    int i(java.lang.String, java.lang.String);
    int w(java.lang.String, java.lang.String);
    int e(java.lang.String, java.lang.String);
}

# Remove unused resources
-allowaccessmodification
-dontobfuscate
-dontwarn androidx.core.app.ComponentDialog
-dontwarn androidx.core.graphics.drawable.**$Api24Impl
-dontwarn androidx.core.provider.**$Api24Impl
-dontwarn androidx.core.content.pm.ShortcutInfoCompat**
-dontwarn androidx.core.widget.ContentLoadingProgressBar**