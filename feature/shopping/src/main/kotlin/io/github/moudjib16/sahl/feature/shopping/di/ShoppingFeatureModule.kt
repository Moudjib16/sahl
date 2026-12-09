package io.github.moudjib16.sahl.feature.shopping.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingBackup

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ShoppingFeatureModule {
    @Binds
    @IntoSet
    abstract fun bindBackup(backup: ShoppingBackup): BackupContributor
}
