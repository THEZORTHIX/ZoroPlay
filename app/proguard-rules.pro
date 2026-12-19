-keep class kotlinx.serialization.** { *; }
-keep class com.zoroplay.innertube.models.** { *; }
-keep class com.zoroplay.app.data.lyrics.** { *; }
-keep class com.zoroplay.app.data.listen.** { *; }

# NewPipeExtractor / Rhino
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
