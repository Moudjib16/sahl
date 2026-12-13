package io.github.moudjib16.sahl.feature.subscriptions.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.feature.subscriptions.SubscriptionsFeature
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsBackup
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsSearchSource

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SubscriptionsFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: SubscriptionsFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: SubscriptionsBackup): BackupContributor

    @Binds
    @IntoSet
    abstract fun bindSearch(source: SubscriptionsSearchSource): SearchSource
}
