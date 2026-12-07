package io.github.moudjib16.sahl.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

// Features read the time through an injected Clock so tests can fix it; the app provides the real one.
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
