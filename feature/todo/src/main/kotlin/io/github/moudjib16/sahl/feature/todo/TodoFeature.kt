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
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.todo.ui.TaskListScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object TodoRoute

class TodoFeature @Inject constructor() : AppFeature {
    override val id = "todo"
    override val title = R.string.todo_title
    override val icon = SahlIcons.Checklist
    override val startRoute: Any = TodoRoute
    override val order = 0

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<TodoRoute> { TaskListScreen() }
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
