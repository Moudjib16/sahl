package io.github.moudjib16.sahl.feature.debts.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.feature.debts.DebtsFeature
import io.github.moudjib16.sahl.feature.debts.data.DebtsBackup
import io.github.moudjib16.sahl.feature.debts.data.DebtsSearchSource

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DebtsFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: DebtsFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: DebtsBackup): BackupContributor

    @Binds
    @IntoSet
    abstract fun bindSearch(source: DebtsSearchSource): SearchSource
}
