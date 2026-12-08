package io.github.moudjib16.sahl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.ui.home.HomeScreen
import io.github.moudjib16.sahl.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object SettingsRoute

/** [features] all keep their screens, so links such as reminders still open; only [visibleFeatures] show in the bar and on Home. */
@Composable
fun SahlApp(features: List<AppFeature>, visibleFeatures: List<AppFeature>, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val topLevelRoutes = remember(features) { listOf(HomeRoute, SettingsRoute) + features.map { it.startRoute } }
    // Full-screen flows such as a form hide the tabs; the bar returns on the tab screens.
    val showBottomBar = destination == null || topLevelRoutes.any { destination.hasRoute(it::class) }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            AnimatedVisibility(showBottomBar, enter = expandVertically(), exit = shrinkVertically()) {
                NavigationBar {
                    TopLevelItem(destination, HomeRoute, SahlIcons.Home, stringResource(R.string.nav_home), navController)
                    visibleFeatures.forEach { feature ->
                        TopLevelItem(destination, feature.startRoute, feature.icon, stringResource(feature.title), navController)
                    }
                    TopLevelItem(destination, SettingsRoute, SahlIcons.Settings, stringResource(R.string.nav_settings), navController)
                }
            }
        },
        // Each screen has its own Scaffold for the top insets; this one only reserves room for the bottom bar.
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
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
                    onOpenFeature = { navController.navigateToTopLevel(it.startRoute) },
                )
            }
            features.forEach { feature -> with(feature) { registerGraph(navController) } }
            composable<SettingsRoute> { SettingsScreen() }
        }
    }
}

@Composable
private fun RowScope.TopLevelItem(
    destination: NavDestination?,
    route: Any,
    icon: ImageVector,
    label: String,
    navController: NavController,
) {
    NavigationBarItem(
        selected = destination?.hierarchy?.any { it.hasRoute(route::class) } == true,
        onClick = { navController.navigateToTopLevel(route) },
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label) },
    )
}

// Standard top-level navigation: one copy of each tab on the back stack, with its state kept.
private fun NavController.navigateToTopLevel(route: Any) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
