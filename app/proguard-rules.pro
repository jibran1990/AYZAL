# AYZAL release builds currently ship without code shrinking (isMinifyEnabled = false).
# These rules are kept so shrinking can be enabled later without losing CloudStream extension
# entry points, which are loaded reflectively from installed .cs3 files.

-keep class com.lagradost.cloudstream3.** { *; }
-keep class com.lagradost.api.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn com.lagradost.**
-dontwarn org.jsoup.**
-dontwarn com.fasterxml.jackson.**
