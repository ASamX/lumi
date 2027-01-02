package com.lumi.app.checkin

import com.lumi.domain.scheduling.CheckInScheduling
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CheckInModule {

    @Binds
    @Singleton
    abstract fun bindCheckInScheduling(impl: CheckInScheduler): CheckInScheduling
}
