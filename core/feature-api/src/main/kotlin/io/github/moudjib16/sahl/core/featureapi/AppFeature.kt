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

    /** Default position on the dashboard and in the navigation bar, until the user reorders features. */
    val order: Int

    fun NavGraphBuilder.registerGraph(navController: NavController)

    /**
     * The feature's summary on Home. [onOpen] opens the feature like its navigation bar item;
     * [onNavigate] opens one of its own routes on top of Home, such as a screen for a new item.
     */
    @Composable
    fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit)
}
