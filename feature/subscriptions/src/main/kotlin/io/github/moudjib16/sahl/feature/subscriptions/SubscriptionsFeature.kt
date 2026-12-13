package io.github.moudjib16.sahl.feature.subscriptions

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.subscriptions.ui.SubscriptionEditScreen
import io.github.moudjib16.sahl.feature.subscriptions.ui.SubscriptionsDashboardCard
import io.github.moudjib16.sahl.feature.subscriptions.ui.SubscriptionsScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object SubscriptionsRoute

/** [subscriptionId] 0 creates a new subscription. */
@Serializable
data class SubscriptionEditRoute(val subscriptionId: Long = 0)

/** Internal deep link opened by renewal reminder notifications. */
const val SubscriptionsDeepLink = "sahl://subscriptions"

class SubscriptionsFeature @Inject constructor() : AppFeature {
    override val id = "subscriptions"
    override val title = R.string.subscriptions_title
    override val icon = SahlIcons.Repeat
    override val startRoute: Any = SubscriptionsRoute
    override val order = 9

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<SubscriptionsRoute>(deepLinks = listOf(navDeepLink { uriPattern = SubscriptionsDeepLink })) {
            SubscriptionsScreen(
                onAdd = { navController.navigate(SubscriptionEditRoute()) },
                onOpen = { id -> navController.navigate(SubscriptionEditRoute(subscriptionId = id)) },
                onNavigate = { route -> navController.navigate(route) },
            )
        }
        composable<SubscriptionEditRoute> {
            SubscriptionEditScreen(onBack = { navController.popBackStack() })
        }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = SubscriptionsDashboardCard(onOpen)
}
