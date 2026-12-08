package io.github.moudjib16.sahl.feature.todo.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.feature.todo.TodoFeature
import io.github.moudjib16.sahl.feature.todo.data.TodoBackup

@Module
@InstallIn(SingletonComponent::class)
internal abstract class TodoFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: TodoFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: TodoBackup): BackupContributor
}
