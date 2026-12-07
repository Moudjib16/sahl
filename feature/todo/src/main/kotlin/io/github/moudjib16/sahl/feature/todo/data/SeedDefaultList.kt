package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.moudjib16.sahl.core.ui.SwatchColors

/** Creates the first list when the database file is created, so new tasks always have a home. */
internal class SeedDefaultList(private val name: String) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO task_lists (name, color, icon, position) VALUES (?, ?, ?, 0)",
            arrayOf<Any>(name, SwatchColors.first(), DEFAULT_ICON),
        )
    }

    companion object {
        const val DEFAULT_ICON = "list"
    }
}
