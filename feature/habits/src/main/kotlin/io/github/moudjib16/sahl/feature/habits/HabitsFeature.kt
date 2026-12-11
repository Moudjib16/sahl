package io.github.moudjib16.sahl.feature.habits

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.habits.ui.HabitDetailScreen
import io.github.moudjib16.sahl.feature.habits.ui.HabitsDashboardCard
import io.github.moudjib16.sahl.feature.habits.ui.HabitsScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object HabitsRoute

@Serializable
data class HabitDetailRoute(val id: Long)

/** The Habits widget opens the habit list. */
const val HabitsDeepLink = "sahl://habits"

class HabitsFeature @Inject constructor() : AppFeature {
    override val id = "habits"
    override val title = R.string.habits_title
    override val icon = SahlIcons.HabitCheck
    override val startRoute: Any = HabitsRoute
    override val order = 6

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<HabitsRoute>(deepLinks = listOf(navDeepLink { uriPattern = HabitsDeepLink })) {
            HabitsScreen(onOpenHabit = { id -> navController.navigate(HabitDetailRoute(id)) })
        }
        composable<HabitDetailRoute> {
            HabitDetailScreen(onBack = { navController.popBackStack() })
        }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = HabitsDashboardCard(onOpen)
}
