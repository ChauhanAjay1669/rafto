package com.rafto.app.di

import android.content.Context
import androidx.room.Room
import com.rafto.app.data.local.RaftoDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): RaftoDatabase {
        return Room.databaseBuilder(
            context,
            RaftoDatabase::class.java,
            "rafto_transport.db"
        ).fallbackToDestructiveMigration().build()
    }
}
