package com.lumi.data.di

import android.content.Context
import androidx.room.Room
import com.lumi.data.local.db.CheckInDao
import com.lumi.data.local.db.CycleDao
import com.lumi.data.local.db.JournalDao
import com.lumi.data.local.db.LumiDatabase
import com.lumi.data.repository.CheckInRepositoryImpl
import com.lumi.data.repository.CycleRepositoryImpl
import com.lumi.data.repository.JournalRepositoryImpl
import com.lumi.data.repository.NourishRepositoryImpl
import com.lumi.data.repository.PreferencesRepositoryImpl
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.CycleRepository
import com.lumi.domain.repository.JournalRepository
import com.lumi.domain.repository.NourishRepository
import com.lumi.domain.repository.PreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindCycleRepository(impl: CycleRepositoryImpl): CycleRepository

    @Binds
    abstract fun bindCheckInRepository(impl: CheckInRepositoryImpl): CheckInRepository

    @Binds
    abstract fun bindJournalRepository(impl: JournalRepositoryImpl): JournalRepository

    @Binds
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    abstract fun bindNourishRepository(impl: NourishRepositoryImpl): NourishRepository

    companion object {

        @Provides
        @Singleton
        fun provideDatabase(@ApplicationContext context: Context): LumiDatabase =
            Room.databaseBuilder(context, LumiDatabase::class.java, "lumi.db")
                .fallbackToDestructiveMigration()
                .build()

        @Provides
        fun provideCycleDao(database: LumiDatabase): CycleDao = database.cycleDao()

        @Provides
        fun provideCheckInDao(database: LumiDatabase): CheckInDao = database.checkInDao()

        @Provides
        fun provideJournalDao(database: LumiDatabase): JournalDao = database.journalDao()
    }
}
