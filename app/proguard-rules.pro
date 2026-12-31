# Koki release rules. Release builds are currently not minified; these rules
# are kept so minification can be enabled later safely.
-keep class com.koki.data.local.** { *; }
-keep class com.koki.widget.** { *; }
-keep class com.koki.service.** { *; }
