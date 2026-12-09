package io.github.moudjib16.sahl.feature.shopping.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.shopping.R
import io.github.moudjib16.sahl.feature.shopping.data.SeedDefaultList
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingDao
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object ShoppingDataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ShoppingDatabase =
        Room.databaseBuilder(context, ShoppingDatabase::class.java, "shopping.db")
            .addCallback(SeedDefaultList(context.getString(R.string.shopping_default_list)))
            .build()

    @Provides
    fun provideShoppingDao(database: ShoppingDatabase): ShoppingDao = database.shoppingDao()
}
