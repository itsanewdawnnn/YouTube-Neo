# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /usr/local/google/home/cartland/android-sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Add any project specific keep options here:

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Begin Enable minification

#-ignorewarnings
-dontobfuscate

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature
-keepattributes *Annotation*
#-keepattributes InnerClasses

#-keep public class com.youtubeneo.youtubeapi.** { *; }
#-keep class okhttp3.**{*;}
#-keep interface okhttp3.** { *; }

-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn com.jayway.jsonpath.**
-dontwarn retrofit2.**
-dontwarn org.slf4j.**
# R8 missing-class note from dnsjava on Android (JDK-only SPI classes, absent on device).
-dontwarn sun.net.spi.nameservice.NameService
-dontwarn sun.net.spi.nameservice.NameServiceDescriptor
-dontwarn com.sun.jna.**
-dontwarn javax.naming.**
-dontwarn lombok.**

# E-28: J2V8 native library loads V8Inspector and other classes by name from JNI; R8 must not
# remove them. Keep native entry points too (checked by the minified release smoke test).
-keep class com.eclipsesource.v8.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# Shorts temporary cache public API is exercised by the minified release instrumentation smoke
# test (replay + eviction); keep the methods from being inlined away by R8.
-keep class com.youtubeneo.app.common.exoplayer.cache.ShortsMediaCache {
    public <methods>;
}

# Retrofit converters fill response models by reflection, not by code R8 can see:
# JsonPathTypeAdapter sets @JsonPath fields and looks up the public no-arg constructor; Gson reads
# and writes the fields of @WithGson models. Keep the model classes themselves (not only their
# members), otherwise R8 removes uninstantiated model classes such as BrowseResultTV and the
# solver output, and release builds fail to parse responses. -dontobfuscate keeps field names.
-keep class com.youtubeneo.youtubeapi.**,
            com.youtubeneo.googlecommon.**,
            com.youtubeneo.googleapi.** {
    <fields>;
    public <init>();
}

-keep enum com.youtubeneo.sharedutils.querystringparser.UrlEncodedQueryStringBase$Separator {
    *;
}

# protobuf-javalite messages (ExoPlayer SABR streaming) read/write their generated fields by
# reflection (e.g. "Field hl_ ... not found"). Keep protobuf internals and every generated field,
# otherwise playback fails to load any video format in release builds.
-keep class com.google.protobuf.** { *; }
-keep class com.google.android.exoplayer2.source.sabr.protos.** { *; }
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
    <methods>;
}

-keepclassmembers class com.google.android.exoplayer2.source.dash.manifest.Period {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.source.dash.manifest.Representation$MultiSegmentRepresentation {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.source.dash.manifest.SegmentBase {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.source.dash.manifest.SegmentBase$MultiSegmentBase {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.source.dash.manifest.SegmentBase$SegmentList {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.source.dash.manifest.SegmentBase$SegmentTimelineElement {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.source.dash.manifest.DashManifest {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.source.dash.manifest.RangedUri {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.source.chunk.ContainerMediaChunk {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.audio.MediaCodecAudioRenderer {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.audio.DefaultAudioSink {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.audio.AudioTrackPositionTracker {
    <fields>;
}
-keepclassmembers class com.google.android.exoplayer2.audio.AudioTimestampPoller {
    <fields>;
}

# End Enable minification
