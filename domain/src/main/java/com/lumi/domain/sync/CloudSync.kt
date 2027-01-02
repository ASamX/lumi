package com.lumi.domain.sync

import com.lumi.domain.model.CheckInDraft
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.UserPreferences
import java.time.LocalDate

/**
 * Copies the records that belong to the account to the server, in the background.
 *
 * Every call is fire-and-forget and must never throw: the phone is the source of truth while
 * she is offline, so a failed upload changes nothing on the device and is retried the next
 * time the same record changes.
 *
 * What is deliberately absent: journal entries, the free-text note on a check-in, and the note
 * on a period. Those are encrypted on the phone with a key that never leaves it, so they have
 * no method here and no path on the server.
 */
interface CloudSync {
    fun cycleEntrySaved(entry: CycleEntry)
    fun cycleEntryDeleted(date: LocalDate)
    fun cycleSettingsChanged(settings: CycleSettings)
    fun checkInSaved(draft: CheckInDraft)
    fun preferencesChanged(preferences: UserPreferences)
    fun profileNameChanged(name: String)
}

/** Used where no account is available, so callers never have to null-check. */
object NoOpCloudSync : CloudSync {
    override fun cycleEntrySaved(entry: CycleEntry) = Unit
    override fun cycleEntryDeleted(date: LocalDate) = Unit
    override fun cycleSettingsChanged(settings: CycleSettings) = Unit
    override fun checkInSaved(draft: CheckInDraft) = Unit
    override fun preferencesChanged(preferences: UserPreferences) = Unit
    override fun profileNameChanged(name: String) = Unit
}
