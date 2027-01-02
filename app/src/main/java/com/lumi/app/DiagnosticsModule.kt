package com.lumi.app

import com.lumi.domain.diagnostics.CrashStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DiagnosticsModule {

    @Binds
    @Singleton
    abstract fun bindCrashStore(impl: CrashStoreImpl): CrashStore
}
