package io.github.moudjib16.sahl.feature.todo.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.todo.R
import io.github.moudjib16.sahl.feature.todo.data.SeedDefaultList
import io.github.moudjib16.sahl.feature.todo.data.SubtaskDao
import io.github.moudjib16.sahl.feature.todo.data.TaskDao
import io.github.moudjib16.sahl.feature.todo.data.TaskListDao
import io.github.moudjib16.sahl.feature.todo.data.TodoDatabase
import io.github.moudjib16.sahl.feature.todo.reminders.ReminderScheduler
import io.github.moudjib16.sahl.feature.todo.reminders.WorkManagerReminderScheduler
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object TodoDataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TodoDatabase =
        Room.databaseBuilder(context, TodoDatabase::class.java, "todo.db")
            .addCallback(SeedDefaultList(context.getString(R.string.todo_default_list)))
            .build()

    @Provides
    fun provideTaskDao(database: TodoDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideTaskListDao(database: TodoDatabase): TaskListDao = database.taskListDao()

    @Provides
    fun provideSubtaskDao(database: TodoDatabase): SubtaskDao = database.subtaskDao()

    @Provides
    fun provideReminderScheduler(scheduler: WorkManagerReminderScheduler): ReminderScheduler = scheduler
}
