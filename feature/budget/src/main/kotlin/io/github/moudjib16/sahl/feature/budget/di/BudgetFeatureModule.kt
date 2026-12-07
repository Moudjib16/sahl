package io.github.moudjib16.sahl.feature.budget.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.feature.budget.BudgetFeature

@Module
@InstallIn(SingletonComponent::class)
internal abstract class BudgetFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: BudgetFeature): AppFeature
}
