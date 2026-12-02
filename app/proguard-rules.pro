# ReceiptGuard release rules.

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

# Room keeps what it needs through its own rules.
# Hilt keeps generated code through its own consumer rules.

# ML Kit
-keep class com.google.mlkit.** { *; }
