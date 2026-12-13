package io.github.moudjib16.sahl.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.backup.PreferencesBackup
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import io.github.moudjib16.sahl.navigation.AppFeatureLinks
import java.time.Clock

// Features read the time through an injected Clock so tests can fix it; the app provides the real one.
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()

    @Provides
    @IntoSet
    fun providePreferencesBackup(backup: PreferencesBackup): BackupContributor = backup

    @Provides
    fun provideFeatureLinks(links: AppFeatureLinks): FeatureLinks = links
}
