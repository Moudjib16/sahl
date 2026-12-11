package io.github.moudjib16.sahl.feature.notes

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.feature.notes.ui.NoteEditScreen
import io.github.moudjib16.sahl.feature.notes.ui.NotesDashboardCard
import io.github.moudjib16.sahl.feature.notes.ui.NotesScreen
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object NotesRoute

/** [noteId] 0 starts a new note. */
@Serializable
data class NoteEditRoute(val noteId: Long = 0)

/** Launcher shortcut target for starting a new note (`$NoteDeepLinkBase/0`). */
const val NoteDeepLinkBase = "sahl://notes/note"
const val NewNoteDeepLink = "$NoteDeepLinkBase/0"

class NotesFeature @Inject constructor() : AppFeature {
    override val id = "notes"
    override val title = R.string.notes_title
    override val icon = SahlIcons.Note
    override val startRoute: Any = NotesRoute
    override val order = 4

    override fun NavGraphBuilder.registerGraph(navController: NavController) {
        composable<NotesRoute> {
            NotesScreen(onOpenNote = { id -> navController.navigate(NoteEditRoute(id)) })
        }
        composable<NoteEditRoute>(deepLinks = listOf(navDeepLink { uriPattern = "$NoteDeepLinkBase/{noteId}" })) {
            NoteEditScreen(onBack = { navController.popBackStack() })
        }
    }

    @Composable
    override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) =
        NotesDashboardCard(onOpen, onOpenNote = { id -> onNavigate(NoteEditRoute(id)) })
}
