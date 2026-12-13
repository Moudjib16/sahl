package io.github.moudjib16.sahl.feature.debts

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.debts.data.DebtDirection
import io.github.moudjib16.sahl.feature.debts.ui.DebtDetailScreen
import io.github.moudjib16.sahl.feature.debts.ui.DebtEditScreen
import io.github.moudjib16.sahl.feature.debts.ui.DebtsDashboardCard
import io.github.moudjib16.sahl.feature.debts.ui.DebtsScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object DebtsRoute

/** [debtId] 0 writes down a new debt, going in [direction]. */
@Serializable
data class DebtEditRoute(val debtId: Long = 0, val direction: DebtDirection = DebtDirection.OWED_TO_ME)

@Serializable
data class DebtDetailRoute(val debtId: Long)

class DebtsFeature @Inject constructor() : AppFeature {
    override val id = "debts"
    override val title = R.string.debts_title
    override val icon = SahlIcons.Swap
    override val startRoute: Any = DebtsRoute
    override val order = 7

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<DebtsRoute> {
            DebtsScreen(
                onAdd = { direction -> navController.navigate(DebtEditRoute(direction = direction)) },
                onOpen = { id -> navController.navigate(DebtDetailRoute(id)) },
            )
        }
        composable<DebtEditRoute> {
            DebtEditScreen(onBack = { navController.popBackStack() })
        }
        composable<DebtDetailRoute> {
            DebtDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(DebtEditRoute(id)) },
                onNavigate = { route -> navController.navigate(route) },
            )
        }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = DebtsDashboardCard(onOpen)
}
