package com.repwise.app.di

import android.content.Context
import androidx.room.Room
import com.repwise.app.data.db.AppDatabase
import com.repwise.app.domain.model.HealthDataSource
import com.repwise.app.domain.model.NoopHealthDataSource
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
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    /** Wearable / Health Connect seam: swap for a real implementation in a later release. */
    @Provides
    @Singleton
    fun healthDataSource(): HealthDataSource = NoopHealthDataSource
}
