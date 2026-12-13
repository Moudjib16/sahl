package io.github.moudjib16.sahl.feature.todo

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.todo.ui.ManageListsScreen
import io.github.moudjib16.sahl.feature.todo.ui.TaskEditScreen
import io.github.moudjib16.sahl.feature.todo.ui.TaskListScreen
import io.github.moudjib16.sahl.feature.todo.ui.TodoDashboardCard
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
const val TaskDeepLinkBase = "sahl://todo/task"
const val NewTaskDeepLink = "$TaskDeepLinkBase/0"

/** The Tasks widget opens the task list. */
const val TodoDeepLink = "sahl://todo"

class TodoFeature @Inject constructor() : AppFeature {
    override val id = "todo"
    override val title = R.string.todo_title
    override val icon = SahlIcons.Checklist
    override val startRoute: Any = TodoRoute
    override val order = 0

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<TodoRoute>(deepLinks = listOf(navDeepLink { uriPattern = TodoDeepLink })) {
            TaskListScreen(
                onAddTask = { listId -> navController.navigate(TaskEditRoute(listId = listId)) },
                onOpenTask = { taskId -> navController.navigate(TaskEditRoute(taskId = taskId)) },
                onManageLists = { navController.navigate(ManageListsRoute) },
                onNavigate = { route -> navController.navigate(route) },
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
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = TodoDashboardCard(onOpen)
}
