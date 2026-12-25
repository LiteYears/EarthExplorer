# Preserve annotations, generic signatures, and readable line numbers
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# AndroidX DataStore + Protobuf (prevents R8 reflection/field crashes)
-keep class androidx.datastore.preferences.protobuf.** { *; }
-keep class androidx.datastore.preferences.PreferencesProto$** { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
    <methods>;
}
-keep class androidx.datastore.core.** { *; }
-keep class androidx.datastore.preferences.core.** { *; }

# Navigation Compose
-keep class * extends androidx.navigation.Navigator { *; }
-keep class androidx.navigation.compose.** { *; }

# SplashScreen & AndroidX Startup
-keep class androidx.core.splashscreen.** { *; }
-keep class * extends androidx.startup.Initializer { *; }

# Coroutines main dispatcher
-keep class kotlinx.coroutines.android.** { *; }

# Preserve WebView client callbacks
-keepclassmembers class android.webkit.WebViewClient { *; }
-keepclassmembers class android.webkit.WebChromeClient { *; }

# Keep ViewModels, CrashActivity, and models safely
-keep public class com.earthexplorer.app.EarthExplorerApp { *; }
-keep public class com.earthexplorer.app.MainActivity { *; }
-keep public class com.earthexplorer.app.CrashActivity { *; }
-keep public class com.earthexplorer.app.EarthViewModelFactory { *; }
-keep public class com.earthexplorer.app.presentation.explore.ExploreViewModel { *; }
-keep public class com.earthexplorer.app.favorites.FavoritesViewModel { *; }
-keep public class com.earthexplorer.app.history.HistoryViewModel { *; }
-keep public class com.earthexplorer.app.settings.SettingsViewModel { *; }
-keep public class com.earthexplorer.app.domain.model.** { *; }
-keep class com.earthexplorer.app.storage.SecureKeyStore { *; }
-keep class com.earthexplorer.app.storage.BackupCodec { *; }

# Suppress optional transitive warnings
-dontwarn org.slf4j.**
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.Unsafe
