package io.github.moudjib16.sahl.shortcuts

import android.app.Application
import android.content.Context
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.feature.budget.NewTransactionDeepLink
import io.github.moudjib16.sahl.feature.notes.NewNoteDeepLink
import io.github.moudjib16.sahl.feature.todo.NewTaskDeepLink
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LauncherShortcutsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun dynamicShortcutsExcludeHiddenFeaturesAndTargetExpectedDeepLinks() {
        syncLauncherShortcuts(context, emptySet())
        val all = ShortcutManagerCompat.getDynamicShortcuts(context)
        // ShortcutManager keeps its own ordering, so match each id to its deep link instead.
        assertEquals(
            mapOf(
                "new_task" to NewTaskDeepLink,
                "new_expense" to NewTransactionDeepLink,
                "new_note" to NewNoteDeepLink,
            ),
            all.associate { it.id to it.intent.dataString },
        )

        syncLauncherShortcuts(context, setOf("budget", "notes"))
        val filtered = ShortcutManagerCompat.getDynamicShortcuts(context)
        assertEquals(listOf("new_task"), filtered.map { it.id })

        syncLauncherShortcuts(context, setOf("todo", "budget", "notes"))
        assertEquals(emptyList<String>(), ShortcutManagerCompat.getDynamicShortcuts(context).map { it.id })
    }
}
