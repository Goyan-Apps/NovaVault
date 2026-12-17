package com.novavault.wallet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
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
        setContent {
            val theme by rootViewModel.themeMode.collectAsStateWithLifecycle()
            val language by rootViewModel.language.collectAsStateWithLifecycle()
            // per-app language via AppCompatDelegate (System / English in v1.0)
            androidx.compose.runtime.LaunchedEffect(language) {
                AppCompatDelegate.setApplicationLocales(
                    when (language) {
                        LanguageOption.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                        LanguageOption.ENGLISH -> LocaleListCompat.forLanguageTags("en")
                    },
                )
            }
            NovaVaultTheme(themeMode = theme) {
                AppRoot(hasWallets = rootViewModel.hasWallets.collectAsStateWithLifecycle().value)
            }
        }
    }
}
