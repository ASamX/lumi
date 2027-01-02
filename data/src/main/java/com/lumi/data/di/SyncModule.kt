package com.lumi.data.di

import com.lumi.data.sync.FirestoreCloudSync
import com.lumi.domain.sync.CloudSync
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    @Singleton
    abstract fun bindCloudSync(impl: FirestoreCloudSync): CloudSync
}
