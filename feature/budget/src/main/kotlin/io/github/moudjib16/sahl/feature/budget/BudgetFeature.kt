package io.github.moudjib16.sahl.feature.budget

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.core.ui.materialSymbol
import io.github.moudjib16.sahl.feature.budget.ui.BudgetScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object BudgetRoute

class BudgetFeature @Inject constructor() : AppFeature {
    override val id = "budget"
    override val title = R.string.budget_title
    override val icon = materialSymbol(
        name = "Wallet",
        pathData = "M840,300L760,300L760,200L200,200L200,760L760,760L760,660L840,660L840,760L840,840L120,840L120,120L840,120L840,300ZM440,680L440,280L880,280L880,680L440,680ZM640,540Q665,540 682.5,522.5Q700,505 700,480Q700,455 682.5,437.5Q665,420 640,420Q615,420 597.5,437.5Q580,455 580,480Q580,505 597.5,522.5Q615,540 640,540ZM800,600L800,360L520,360L520,600L800,600Z",
    )
    override val startRoute: Any = BudgetRoute
    override val order = 1

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<BudgetRoute> { BudgetScreen() }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit) {
        SummaryCard(title = stringResource(title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            MoneyText(amountMinor = 0, currencyCode = "DZD", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.budget_dashboard_spent),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
