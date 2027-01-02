package com.lumi.data.sync

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.lumi.domain.model.CheckInDraft
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.UserPreferences
import com.lumi.domain.sync.CloudSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Writes the account's records to Firestore under users/{uid}.
 *
 * Offline-first: nothing here is on the critical path of a local write. Every upload runs in
 * its own coroutine, and any failure is caught and logged, so losing the network only means
 * the server copy is behind. The next edit of the same record writes it again.
 */
@Singleton
class FirestoreCloudSync @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val preferences: com.lumi.data.local.prefs.PreferencesDataSource
) : CloudSync {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun userDoc() = auth.currentUser?.uid?.let { uid ->
        firestore.collection("users").document(uid)
    }

    private fun upload(what: String, block: suspend (com.google.firebase.firestore.DocumentReference) -> Unit) {
        val doc = userDoc() ?: return
        scope.launch {
            // She can stop the copy at any time; when it is stopped nothing new goes up.
            if (!preferences.backupEnabled()) return@launch
            runCatching { block(doc) }
                .onFailure { Log.w(TAG, "sync of $what skipped: ${it.message}") }
        }
    }

    override fun cycleEntrySaved(entry: CycleEntry) = upload("cycle entry") { user ->
        // The dates, the flow and spotting. Her note stays encrypted on the phone.
        user.collection("cycles").document(entry.startDate.toString()).set(
            mapOf(
                "startDate" to entry.startDate.toString(),
                "startEpochDay" to entry.startDate.toEpochDay(),
                "endDate" to entry.endDate?.toString(),
                "endEpochDay" to entry.endDate?.toEpochDay(),
                "flow" to entry.flow?.id,
                "spotting" to entry.spotting,
                "updatedAt" to System.currentTimeMillis()
            ),
            SetOptions.merge()
        ).await()
    }

    override fun cycleEntryDeleted(date: LocalDate) = upload("cycle entry delete") { user ->
        user.collection("cycles").document(date.toString()).delete().await()
    }

    override fun cycleSettingsChanged(settings: CycleSettings) = upload("cycle settings") { user ->
        user.set(
            mapOf(
                "cycleLength" to settings.averageCycleLength,
                "periodLength" to settings.periodLength,
                "regularity" to settings.regularity.name,
                "lastPeriodStart" to settings.lastPeriodStart?.toString(),
                "updatedAt" to System.currentTimeMillis()
            ),
            SetOptions.merge()
        ).await()
    }

    override fun checkInSaved(draft: CheckInDraft) = upload("check-in") { user ->
        // Everything she answered except her own words, which stay encrypted on the phone.
        user.collection("checkIns").document(draft.date.toString()).set(
            mapOf(
                "date" to draft.date.toString(),
                "mood" to draft.mood.id,
                "symptoms" to draft.symptoms.map {
                    mapOf("symptom" to it.symptom.id, "severity" to it.severity)
                },
                "energy" to draft.energy,
                "sleep" to draft.sleep,
                "updatedAt" to System.currentTimeMillis()
            ),
            SetOptions.merge()
        ).await()
    }

    override fun preferencesChanged(preferences: UserPreferences) = upload("preferences") { user ->
        user.set(
            mapOf(
                "language" to preferences.language.code,
                // Whether she has already answered the opening questions: a phone that signs in
                // to this account reads it and stops asking.
                "onboardingComplete" to preferences.onboardingComplete,
                "favourites" to preferences.favouriteIds.toList(),
                "dislikes" to preferences.dislikedIds.toList(),
                "dietary" to preferences.dietary.toList(),
                "allergies" to preferences.allergies,
                "personality" to preferences.personality.name,
                "checkInSchedule" to preferences.checkInSchedule.name,
                "photoThumb" to preferences.photoThumb,
                "checkInsEnabled" to preferences.checkInsEnabled,
                "checkInSlots" to preferences.checkInSlots.map { it.name },
                "quietStartHour" to preferences.quietStartHour,
                "quietEndHour" to preferences.quietEndHour,
                "lockScreenPrivate" to preferences.lockScreenPrivate,
                "adaptiveCheckIns" to preferences.adaptiveCheckIns,
                "aiRepliesEnabled" to preferences.aiRepliesEnabled,
                "updatedAt" to System.currentTimeMillis()
            ),
            SetOptions.merge()
        ).await()
    }

    override fun profileNameChanged(name: String) = upload("profile name") { user ->
        user.set(
            mapOf("displayName" to name, "updatedAt" to System.currentTimeMillis()),
            SetOptions.merge()
        ).await()
    }

    private companion object {
        const val TAG = "LumiSync"
    }
}
