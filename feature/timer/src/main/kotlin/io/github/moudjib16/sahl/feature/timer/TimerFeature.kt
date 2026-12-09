package io.github.moudjib16.sahl.feature.timer

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.timer.ui.TimerDashboardCard
import io.github.moudjib16.sahl.feature.timer.ui.TimerScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object TimerRoute

/** The timer's notifications and alarm open this address. */
internal const val TimerDeepLink = "sahl://timer"

class TimerFeature @Inject constructor() : AppFeature {
    override val id = "timer"
    override val title = R.string.timer_title
    override val icon = SahlIcons.Hourglass
    override val startRoute: Any = TimerRoute
    override val order = 8

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<TimerRoute>(deepLinks = listOf(navDeepLink { uriPattern = TimerDeepLink })) { TimerScreen() }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = TimerDashboardCard(onOpen)
}
