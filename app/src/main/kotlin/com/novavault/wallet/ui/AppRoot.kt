package com.novavault.wallet.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.novavault.wallet.core.common.navigation.Routes
import com.novavault.wallet.feature.activity.ActivityScreen
import com.novavault.wallet.feature.assets.ui.AssetsScreen
import com.novavault.wallet.feature.assets.ui.detail.AssetDetailScreen
import com.novavault.wallet.feature.assets.ui.receive.ReceiveScreen
import com.novavault.wallet.feature.assets.ui.send.SendScreen
import com.novavault.wallet.feature.balancestudio.BalanceStudioScreen
import com.novavault.wallet.feature.home.HomeScreen
import com.novavault.wallet.feature.iconstudio.IconStudioScreen
import com.novavault.wallet.feature.markets.discover.DiscoverScreen
import com.novavault.wallet.feature.markets.swap.SwapScreen
import com.novavault.wallet.feature.settings.SettingsScreen
import com.novavault.wallet.feature.settings.info.AboutScreen
import com.novavault.wallet.feature.settings.info.SecurityInfoScreen
import com.novavault.wallet.feature.settings.network.NetworkSettingsScreen
import com.novavault.wallet.feature.wallet.ui.WelcomeScreen
import com.novavault.wallet.feature.wallet.ui.backup.BackupEducationScreen
import com.novavault.wallet.feature.wallet.ui.create.CreateWalletScreen
import com.novavault.wallet.feature.wallet.ui.importhand.ImportWalletScreen
import com.novavault.wallet.feature.wallet.ui.wallets.WalletsScreen

data class BottomDestination(
    val route: String,
    val labelRes: Int,
    val iconRes: Int,
)

val BOTTOM_DESTINATIONS: List<BottomDestination> = listOf(
    BottomDestination(Routes.HOME, com.novavault.wallet.feature.home.R.string.app_name_home, com.novavault.wallet.core.ui.R.drawable.ic_home),
    BottomDestination(Routes.DISCOVER, com.novavault.wallet.feature.markets.R.string.discover_title, com.novavault.wallet.core.ui.R.drawable.ic_compass),
    BottomDestination(Routes.SWAP, com.novavault.wallet.feature.markets.R.string.swap_title, com.novavault.wallet.core.ui.R.drawable.ic_swap),
    BottomDestination(Routes.ACTIVITY, com.novavault.wallet.feature.activity.R.string.activity_title, com.novavault.wallet.core.ui.R.drawable.ic_pulse),
    BottomDestination(Routes.SETTINGS, com.novavault.wallet.feature.settings.R.string.settings_title, com.novavault.wallet.core.ui.R.drawable.ic_gear),
)

@Composable
fun AppRoot(hasWallets: Boolean) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (!hasWallets) {
            val navController = rememberNavController()
            OnboardingNavHost(navController)
        } else {
            MainNavHost()
        }
    }
}

@Composable
private fun OnboardingNavHost(navController: NavHostController) {
    // Onboarding has no bottom bar; content simply respects the status bar once.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.ONBOARDING,
            enterTransition = { androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInHorizontally { it / 8 } },
            exitTransition = { androidx.compose.animation.fadeOut() },
            popEnterTransition = { androidx.compose.animation.fadeIn() },
            popExitTransition = { androidx.compose.animation.fadeOut() },
        ) {
            composable(Routes.ONBOARDING) {
                WelcomeScreen(
                    onCreateWallet = { navController.navigate(Routes.ONBOARDING_CREATE) },
                    onImportWallet = { navController.navigate(Routes.ONBOARDING_IMPORT) },
                )
            }
            composable(Routes.ONBOARDING_CREATE) {
                CreateWalletScreen(
                    onBack = { navController.popBackStack() },
                    onDone = { navController.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } } },
                )
            }
            composable(Routes.ONBOARDING_IMPORT) {
                ImportWalletScreen(
                    onBack = { navController.popBackStack() },
                    onDone = { navController.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } } },
                )
            }
        }
    }
}

@Composable
private fun MainNavHost() {
    val navController = rememberNavController()

    // Scaffold owns the bottom inset accounting once: content never hides behind
    // the bottom bar, and the bar never double-pads the navigation gesture area.
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NovaBottomBar(
                currentRoute = currentRoute(navController),
                onSelect = { route ->
                    navController.navigate(route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInHorizontally { it / 10 } },
            exitTransition = { androidx.compose.animation.fadeOut() },
            popEnterTransition = { androidx.compose.animation.fadeIn() },
            popExitTransition = { androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutHorizontally { it / 10 } },
        ) {
            // ---------- bottom tabs ----------
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenAsset = { navController.navigate(Routes.assetDetail(it)) },
                    onOpenReceive = { navController.navigate(Routes.receive(it)) },
                    onOpenSend = { navController.navigate(Routes.send(it)) },
                    onOpenAssets = { navController.navigate(Routes.ASSETS_LIST) },
                    onOpenActivity = { navController.navigate(Routes.ACTIVITY) },
                    onOpenBalanceStudio = { navController.navigate(Routes.BALANCE_STUDIO) },
                )
            }
            composable(Routes.DISCOVER) { DiscoverScreen() }
            composable(Routes.SWAP) { SwapScreen() }
            composable(Routes.ACTIVITY) { ActivityScreen() }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onOpenWallets = { navController.navigate(Routes.WALLET_MANAGEMENT) },
                    onOpenNetwork = { navController.navigate(Routes.NETWORK_SETTINGS) },
                    onOpenSecurity = { navController.navigate(Routes.SECURITY_INFO) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onOpenBalanceStudio = { navController.navigate(Routes.BALANCE_STUDIO) },
                    onOpenIconStudio = { navController.navigate(Routes.ICON_STUDIO) },
                )
            }

            // ---------- assets ----------
            composable(Routes.ASSETS_LIST) {
                AssetsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAsset = { navController.navigate(Routes.assetDetail(it)) },
                )
            }
            composable(
                Routes.ASSET_DETAIL,
                arguments = listOf(navArgument("assetId") { type = NavType.StringType }),
            ) {
                AssetDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenReceive = { navController.navigate(Routes.receive(it)) },
                    onOpenSend = { navController.navigate(Routes.send(it)) },
                )
            }
            composable(
                Routes.RECEIVE,
                arguments = listOf(navArgument("assetId") { type = NavType.StringType }),
            ) {
                ReceiveScreen(onBack = { navController.popBackStack() })
            }
            composable(
                Routes.SEND,
                arguments = listOf(navArgument("assetId") { type = NavType.StringType }),
            ) {
                SendScreen(onBack = { navController.popBackStack() })
            }

            // ---------- wallet management ----------
            composable(Routes.WALLET_MANAGEMENT) {
                WalletsScreen(
                    onBack = { navController.popBackStack() },
                    onCreateWallet = { navController.navigate(Routes.ONBOARDING_CREATE) },
                    onOpenBackup = { navController.navigate(Routes.BACKUP_EDUCATION) },
                )
            }
            composable(Routes.BACKUP_EDUCATION) {
                BackupEducationScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ONBOARDING_CREATE) {
                CreateWalletScreen(
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() },
                )
            }
            composable(Routes.NETWORK_SETTINGS) {
                NetworkSettingsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SECURITY_INFO) {
                SecurityInfoScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ABOUT) {
                AboutScreen(onBack = { navController.popBackStack() })
            }

            // ---------- studios ----------
            composable(Routes.BALANCE_STUDIO) {
                BalanceStudioScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ICON_STUDIO) {
                IconStudioScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun currentRoute(navController: NavHostController): String? {
    val entry by navController.currentBackStackEntryAsState()
    return entry?.destination?.route
}

/**
 * Five destinations with equal weights - correctly aligned on every screen
 * width, no fixed-width overflow, per-item selection indicator that cannot
 * drift, and one navigationBarsPadding applied here only.
 */
@Composable
internal fun NovaBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val itemShape = RoundedCornerShape(16.dp)
    val barShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(barShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BOTTOM_DESTINATIONS.forEach { destination ->
                val selected = destination.route == currentRoute
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    label = "iconScale",
                )
                // padding BEFORE clip/background shrinks the selection pill to
                // hug the content instead of filling the whole bar height.
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .padding(vertical = 7.dp)
                        .clip(itemShape)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                androidx.compose.ui.graphics.Color.Transparent
                            },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(destination.route)
                        }
                        .padding(horizontal = 2.dp),
                ) {
                    Icon(
                        painterResource(destination.iconRes),
                        contentDescription = stringResource(destination.labelRes),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                    )
                    Text(
                        text = stringResource(destination.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
