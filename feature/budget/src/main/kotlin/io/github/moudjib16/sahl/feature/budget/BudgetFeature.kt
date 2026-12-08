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
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.budget.ui.AccountsScreen
import io.github.moudjib16.sahl.feature.budget.ui.BudgetScreen
import io.github.moudjib16.sahl.feature.budget.ui.CategoriesScreen
import io.github.moudjib16.sahl.feature.budget.ui.TransactionEditScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object BudgetRoute

/** [transactionId] 0 records a new transaction. */
@Serializable
data class TransactionEditRoute(val transactionId: Long = 0)

@Serializable
data object AccountsRoute

@Serializable
data object CategoriesRoute

class BudgetFeature @Inject constructor() : AppFeature {
    override val id = "budget"
    override val title = R.string.budget_title
    override val icon = SahlIcons.Wallet
    override val startRoute: Any = BudgetRoute
    override val order = 1

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<BudgetRoute> {
            BudgetScreen(
                onAddTransaction = { navController.navigate(TransactionEditRoute()) },
                onOpenTransaction = { id -> navController.navigate(TransactionEditRoute(id)) },
                onOpenAccounts = { navController.navigate(AccountsRoute) },
                onOpenCategories = { navController.navigate(CategoriesRoute) },
            )
        }
        composable<CategoriesRoute> {
            CategoriesScreen(onBack = { navController.popBackStack() })
        }
        composable<AccountsRoute> {
            AccountsScreen(onBack = { navController.popBackStack() })
        }
        composable<TransactionEditRoute> {
            TransactionEditScreen(onBack = { navController.popBackStack() })
        }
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
