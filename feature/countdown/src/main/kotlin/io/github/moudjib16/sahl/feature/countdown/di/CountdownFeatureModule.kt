package io.github.moudjib16.sahl.feature.countdown.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.CountdownWidgetSource
import io.github.moudjib16.sahl.feature.countdown.CountdownFeature
import io.github.moudjib16.sahl.feature.countdown.data.CountdownBackup
import io.github.moudjib16.sahl.feature.countdown.data.CountdownWidgetData

@Module
@InstallIn(SingletonComponent::class)
internal abstract class CountdownFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: CountdownFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: CountdownBackup): BackupContributor

    @Binds
    abstract fun bindWidget(widget: CountdownWidgetData): CountdownWidgetSource
}
