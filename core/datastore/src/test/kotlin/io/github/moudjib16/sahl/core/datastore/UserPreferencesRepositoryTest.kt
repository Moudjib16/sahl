package io.github.moudjib16.sahl.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UserPreferencesRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun repository(scope: CoroutineScope) = UserPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "test.preferences_pb") },
    )

    @Test
    fun themeModeDefaultsToSystem() = runTest {
        assertEquals(ThemeMode.SYSTEM, repository(backgroundScope).themeMode.first())
    }

    @Test
    fun themeModeIsPersisted() = runTest {
        val repository = repository(backgroundScope)
        repository.setThemeMode(ThemeMode.AMOLED)
        assertEquals(ThemeMode.AMOLED, repository.themeMode.first())
    }

    @Test
    fun currencyDefaultsToAlgerianDinar() = runTest {
        assertEquals("DZD", repository(backgroundScope).currencyCode.first())
    }
}
