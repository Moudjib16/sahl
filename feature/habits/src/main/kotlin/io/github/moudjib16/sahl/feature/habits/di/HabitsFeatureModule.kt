package io.github.moudjib16.sahl.feature.habits.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.HabitsWidgetSource
import io.github.moudjib16.sahl.feature.habits.HabitsFeature
import io.github.moudjib16.sahl.feature.habits.data.HabitsBackup
import io.github.moudjib16.sahl.feature.habits.data.HabitsWidgetData

@Module
@InstallIn(SingletonComponent::class)
internal abstract class HabitsFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: HabitsFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: HabitsBackup): BackupContributor

    @Binds
    abstract fun bindWidget(widget: HabitsWidgetData): HabitsWidgetSource
}
