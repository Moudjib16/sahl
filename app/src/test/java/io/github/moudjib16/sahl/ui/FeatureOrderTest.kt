package io.github.moudjib16.sahl.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import org.junit.Assert.assertEquals
import org.junit.Test

class FeatureOrderTest {
    private val features = listOf(Feature("todo", 0), Feature("budget", 1), Feature("notes", 2), Feature("timer", 3))

    @Test
    fun withoutAUserOrderFeaturesKeepTheirDefaultOrder() {
        assertEquals(listOf("todo", "budget", "notes", "timer"), features.reversed().inUserOrder(emptyList()).map { it.id })
    }

    @Test
    fun arrangedFeaturesComeFirstAndUnknownOnesFollowByDefaultOrder() {
        // "timer" stands for a feature added after the user arranged theirs; "gone" for one removed since.
        val ordered = features.inUserOrder(listOf("notes", "gone", "todo", "budget"))
        assertEquals(listOf("notes", "todo", "budget", "timer"), ordered.map { it.id })
    }

    private class Feature(override val id: String, override val order: Int) : AppFeature {
        override val title get() = error("unused")
        override val icon get() = error("unused")
        override val startRoute get() = error("unused")
        override fun NavGraphBuilder.registerGraph(navController: NavController) = Unit

        @Composable
        override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = Unit
    }
}
