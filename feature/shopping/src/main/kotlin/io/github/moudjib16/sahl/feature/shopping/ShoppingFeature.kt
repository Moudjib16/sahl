package io.github.moudjib16.sahl.feature.shopping

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.shopping.ui.ShoppingDashboardCard
import io.github.moudjib16.sahl.feature.shopping.ui.ShoppingScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

/** [listId] opens a specific list directly, or falls back to the first list when null. */
@Serializable
data class ShoppingRoute(val listId: Long? = null)

class ShoppingFeature @Inject constructor() : AppFeature {
    override val id = "shopping"
    override val title = R.string.shopping_title
    override val icon = SahlIcons.Basket
    override val startRoute: Any = ShoppingRoute()
    override val order = 5

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<ShoppingRoute> { ShoppingScreen(onNavigate = { route -> navController.navigate(route) }) }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = ShoppingDashboardCard(onOpen)
}
