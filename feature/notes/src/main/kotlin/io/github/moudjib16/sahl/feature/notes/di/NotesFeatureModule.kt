package io.github.moudjib16.sahl.feature.notes.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.feature.notes.NotesFeature
import io.github.moudjib16.sahl.feature.notes.data.NotesBackup

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NotesFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: NotesFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: NotesBackup): BackupContributor
}
