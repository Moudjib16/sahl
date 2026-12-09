package io.github.moudjib16.sahl.feature.counter.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.feature.counter.CounterFeature
import io.github.moudjib16.sahl.feature.counter.data.CounterBackup

@Module
@InstallIn(SingletonComponent::class)
internal abstract class CounterFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: CounterFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: CounterBackup): BackupContributor
}
