# Add project specific ProGuard rules here.
-keep class com.sun.mail.** { *; }
-keep class javax.mail.** { *; }
-keep class javax.activation.** { *; }
-dontwarn java.awt.**
-dontwarn javax.security.**
-dontwarn java.beans.**

# Room entities
-keep class com.smartgrocery.ledger.data.local.entity.** { *; }
-keep class com.smartgrocery.ledger.data.local.model.** { *; }
