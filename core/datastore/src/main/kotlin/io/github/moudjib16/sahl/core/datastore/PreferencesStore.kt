package io.github.moudjib16.sahl.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File

/**
 * One DataStore per process, created without Hilt so the Application can read the language in
 * `attachBaseContext`, before injection happens. Hilt hands out the same instance.
 */
object PreferencesStore {
    private const val FILE_NAME = "user_preferences"
    private val lock = Any()

    @Volatile
    private var instance: DataStore<Preferences>? = null

    fun get(context: Context): DataStore<Preferences> = instance ?: synchronized(lock) {
        instance ?: PreferenceDataStoreFactory.create(
            produceFile = { File(context.filesDir, "datastore/$FILE_NAME.preferences_pb") },
        ).also { instance = it }
    }
}
