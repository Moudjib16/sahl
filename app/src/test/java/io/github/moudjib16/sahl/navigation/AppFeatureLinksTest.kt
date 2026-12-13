package io.github.moudjib16.sahl.navigation

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureIntentHandler
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppFeatureLinksTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.preferences() =
        UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") })

    private val budgetHandler = object : FeatureIntentHandler {
        override val targetFeatureId = "budget"
        override fun routeFor(intent: FeatureIntent): Any? =
            (intent as? FeatureIntent.RecordTransaction)?.let { "route:${it.kind}:${it.note}" }
    }

    @Test
    fun returnsRouteWhenTargetFeatureIsVisible() = runTest {
        val links = AppFeatureLinks(setOf(budgetHandler), preferences())
        val intent = FeatureIntent.RecordTransaction(TransactionKind.EXPENSE, note = "Bread")

        assertEquals("route:EXPENSE:Bread", links.routeFor(intent))
    }

    @Test
    fun returnsNullWhenTargetFeatureIsHidden() = runTest {
        val prefs = preferences()
        prefs.setFeatureHidden("budget", true)
        val links = AppFeatureLinks(setOf(budgetHandler), prefs)
        val intent = FeatureIntent.RecordTransaction(TransactionKind.EXPENSE, note = "Bread")

        assertNull(links.routeFor(intent))
    }

    @Test
    fun returnsNullWhenNoHandlerSupportsIntent() = runTest {
        val links = AppFeatureLinks(emptySet(), preferences())
        val intent = FeatureIntent.RecordTransaction(TransactionKind.INCOME, amountMinor = 5_000)

        assertNull(links.routeFor(intent))
    }
}
