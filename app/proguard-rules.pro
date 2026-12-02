# ReceiptGuard release rules.

# Room generates code that reads entity fields and enum constants by reflection.
-keep @androidx.room.Entity class * { *; }
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Kotlin serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.receiptguard.**$$serializer { *; }
-keepclassmembers class com.receiptguard.** {
    *** Companion;
}
-keepclasseswithmembers class com.receiptguard.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Hilt keeps generated code through its own consumer rules.
# Google Play Billing keeps its own callback interfaces.

# ML Kit
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text** { *; }
-dontwarn com.google.mlkit.**

