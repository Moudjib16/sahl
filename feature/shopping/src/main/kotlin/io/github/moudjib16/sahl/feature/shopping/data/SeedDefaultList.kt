package io.github.moudjib16.sahl.feature.shopping.data

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/** Creates the first list when the database file is created, so the screen always has a list to add to. */
internal class SeedDefaultList(private val name: String) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT INTO shopping_lists (name, position) VALUES (?, 0)", arrayOf<Any>(name))
    }
}
