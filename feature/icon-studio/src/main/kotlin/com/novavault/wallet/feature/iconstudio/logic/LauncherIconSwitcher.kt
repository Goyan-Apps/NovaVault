package com.novavault.wallet.feature.iconstudio.logic

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.novavault.wallet.feature.iconstudio.logic.IconAliasRegistry
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Switches the visible launcher icon by enabling the alias for the chosen
 * option and disabling every other alias plus the base activity. Uses
 * COMPONENT_ENABLED_STATE so no app restart icon flash occurs.
 */
@Singleton
class LauncherIconSwitcher @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun apply(key: String): Boolean {
        val target = IconAliasRegistry.optionFor(key) ?: return false
        val pm = context.packageManager
        return try {
            // enable target first so the launcher always has an icon
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, context.packageName + target.componentName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            IconAliasRegistry.options
                .filter { it.componentName != target.componentName }
                .forEach { other ->
                    pm.setComponentEnabledSetting(
                        ComponentName(context.packageName, context.packageName + other.componentName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            true
        } catch (t: Throwable) {
            false
        }
    }

    fun restoreDefault(): Boolean = apply(IconAliasRegistry.DEFAULT_KEY)
}
