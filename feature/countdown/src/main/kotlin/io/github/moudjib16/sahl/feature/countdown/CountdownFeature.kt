package io.github.moudjib16.sahl.feature.countdown

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.countdown.ui.CountdownDashboardCard
import io.github.moudjib16.sahl.feature.countdown.ui.CountdownsScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object CountdownsRoute

/** The Countdown widget opens the countdown list. */
const val CountdownDeepLink = "sahl://countdown"

class CountdownFeature @Inject constructor() : AppFeature {
    override val id = "countdown"
    override val title = R.string.countdown_title
    override val icon = SahlIcons.Hourglass
    override val startRoute: Any = CountdownsRoute
    override val order = 3

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<CountdownsRoute>(deepLinks = listOf(navDeepLink { uriPattern = CountdownDeepLink })) {
            CountdownsScreen()
        }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = CountdownDashboardCard(onOpen)
}
