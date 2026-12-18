package com.novavault.wallet

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novavault.wallet.core.common.settings.LanguageOption
import com.novavault.wallet.core.common.settings.ThemeMode
import com.novavault.wallet.core.ui.theme.NovaVaultTheme
import com.novavault.wallet.ui.AppRoot
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val rootViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentCompat()
    }

    private fun setContentCompat() {
        setContent {
            val theme by rootViewModel.themeMode.collectAsStateWithLifecycle()
            val language by rootViewModel.language.collectAsStateWithLifecycle()

            // per-app language via AppCompatDelegate (System / English)
            LaunchedEffect(language) {
                AppCompatDelegate.setApplicationLocales(
                    when (language) {
                        LanguageOption.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                        LanguageOption.ENGLISH -> LocaleListCompat.forLanguageTags("en")
                    },
                )
            }

            val dark = when (theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Status bar icon contrast follows the APP theme (not just the system
            // theme) so forced Light/Dark keep readable status bar icons. One
            // edge-to-edge application per theme change - no double padding.
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                )
            }

            NovaVaultTheme(themeMode = theme) {
                AppRoot(hasWallets = rootViewModel.hasWallets.collectAsStateWithLifecycle().value)
            }
        }
    }
}
