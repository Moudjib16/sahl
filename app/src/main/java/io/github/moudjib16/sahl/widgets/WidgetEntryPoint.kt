package io.github.moudjib16.sahl.widgets

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.CounterWidgetSource
import io.github.moudjib16.sahl.core.featureapi.CountdownWidgetSource
import io.github.moudjib16.sahl.core.featureapi.HabitsWidgetSource
import io.github.moudjib16.sahl.core.featureapi.TodoWidgetSource

/** Widgets and their actions are created by the system, so Hilt dependencies come from an entry point. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun preferences(): UserPreferencesRepository
    fun todoWidgetSource(): TodoWidgetSource
    fun counterWidgetSource(): CounterWidgetSource
    fun habitsWidgetSource(): HabitsWidgetSource
    fun countdownWidgetSource(): CountdownWidgetSource
}

internal fun Context.widgetEntryPoint(): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)
