# Keep Kotlinx Serialization & Navigation 3 @Serializable NavKeys
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.chesscub.app.**$$serializer { *; }
-keepclassmembers class com.chesscub.app.** {
    *** Companion;
}
