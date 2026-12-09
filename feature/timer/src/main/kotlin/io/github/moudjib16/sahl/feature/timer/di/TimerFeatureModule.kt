package io.github.moudjib16.sahl.feature.timer.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.feature.timer.TimerFeature
import io.github.moudjib16.sahl.feature.timer.alarm.AlarmScheduler
import io.github.moudjib16.sahl.feature.timer.alarm.AndroidAlarmScheduler
import io.github.moudjib16.sahl.feature.timer.alarm.AndroidTimerNotifier
import io.github.moudjib16.sahl.feature.timer.alarm.TimerNotifier
import io.github.moudjib16.sahl.feature.timer.data.TimerBackup

@Module
@InstallIn(SingletonComponent::class)
internal abstract class TimerFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: TimerFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: TimerBackup): BackupContributor

    @Binds
    abstract fun bindAlarmScheduler(scheduler: AndroidAlarmScheduler): AlarmScheduler

    @Binds
    abstract fun bindNotifier(notifier: AndroidTimerNotifier): TimerNotifier
}
