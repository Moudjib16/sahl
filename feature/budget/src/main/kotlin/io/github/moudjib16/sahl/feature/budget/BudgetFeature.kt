package io.github.moudjib16.sahl.feature.budget

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import io.github.moudjib16.sahl.feature.budget.ui.AccountsScreen
import io.github.moudjib16.sahl.feature.budget.ui.BudgetDashboardCard
import io.github.moudjib16.sahl.feature.budget.ui.BudgetScreen
import io.github.moudjib16.sahl.feature.budget.ui.CategoriesScreen
import io.github.moudjib16.sahl.feature.budget.ui.RecurringScreen
import io.github.moudjib16.sahl.feature.budget.ui.TransactionEditScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object BudgetRoute

/**
 * Both ids 0 records something new (optionally prefilled by a cross-feature link);
 * otherwise one of them names the transaction or transfer to edit.
 */
@Serializable
data class TransactionEditRoute(
    val transactionId: Long = 0,
    val transferId: Long = 0,
    val initialType: TransactionType = TransactionType.EXPENSE,
    val initialAmountMinor: Long? = null,
    val initialDateEpochDay: Long? = null,
    val initialNote: String? = null,
    val initialCategoryHint: String? = null,
)

@Serializable
data object AccountsRoute

@Serializable
data object CategoriesRoute

@Serializable
data object RecurringRoute

/** Launcher shortcut target for recording a new transaction. */
const val NewTransactionDeepLink = "sahl://budget/transaction/new"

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
                onOpenTransaction = { id -> navController.navigate(TransactionEditRoute(transactionId = id)) },
                onOpenTransfer = { id -> navController.navigate(TransactionEditRoute(transferId = id)) },
                onOpenAccounts = { navController.navigate(AccountsRoute) },
                onOpenCategories = { navController.navigate(CategoriesRoute) },
                onOpenRecurring = { navController.navigate(RecurringRoute) },
            )
        }
        composable<CategoriesRoute> {
            CategoriesScreen(onBack = { navController.popBackStack() })
        }
        composable<RecurringRoute> {
            RecurringScreen(onBack = { navController.popBackStack() })
        }
        composable<AccountsRoute> {
            AccountsScreen(onBack = { navController.popBackStack() })
        }
        composable<TransactionEditRoute>(deepLinks = listOf(navDeepLink { uriPattern = NewTransactionDeepLink })) {
            TransactionEditScreen(onBack = { navController.popBackStack() })
        }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = BudgetDashboardCard(stringResource(title), onOpen)
}
