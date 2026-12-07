package io.github.moudjib16.sahl.feature.todo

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
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.core.ui.materialSymbol
import io.github.moudjib16.sahl.feature.todo.ui.TodoScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object TodoRoute

class TodoFeature @Inject constructor() : AppFeature {
    override val id = "todo"
    override val title = R.string.todo_title
    override val icon = materialSymbol(
        name = "Checklist",
        pathData = "M222,760L80,618L136,562L221,647L391,477L447,534L222,760ZM222,440L80,298L136,242L221,327L391,157L447,214L222,440ZM520,680L520,600L880,600L880,680L520,680ZM520,360L520,280L880,280L880,360L520,360Z",
    )
    override val startRoute: Any = TodoRoute
    override val order = 0

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<TodoRoute> { TodoScreen() }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit) {
        SummaryCard(title = stringResource(title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.todo_dashboard_nothing_due),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}
