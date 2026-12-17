# BouncyCastle lightweight API is used directly (no JCE provider reflection).
-keep class org.bouncycastle.crypto.** { *; }
-dontwarn org.bouncycastle.**
