# NovaVault release rules
-dontwarn org.bouncycastle.**
-keep class org.bouncycastle.crypto.** { *; }

# kotlinx.serialization
-keepclassmembers class com.novavault.wallet.core.network.dto.** { *; }
-keepclassmembers class com.novavault.wallet.core.network.model.** { *; }

# Retrofit/OkHttp
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
