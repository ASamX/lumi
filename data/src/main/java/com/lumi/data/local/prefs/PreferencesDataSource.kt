package com.lumi.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.lumiDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumi_prefs")

@Singleton
class PreferencesDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {

    val data: Flow<Preferences> = context.lumiDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }

    suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.lumiDataStore.edit { block(it) }
    }

    /** Wipes every stored preference, for account deletion. */
    suspend fun clear() {
        context.lumiDataStore.edit { it.clear() }
    }

    /**
     * Records that this phone was wiped on purpose, so the account's copy is not pulled back
     * down on the next launch. Set after the wipe, cleared only by deleting the account.
     */
    suspend fun markDeviceWiped() {
        context.lumiDataStore.edit { it[DEVICE_WIPED] = true }
    }

    /** True unless she turned the copy to her account off. */
    suspend fun backupEnabled(): Boolean =
        context.lumiDataStore.data.catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
            .first()[BACKUP_ENABLED] ?: true

    suspend fun isDeviceWiped(): Boolean =
        context.lumiDataStore.data.catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
            .first()[DEVICE_WIPED] ?: false

    companion object {
        val LANGUAGE = stringPreferencesKey("language")
        val FAVOURITES = stringSetPreferencesKey("favourite_ids")
        val DISLIKES = stringSetPreferencesKey("disliked_ids")
        val DIETARY = stringSetPreferencesKey("dietary")
        val ALLERGIES = stringPreferencesKey("allergies")
        val PERSONALITY = stringPreferencesKey("personality")
        val CHECK_IN_SCHEDULE = stringPreferencesKey("check_in_schedule")
        val LAST_TAB = stringPreferencesKey("last_tab")
        val PHOTO_THUMB = stringPreferencesKey("photo_thumb")
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val OVERLAY_X = intPreferencesKey("overlay_x")
        val OVERLAY_Y = intPreferencesKey("overlay_y")
        val OVERLAY_HIDDEN_ON = stringPreferencesKey("overlay_hidden_on")

        // Which day the bubble last asked, and which of the day's slots it has already used, so it
        // asks once per slot and never twice for the same one.
        val OVERLAY_ASKED_ON = stringPreferencesKey("overlay_asked_on")
        val OVERLAY_ASKED_SLOTS = stringPreferencesKey("overlay_asked_slots")
        val CHECK_IN_ENABLED = booleanPreferencesKey("check_in_enabled")
        val CHECK_IN_SLOTS = stringSetPreferencesKey("check_in_slots")
        val QUIET_START = intPreferencesKey("quiet_start")
        val QUIET_END = intPreferencesKey("quiet_end")
        val LOCK_SCREEN_PRIVATE = booleanPreferencesKey("lock_screen_private")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_HASH = stringPreferencesKey("app_lock_hash")
        val APP_LOCK_SALT = stringPreferencesKey("app_lock_salt")
        val ADAPTIVE_CHECK_INS = booleanPreferencesKey("adaptive_check_ins")
        val AI_REPLIES = booleanPreferencesKey("ai_replies")
        val SEARCH_JOURNAL = booleanPreferencesKey("search_includes_journal")
        val BREATHING_SOUND = booleanPreferencesKey("breathing_sound")
        val QUIET_MODE = booleanPreferencesKey("quiet_mode")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        val THEME = stringPreferencesKey("theme")
        val FAVOURITE_RECIPES = stringSetPreferencesKey("favourite_recipes")
        val SHOPPING_LIST = stringSetPreferencesKey("shopping_list")
        val PANTRY = stringSetPreferencesKey("pantry")
        val COMFORT_KIT = stringSetPreferencesKey("comfort_kit")
        val ROBOT_COLOR = stringPreferencesKey("robot_color")
        val ROBOT_BACKGROUND = stringPreferencesKey("robot_background")
        val ROBOT_GREETING = stringPreferencesKey("robot_greeting")
        val ROBOT_NAME = stringPreferencesKey("robot_name")
        val ROBOT_ACCESSORY = stringPreferencesKey("robot_accessory")
        val ROBOT_OUTFIT = stringPreferencesKey("robot_outfit")
        val AI_CALLS_DAY = stringPreferencesKey("ai_calls_day")
        val AI_CALLS_COUNT = intPreferencesKey("ai_calls_count")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val CYCLE_LENGTH = stringPreferencesKey("cycle_length")
        val PERIOD_LENGTH = stringPreferencesKey("period_length")
        val REGULARITY = stringPreferencesKey("regularity")
        val LAST_PERIOD_START = stringPreferencesKey("last_period_start")
        val BACKUP_ENABLED = booleanPreferencesKey("backup_enabled")
        val DEVICE_WIPED = booleanPreferencesKey("device_wiped")

        /** Her questions for a doctor's visit, encrypted, and the notes she writes afterwards. */
        val VISIT_QUESTIONS = stringPreferencesKey("visit_questions")
        val VISIT_NOTES = stringPreferencesKey("visit_notes")
    }
}
