package io.github.moudjib16.sahl.ui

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
import io.github.moudjib16.sahl.core.ui.materialSymbol
import io.github.moudjib16.sahl.ui.home.HomeScreen
import io.github.moudjib16.sahl.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object SettingsRoute

private val HomeIcon = materialSymbol(
    name = "Home",
    pathData = "M240,760L360,760L360,520L600,520L600,760L720,760L720,400L480,220L240,400L240,760ZM160,840L160,360L480,120L800,360L800,840L520,840L520,600L440,600L440,840L160,840Z",
)

private val SettingsIcon = materialSymbol(
    name = "Settings",
    pathData = "M370,880L354,752Q341,747 329.5,740Q318,733 307,725L188,775L78,585L181,507Q180,500 180,493.5Q180,487 180,480Q180,473 180,466.5Q180,460 181,453L78,375L188,185L307,235Q318,227 330,220Q342,213 354,208L370,80L590,80L606,208Q619,213 630.5,220Q642,227 653,235L772,185L882,375L779,453Q780,460 780,466.5Q780,473 780,480Q780,487 780,493.5Q780,500 778,507L881,585L771,775L653,725Q642,733 630,740Q618,747 606,752L590,880L370,880ZM440,800L519,800L533,694Q564,686 590.5,670.5Q617,655 639,633L738,674L777,606L691,541Q696,527 698,511.5Q700,496 700,480Q700,464 698,448.5Q696,433 691,419L777,354L738,286L639,328Q617,305 590.5,289.5Q564,274 533,266L520,160L441,160L427,266Q396,274 369.5,289.5Q343,305 321,327L222,286L183,354L269,418Q264,433 262,448Q260,463 260,480Q260,496 262,511Q264,526 269,541L183,606L222,674L321,632Q343,655 369.5,670.5Q396,686 427,694L440,800ZM482,620Q540,620 581,579Q622,538 622,480Q622,422 581,381Q540,340 482,340Q423,340 382.5,381Q342,422 342,480Q342,538 382.5,579Q423,620 482,620Z",
)

@Composable
fun SahlApp(features: List<AppFeature>) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                TopLevelItem(destination, HomeRoute, HomeIcon, stringResource(R.string.nav_home), navController)
                features.forEach { feature ->
                    TopLevelItem(destination, feature.startRoute, feature.icon, stringResource(feature.title), navController)
                }
                TopLevelItem(destination, SettingsRoute, SettingsIcon, stringResource(R.string.nav_settings), navController)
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
                    features = features,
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
