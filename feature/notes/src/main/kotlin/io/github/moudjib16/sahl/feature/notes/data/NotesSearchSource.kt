package io.github.moudjib16.sahl.feature.notes.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.common.matchingSnippet
import io.github.moudjib16.sahl.core.featureapi.SearchResult
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.feature.notes.NoteEditRoute
import io.github.moudjib16.sahl.feature.notes.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class NotesSearchSource internal constructor(
    private val repository: NotesRepository,
    private val untitledLabel: () -> String,
) : SearchSource {
    @Inject
    constructor(
        repository: NotesRepository,
        @ApplicationContext context: Context,
    ) : this(repository, { context.getString(R.string.notes_untitled) })

    override val featureId: String = "notes"

    override fun search(query: String): Flow<List<SearchResult>> = repository.search(query).map { notes ->
        val label = untitledLabel()
        notes.map { note ->
            val trimmedBody = note.body.trim()
            val title = note.title.trim()
                .ifEmpty { trimmedBody.lineSequence().firstOrNull().orEmpty() }
                .ifEmpty { label }
            val detailSource = if (note.title.isBlank()) trimmedBody.substringAfter('\n', "") else trimmedBody
            SearchResult(
                title = title,
                detail = matchingSnippet(detailSource, query),
                route = NoteEditRoute(noteId = note.id),
            )
        }
    }
}
