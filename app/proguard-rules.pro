-keep class kotlinx.serialization.** { *; }
-keep class com.zoroplay.innertube.models.** { *; }
-keep class com.zoroplay.app.data.lyrics.** { *; }
-keep class com.zoroplay.app.data.listen.** { *; }
-keep class com.zoroplay.app.data.db.** { *; }

# NewPipeExtractor / Rhino
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-keep class org.schabi.newpipe.extractor.** { *; }
-dontwarn org.mozilla.javascript.tools.**
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
-dontwarn javax.annotation.**
-dontwarn org.slf4j.**
