package io.github.moudjib16.sahl.core.featureapi

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder

interface AppFeature {
    /** Stable key used in preferences and backups, e.g. "todo". */
    val id: String
    @get:StringRes
    val title: Int
    val icon: ImageVector

    /** A `@Serializable` route registered by [registerGraph]. */
    val startRoute: Any

    /** Position on the dashboard and in the navigation bar. */
    val order: Int

    fun NavGraphBuilder.registerGraph(navController: NavController)

    @Composable
    fun DashboardCard(onOpen: () -> Unit)
}
