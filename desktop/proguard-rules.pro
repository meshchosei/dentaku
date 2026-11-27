# dentaku Desktop – nur Verkleinern, keine Verschleierung.
-keep class de.ahgh.dentaku.desktop.MainKt { public static void main(java.lang.String[]); }
# Java-Sound-Anbieter werden per ServiceLoader geladen
-keep class javax.sound.** { *; }
-keep class com.sun.media.sound.** { *; }
-dontwarn kotlinx.coroutines.debug.**
-dontwarn org.slf4j.**
# kotlinx-datetime (über Material3, DatePicker) bringt optionale Serialisierer ohne kotlinx-serialization mit
-dontwarn kotlinx.datetime.**
-dontwarn kotlinx.serialization.**
