package io.github.moudjib16.sahl.feature.budget.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.FeatureIntentHandler
import io.github.moudjib16.sahl.feature.budget.BudgetFeature
import io.github.moudjib16.sahl.feature.budget.BudgetIntentHandler
import io.github.moudjib16.sahl.feature.budget.data.BudgetBackup

@Module
@InstallIn(SingletonComponent::class)
internal abstract class BudgetFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindFeature(feature: BudgetFeature): AppFeature

    @Binds
    @IntoSet
    abstract fun bindBackup(backup: BudgetBackup): BackupContributor

    @Binds
    @IntoSet
    abstract fun bindIntentHandler(handler: BudgetIntentHandler): FeatureIntentHandler
}
