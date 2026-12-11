package io.github.moudjib16.sahl.feature.todo.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.core.featureapi.TodoWidgetSource
import io.github.moudjib16.sahl.feature.todo.TodoFeature
import io.github.moudjib16.sahl.feature.todo.data.TodoBackup
import io.github.moudjib16.sahl.feature.todo.data.TodoSearchSource
import io.github.moudjib16.sahl.feature.todo.data.TodoWidgetData

@Module
@InstallIn(SingletonComponent::class)
internal abstract class TodoFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: TodoFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: TodoBackup): BackupContributor

    @Binds
    @IntoSet
    abstract fun bindSearch(source: TodoSearchSource): SearchSource

    @Binds
    abstract fun bindWidget(source: TodoWidgetData): TodoWidgetSource
}
