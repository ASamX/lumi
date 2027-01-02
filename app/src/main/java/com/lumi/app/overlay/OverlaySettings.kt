package com.lumi.app.overlay

import com.lumi.data.local.prefs.PreferencesDataSource
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.OVERLAY_ASKED_ON
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.OVERLAY_ASKED_SLOTS
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.OVERLAY_ENABLED
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.OVERLAY_HIDDEN_ON
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.OVERLAY_X
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.OVERLAY_Y
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ROBOT_ACCESSORY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ROBOT_COLOR
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ROBOT_OUTFIT
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Where the bubble sits, whether she wants it at all, and whether she waved it away today. */
data class OverlayState(
    val enabled: Boolean = false,
    val x: Int = 24,
    val y: Int = 400,
    val hiddenOn: LocalDate? = null
) {
    fun isHiddenToday(today: LocalDate): Boolean = hiddenOn == today
}

@Singleton
class OverlaySettings @Inject constructor(
    private val preferences: PreferencesDataSource
) {

    val state: Flow<OverlayState> = preferences.data.map { prefs ->
        OverlayState(
            enabled = prefs[OVERLAY_ENABLED] ?: false,
            x = prefs[OVERLAY_X] ?: 24,
            y = prefs[OVERLAY_Y] ?: 400,
            hiddenOn = prefs[OVERLAY_HIDDEN_ON]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        )
    }

    /** The extra she put on Lumi in the app, so the bubble outside it wears the same one. */
    val accessory: Flow<String> = preferences.data.map { prefs -> prefs[ROBOT_ACCESSORY] ?: "none" }

    /** Her colour, so the bubble outside the app is the same Lumi she chose inside it. */
    val colour: Flow<String> = preferences.data.map { prefs -> prefs[ROBOT_COLOR] ?: "default" }

    /** What Lumi is wearing, so the bubble matches the app. */
    val outfit: Flow<String> = preferences.data.map { prefs -> prefs[ROBOT_OUTFIT] ?: "none" }

    suspend fun setEnabled(enabled: Boolean) {
        preferences.edit { prefs -> prefs[OVERLAY_ENABLED] = enabled }
    }

    suspend fun setPosition(x: Int, y: Int) {
        preferences.edit { prefs ->
            prefs[OVERLAY_X] = x
            prefs[OVERLAY_Y] = y
        }
    }

    /** The slots already used today, empty on a new day. */
    suspend fun askedSlots(today: LocalDate): Set<String> {
        val prefs = preferences.data.first()
        if (prefs[OVERLAY_ASKED_ON] != today.toString()) return emptySet()
        return prefs[OVERLAY_ASKED_SLOTS]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    /** Records that this slot has asked, so the same one never asks twice. */
    suspend fun markAsked(today: LocalDate, slot: String) {
        val used = askedSlots(today) + slot
        preferences.edit { prefs ->
            prefs[OVERLAY_ASKED_ON] = today.toString()
            prefs[OVERLAY_ASKED_SLOTS] = used.joinToString(",")
        }
    }

    suspend fun hideForToday(today: LocalDate) {
        preferences.edit { prefs -> prefs[OVERLAY_HIDDEN_ON] = today.toString() }
    }
}
