package com.novavault.wallet.feature.iconstudio.logic

/**
 * Launcher icon variants. Each non-default option maps to a distinct
 * activity-alias declared in the app manifest; switching enables that alias
 * and disables the rest. Artwork is original NovaVault art except Trust
 * Shield, which uses the emblem supplied by the app owner.
 */
data class IconOption(
    val key: String,
    val label: String,
    val description: String,
    val componentName: String,
    val previewBg: Long,
    val previewAccent: Long,
    val previewFgResName: String,
)

object IconAliasRegistry {

    val DEFAULT_KEY = "default"

    val options: List<IconOption> = listOf(
        IconOption(
            key = "default",
            label = "Vault Ring",
            description = "Original default icon: deep navy vault ring with keyhole.",
            componentName = ".MainActivity",
            previewBg = 0xFF0A1024,
            previewAccent = 0xFF5B8CFF,
            previewFgResName = "ic_launcher_fg_default",
        ),
        IconOption(
            key = "light",
            label = "Daylight",
            description = "Light background with the navy vault glyph.",
            componentName = ".LauncherLight",
            previewBg = 0xFFF4F7FE,
            previewAccent = 0xFF16305E,
            previewFgResName = "ic_launcher_fg_light",
        ),
        IconOption(
            key = "blue",
            label = "Azure Hex",
            description = "Deep blue hexagon with the N monogram.",
            componentName = ".LauncherBlue",
            previewBg = 0xFF123C8F,
            previewAccent = 0xFF9DC1FF,
            previewFgResName = "ic_launcher_fg_blue",
        ),
        IconOption(
            key = "purple",
            label = "Violet Vault",
            description = "Purple diamond vault emblem.",
            componentName = ".LauncherPurple",
            previewBg = 0xFF4C1D95,
            previewAccent = 0xFFC4B5FD,
            previewFgResName = "ic_launcher_fg_purple",
        ),
        IconOption(
            key = "gold",
            label = "Gilded Key",
            description = "Charcoal background with a gold keyhole emblem.",
            componentName = ".LauncherGold",
            previewBg = 0xFF2A230F,
            previewAccent = 0xFFE8C15A,
            previewFgResName = "ic_launcher_fg_gold",
        ),
        IconOption(
            key = "minimal",
            label = "Minimalist",
            description = "Thin navy outline on white.",
            componentName = ".LauncherMinimal",
            previewBg = 0xFFFFFFFF,
            previewAccent = 0xFF0B1220,
            previewFgResName = "ic_launcher_fg_minimal",
        ),
        IconOption(
            key = "nova_shield",
            label = "Nova Shield (inspired style)",
            description = "Trust-style shield layout rendered with fully original NovaVault artwork.",
            componentName = ".LauncherNovaShield",
            previewBg = 0xFF0E2757,
            previewAccent = 0xFF7DE2D1,
            previewFgResName = "ic_launcher_fg_nova_shield",
        ),
        IconOption(
            key = "onyx",
            label = "Onyx",
            description = "Monochrome geometric N with an emerald spark.",
            componentName = ".LauncherOnyx",
            previewBg = 0xFF101114,
            previewAccent = 0xFF34D399,
            previewFgResName = "ic_launcher_fg_onyx",
        ),
        IconOption(
            key = "trust_shield",
            label = "Trust Shield",
            description = "Blue-green gradient shield emblem supplied by the app owner.",
            componentName = ".LauncherTrust",
            previewBg = 0xFFFFFFFF,
            previewAccent = 0xFF0B62FF,
            previewFgResName = "ic_launcher_fg_trust",
        ),
    )

    val aliases: List<IconOption> = options.filter { it.componentName != ".MainActivity" }

    fun optionFor(key: String): IconOption? = options.firstOrNull { it.key == key }

    fun componentClass(key: String): String? = optionFor(key)?.componentName

    fun isUnique(): Boolean =
        options.map { it.componentName }.toSet().size == options.size &&
            options.map { it.key }.toSet().size == options.size
}
