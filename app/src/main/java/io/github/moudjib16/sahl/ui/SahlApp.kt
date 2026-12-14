package io.github.moudjib16.sahl.ui

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.core.util.Consumer
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.LocalBackToHome
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import io.github.moudjib16.sahl.ui.home.HomeScreen
import io.github.moudjib16.sahl.ui.search.SearchScreen
import io.github.moudjib16.sahl.ui.settings.LicenseTextScreen
import io.github.moudjib16.sahl.ui.settings.LicensesScreen
import io.github.moudjib16.sahl.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object SearchRoute

@Serializable
data object SettingsRoute

@Serializable
data object LicensesRoute

@Serializable
data class LicenseTextRoute(val title: String, val file: String)

/**
 * [features] all keep their screens, so links such as reminders still open; only [visibleFeatures]
 * show on Home, and only [pinnedFeatures] in the bar.
 */
@Composable
fun SahlApp(
    features: List<AppFeature>,
    visibleFeatures: List<AppFeature>,
    pinnedFeatures: List<AppFeature>,
    searchableFeatureIds: Set<String>,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, navController) {
        if (activity == null) return@DisposableEffect onDispose {}
        val listener = Consumer<Intent> { intent -> navController.handleDeepLink(intent) }
        activity.addOnNewIntentListener(listener)
        onDispose { activity.removeOnNewIntentListener(listener) }
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val topLevelRoutes = remember(features) { listOf(HomeRoute, SettingsRoute) + features.map { it.startRoute } }
    // Full-screen flows such as a form hide the tabs; the bar returns on the tab screens.
    val showBottomBar = destination == null || topLevelRoutes.any { destination.hasRoute(it::class) }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            AnimatedVisibility(showBottomBar, enter = SahlMotion.expandEnter(rememberReducedMotion()), exit = SahlMotion.expandExit(rememberReducedMotion())) {
                NavigationBar {
                    // A feature that is not in the bar is opened from Home, so Home stays selected while it shows.
                    val onHome = destination.isOn(HomeRoute) || features.any { it !in pinnedFeatures && destination.isOn(it.startRoute) }
                    TopLevelItem(onHome, HomeRoute, SahlIcons.Home, stringResource(R.string.nav_home), navController)
                    pinnedFeatures.forEach { feature ->
                        TopLevelItem(destination.isOn(feature.startRoute), feature.startRoute, feature.icon, stringResource(feature.title), navController)
                    }
                    TopLevelItem(destination.isOn(SettingsRoute), SettingsRoute, SahlIcons.Settings, stringResource(R.string.nav_settings), navController)
                }
            }
        },
        // Each screen has its own Scaffold for the top insets; this one only reserves room for the bottom bar.
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        val backToHome: (() -> Unit)? = if (features.any { it !in pinnedFeatures && destination.isOn(it.startRoute) }) {
            { navController.navigateToTopLevel(HomeRoute) }
        } else {
            null
        }
        CompositionLocalProvider(LocalBackToHome provides backToHome) {
            NavHost(
                navController = navController,
                startDestination = HomeRoute,
                modifier = Modifier
                    .padding(padding)
                    .consumeWindowInsets(padding),
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        features = visibleFeatures,
                        showSearch = visibleFeatures.any { it.id in searchableFeatureIds },
                        onSearch = { navController.navigate(SearchRoute) },
                        onOpenFeature = { navController.navigateToTopLevel(it.startRoute) },
                        onNavigate = { navController.navigate(it) },
                    )
                }
                composable<SearchRoute> {
                    SearchScreen(
                        onBack = { navController.popBackStack() },
                        onOpenRoute = { route -> navController.navigate(route) },
                    )
                }
                features.forEach { feature -> with(feature) { registerGraph(navController) } }
                composable<SettingsRoute> { SettingsScreen(onOpenLicenses = { navController.navigate(LicensesRoute) }) }
                composable<LicensesRoute> {
                    LicensesScreen(
                        onBack = { navController.popBackStack() },
                        onOpen = { navController.navigate(LicenseTextRoute(it.name, it.file)) },
                    )
                }
                composable<LicenseTextRoute> { entry ->
                    val route = entry.toRoute<LicenseTextRoute>()
                    LicenseTextScreen(title = route.title, file = route.file, onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun RowScope.TopLevelItem(
    selected: Boolean,
    route: Any,
    icon: ImageVector,
    label: String,
    navController: NavController,
) {
    NavigationBarItem(
        selected = selected,
        onClick = { navController.navigateToTopLevel(route) },
        icon = { Icon(icon, contentDescription = null) },
        label = {
            Text(
                text = label,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = LocalTextStyle.current.fontSize),
            )
        },
        colors = NavigationBarItemDefaults.colors(
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}

private fun NavDestination?.isOn(route: Any) = this?.hierarchy?.any { it.hasRoute(route::class) } == true

// Standard top-level navigation: one copy of each tab on the back stack, with its state kept.
private fun NavController.navigateToTopLevel(route: Any) {
    if (route == HomeRoute) {
        // Returning to Home pops straight back to the start destination without restoring a deep-linked sub-stack.
        if (!popBackStack<HomeRoute>(inclusive = false)) {
            navigate(HomeRoute) {
                popUpTo(graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
        return
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
