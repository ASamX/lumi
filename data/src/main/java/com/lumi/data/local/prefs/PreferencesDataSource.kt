package com.lumi.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

private val Context.lumiDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumi_prefs")

@Singleton
class PreferencesDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {

    val data: Flow<Preferences> = context.lumiDataStore.data

    suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.lumiDataStore.edit { block(it) }
    }

    companion object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val FAVOURITES = stringSetPreferencesKey("favourite_ids")
        val DISLIKES = stringSetPreferencesKey("disliked_ids")
        val DIETARY = stringSetPreferencesKey("dietary")
        val ALLERGIES = stringPreferencesKey("allergies")
        val PERSONALITY = stringPreferencesKey("personality")
        val TALK_PREFERENCE = stringPreferencesKey("talk_preference")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val CYCLE_LENGTH = stringPreferencesKey("cycle_length")
        val PERIOD_LENGTH = stringPreferencesKey("period_length")
        val REGULARITY = stringPreferencesKey("regularity")
        val LAST_PERIOD_START = stringPreferencesKey("last_period_start")
    }
}
