package io.github.moudjib16.sahl.navigation

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.toRoute
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.MainActivity
import io.github.moudjib16.sahl.feature.budget.BudgetFeature
import io.github.moudjib16.sahl.feature.budget.NewTransactionDeepLink
import io.github.moudjib16.sahl.feature.budget.TransactionEditRoute
import io.github.moudjib16.sahl.feature.notes.NewNoteDeepLink
import io.github.moudjib16.sahl.feature.notes.NoteEditRoute
import io.github.moudjib16.sahl.feature.notes.NotesFeature
import io.github.moudjib16.sahl.feature.countdown.CountdownDeepLink
import io.github.moudjib16.sahl.feature.countdown.CountdownFeature
import io.github.moudjib16.sahl.feature.countdown.CountdownsRoute
import io.github.moudjib16.sahl.feature.counter.CounterDeepLink
import io.github.moudjib16.sahl.feature.counter.CounterFeature
import io.github.moudjib16.sahl.feature.counter.CountersRoute
import io.github.moudjib16.sahl.feature.habits.HabitsDeepLink
import io.github.moudjib16.sahl.feature.habits.HabitsFeature
import io.github.moudjib16.sahl.feature.habits.HabitsRoute
import io.github.moudjib16.sahl.feature.subscriptions.SubscriptionsDeepLink
import io.github.moudjib16.sahl.feature.subscriptions.SubscriptionsFeature
import io.github.moudjib16.sahl.feature.subscriptions.SubscriptionsRoute
import io.github.moudjib16.sahl.feature.todo.NewTaskDeepLink
import io.github.moudjib16.sahl.feature.todo.TaskEditRoute
import io.github.moudjib16.sahl.feature.todo.TodoDeepLink
import io.github.moudjib16.sahl.feature.todo.TodoFeature
import io.github.moudjib16.sahl.feature.todo.TodoRoute
import io.github.moudjib16.sahl.ui.HomeRoute
import io.github.moudjib16.sahl.ui.SettingsRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DeepLinkTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun navController(): NavHostController = NavHostController(context).apply {
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = HomeRoute) {
            composable<HomeRoute> {}
            composable<SettingsRoute> {}
            with(TodoFeature()) { registerGraph(this@apply) }
            with(BudgetFeature()) { registerGraph(this@apply) }
            with(NotesFeature()) { registerGraph(this@apply) }
            with(CounterFeature()) { registerGraph(this@apply) }
            with(HabitsFeature()) { registerGraph(this@apply) }
            with(CountdownFeature()) { registerGraph(this@apply) }
            with(SubscriptionsFeature()) { registerGraph(this@apply) }
        }
    }

    // Same flags the launcher shortcuts and notification intents carry, so Navigation builds the
    // deep link stack inside Sahl's own task instead of treating it as another app's task.
    private fun deepLinkIntent(uri: String) = Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .setData(uri.toUri())
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

    @Test
    fun newTaskDeepLinkOpensTaskEditWithHomeUnderneath() {
        val nav = navController()
        assertTrue(nav.handleDeepLink(deepLinkIntent(NewTaskDeepLink)))
        val entry = nav.currentBackStackEntry!!
        assertTrue(entry.destination.hasRoute<TaskEditRoute>())
        assertEquals(TaskEditRoute(taskId = 0L), entry.toRoute<TaskEditRoute>())
        assertTrue(nav.popBackStack())
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
    }

    @Test
    fun newTransactionDeepLinkOpensTransactionEditWithHomeUnderneath() {
        val nav = navController()
        assertTrue(nav.handleDeepLink(deepLinkIntent(NewTransactionDeepLink)))
        val entry = nav.currentBackStackEntry!!
        assertTrue(entry.destination.hasRoute<TransactionEditRoute>())
        assertEquals(TransactionEditRoute(), entry.toRoute<TransactionEditRoute>())
        assertTrue(nav.popBackStack())
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
    }

    @Test
    fun newNoteDeepLinkOpensNoteEditWithHomeUnderneath() {
        val nav = navController()
        assertTrue(nav.handleDeepLink(deepLinkIntent(NewNoteDeepLink)))
        val entry = nav.currentBackStackEntry!!
        assertTrue(entry.destination.hasRoute<NoteEditRoute>())
        assertEquals(NoteEditRoute(noteId = 0L), entry.toRoute<NoteEditRoute>())
        assertTrue(nav.popBackStack())
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
    }

    @Test
    fun todoDeepLinkOpensTaskListWithHomeUnderneath() {
        val nav = navController()
        assertTrue(nav.handleDeepLink(deepLinkIntent(TodoDeepLink)))
        assertTrue(nav.currentDestination!!.hasRoute<TodoRoute>())
        assertTrue(nav.popBackStack())
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
    }

    @Test
    fun counterDeepLinkOpensCounterListWithHomeUnderneath() {
        val nav = navController()
        assertTrue(nav.handleDeepLink(deepLinkIntent(CounterDeepLink)))
        assertTrue(nav.currentDestination!!.hasRoute<CountersRoute>())
        assertTrue(nav.popBackStack())
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
    }

    @Test
    fun habitsDeepLinkOpensHabitListWithHomeUnderneath() {
        val nav = navController()
        assertTrue(nav.handleDeepLink(deepLinkIntent(HabitsDeepLink)))
        assertTrue(nav.currentDestination!!.hasRoute<HabitsRoute>())
        assertTrue(nav.popBackStack())
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
    }

    @Test
    fun countdownDeepLinkOpensCountdownListWithHomeUnderneath() {
        val nav = navController()
        assertTrue(nav.handleDeepLink(deepLinkIntent(CountdownDeepLink)))
        assertTrue(nav.currentDestination!!.hasRoute<CountdownsRoute>())
        assertTrue(nav.popBackStack())
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
    }

    @Test
    fun subscriptionsDeepLinkOpensSubscriptionsListWithHomeUnderneath() {
        val nav = navController()
        assertTrue(nav.handleDeepLink(deepLinkIntent(SubscriptionsDeepLink)))
        assertTrue(nav.currentDestination!!.hasRoute<SubscriptionsRoute>())
        assertTrue(nav.popBackStack())
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
    }

    @Test
    fun homeNavigationAfterDeepLinkReturnsToHome() {
        val nav = navController()
        assertTrue(nav.handleDeepLink(deepLinkIntent(CounterDeepLink)))
        assertTrue(nav.currentDestination!!.hasRoute<CountersRoute>())

        assertTrue(nav.popBackStack<HomeRoute>(inclusive = false))
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())

        // Switching to another tab after a deep link and then popping back to Home still lands on Home.
        assertTrue(nav.handleDeepLink(deepLinkIntent(CounterDeepLink)))
        nav.navigate(SettingsRoute) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        assertTrue(nav.currentDestination!!.hasRoute<SettingsRoute>())
        assertTrue(nav.popBackStack<HomeRoute>(inclusive = false))
        assertTrue(nav.currentDestination!!.hasRoute<HomeRoute>())
    }
}
