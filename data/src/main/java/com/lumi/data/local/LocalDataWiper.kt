package com.lumi.data.local

import com.lumi.data.local.db.LumiDatabase
import com.lumi.data.local.prefs.PreferencesDataSource
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Everything of hers on this phone, gone in one call.
 *
 * Used when she deletes her account: the encrypted database, the journal inside it, the chat, the
 * memories, and the settings that hold her language, her photo and her choices.
 */
@Singleton
class LocalDataWiper @Inject constructor(
    private val database: LumiDatabase,
    private val preferences: PreferencesDataSource
) {
    suspend fun clearEverything() {
        database.clearAllTables()
        preferences.clear()
    }

    /**
     * Every record and every setting on this phone, gone, with the account left alone.
     *
     * The mark left behind is what stops the account's copy from being pulled back down on the
     * next launch: a delete that quietly undoes itself is worse than no delete at all.
     */
    suspend fun clearLocalData() {
        database.clearAllTables()
        preferences.clear()
        preferences.markDeviceWiped()
    }
}
