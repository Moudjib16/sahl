package io.github.moudjib16.sahl.feature.counter

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.counter.ui.CounterDashboardCard
import io.github.moudjib16.sahl.feature.counter.ui.CounterScreen
import io.github.moudjib16.sahl.feature.counter.ui.CountersScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object CountersRoute

@Serializable
data class CounterDetailRoute(val id: Long)

/** The Counter widget opens the counter list. */
const val CounterDeepLink = "sahl://counter"

class CounterFeature @Inject constructor() : AppFeature {
    override val id = "counter"
    override val title = R.string.counter_title
    override val icon = SahlIcons.Tally
    override val startRoute: Any = CountersRoute
    override val order = 2

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<CountersRoute>(deepLinks = listOf(navDeepLink { uriPattern = CounterDeepLink })) {
            CountersScreen(onOpenCounter = { id -> navController.navigate(CounterDetailRoute(id)) })
        }
        composable<CounterDetailRoute> {
            CounterScreen(onBack = { navController.popBackStack() })
        }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = CounterDashboardCard(onOpen)
}
