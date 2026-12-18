package com.novavault.wallet.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.novavault.wallet.feature.settings.PreferencesScreen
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

/**
 * The floating pill shows three icon destinations (home / markets / swap);
 * Activity and Settings open from the home header, Assets opens from the
 * circular search button - matching the reference design.
 */
val BOTTOM_PILL_DESTINATIONS: List<BottomDestination> = listOf(
    BottomDestination(Routes.HOME, com.novavault.wallet.feature.home.R.string.app_name_home, com.novavault.wallet.core.ui.R.drawable.ic_home),
    BottomDestination(Routes.DISCOVER, com.novavault.wallet.feature.markets.R.string.discover_title, com.novavault.wallet.core.ui.R.drawable.ic_trending_up),
    BottomDestination(Routes.SWAP, com.novavault.wallet.feature.markets.R.string.swap_title, com.novavault.wallet.core.ui.R.drawable.ic_swap),
)

/** Route opened by the circular search button on the right of the pill. */
val BOTTOM_SEARCH_ROUTE: String = Routes.ASSETS_LIST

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
            val route = currentRoute(navController)
            if (route in Routes.bottomBarRoutes.toSet()) {
                NovaBottomBar(
                    currentRoute = route,
                    onSelect = { routeToSelect ->
                        navController.navigate(routeToSelect) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onSearch = {
                        navController.navigate(BOTTOM_SEARCH_ROUTE) { launchSingleTop = true }
                    },
                )
            }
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
            // ---------- bottom pill tabs ----------
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenAsset = { navController.navigate(Routes.assetDetail(it)) },
                    onOpenReceive = { navController.navigate(Routes.receive(it)) },
                    onOpenSend = { navController.navigate(Routes.send(it)) },
                    onOpenAssets = { navController.navigate(Routes.ASSETS_LIST) },
                    onOpenActivity = { navController.navigate(Routes.ACTIVITY) },
                    onOpenBalanceStudio = { navController.navigate(Routes.BALANCE_STUDIO) },
                    onOpenWallets = { navController.navigate(Routes.WALLET_MANAGEMENT) },
                    onOpenSwap = { navController.navigate(Routes.SWAP) { launchSingleTop = true } },
                )
            }
            composable(Routes.DISCOVER) {
                DiscoverScreen(
                    onOpenSwap = { navController.navigate(Routes.SWAP) },
                    onOpenBalanceStudio = { navController.navigate(Routes.BALANCE_STUDIO) },
                )
            }
            composable(Routes.SWAP) { SwapScreen() }

            // ---------- activity ----------
            composable(Routes.ACTIVITY) {
                ActivityScreen(
                    onBack = { navController.popBackStack() },
                )
            }

            // ---------- settings ----------
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenWallets = { navController.navigate(Routes.WALLET_MANAGEMENT) },
                    onOpenPreferences = { navController.navigate(Routes.PREFERENCES) },
                    onOpenNetwork = { navController.navigate(Routes.NETWORK_SETTINGS) },
                    onOpenSecurity = { navController.navigate(Routes.SECURITY_INFO) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onOpenBalanceStudio = { navController.navigate(Routes.BALANCE_STUDIO) },
                    onOpenIconStudio = { navController.navigate(Routes.ICON_STUDIO) },
                )
            }
            composable(Routes.PREFERENCES) {
                PreferencesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenNetwork = { navController.navigate(Routes.NETWORK_SETTINGS) },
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
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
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
 * Trust-style floating bottom navigation: a rounded pill holding three icon
 * destinations (selected one gets a gray indicator pill) plus a separate
 * circular search button on the right. One navigationBarsPadding is applied
 * here only; icons are a uniform 24dp so nothing overlaps.
 */
@Composable
internal fun NovaBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val itemShape = RoundedCornerShape(999.dp)
    val barShape = RoundedCornerShape(999.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // ---- pill with the three destinations ----
        Row(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clip(barShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BOTTOM_PILL_DESTINATIONS.forEach { destination ->
                val selected = destination.route == currentRoute
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.0f else 0.96f,
                    label = "iconScale",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(itemShape)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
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
                        },
                ) {
                    Icon(
                        painterResource(destination.iconRes),
                        contentDescription = stringResource(destination.labelRes),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                    )
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        // ---- circular search button ----
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSearch()
                },
        ) {
            Icon(
                painterResource(com.novavault.wallet.core.ui.R.drawable.ic_search),
                contentDescription = stringResource(com.novavault.wallet.feature.markets.R.string.discover_search),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
