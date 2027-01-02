package com.lumi.app

import android.content.Context
import com.lumi.domain.diagnostics.CrashStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** The app's own crash file, behind the domain interface the screens are allowed to see. */
@Singleton
class CrashStoreImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : CrashStore {
    override fun lastTrace(): String? = CrashLog.last(context)
    override fun clear() = CrashLog.clear(context)
}
