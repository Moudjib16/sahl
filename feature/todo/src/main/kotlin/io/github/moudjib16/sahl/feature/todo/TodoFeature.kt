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
import androidx.navigation.navDeepLink
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.todo.ui.ManageListsScreen
import io.github.moudjib16.sahl.feature.todo.ui.TaskEditScreen
import io.github.moudjib16.sahl.feature.todo.ui.TaskListScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object TodoRoute

/** [taskId] 0 creates a task; [listId] preselects its list. */
@Serializable
data class TaskEditRoute(val taskId: Long = 0, val listId: Long? = null)

@Serializable
data object ManageListsRoute

/** Reminder notifications open `$TaskDeepLinkBase/<taskId>`. */
internal const val TaskDeepLinkBase = "sahl://todo/task"

class TodoFeature @Inject constructor() : AppFeature {
    override val id = "todo"
    override val title = R.string.todo_title
    override val icon = SahlIcons.Checklist
    override val startRoute: Any = TodoRoute
    override val order = 0

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<TodoRoute> {
            TaskListScreen(
                onAddTask = { listId -> navController.navigate(TaskEditRoute(listId = listId)) },
                onOpenTask = { taskId -> navController.navigate(TaskEditRoute(taskId = taskId)) },
                onManageLists = { navController.navigate(ManageListsRoute) },
            )
        }
        composable<TaskEditRoute>(deepLinks = listOf(navDeepLink { uriPattern = "$TaskDeepLinkBase/{taskId}" })) {
            TaskEditScreen(onBack = { navController.popBackStack() })
        }
        composable<ManageListsRoute> {
            ManageListsScreen(onBack = { navController.popBackStack() })
        }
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
