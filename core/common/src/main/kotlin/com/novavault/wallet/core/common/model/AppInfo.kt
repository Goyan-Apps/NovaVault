package com.novavault.wallet.core.common.model

/** Injected from the app module so feature modules can display version information. */
data class AppInfo(
    val versionName: String,
    val buildType: String,
    val brandName: String = "NovaVault",
)
