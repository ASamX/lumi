package com.lumi.data.sync

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.lumi.data.local.db.CheckInDao
import com.lumi.data.local.db.CheckInEntity
import com.lumi.data.local.db.CycleDao
import com.lumi.data.local.db.CycleEntryEntity
import com.lumi.data.local.prefs.PreferencesDataSource
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ALLERGIES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.CHECK_IN_SCHEDULE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.CYCLE_LENGTH
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.DIETARY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.DISLIKES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.FAVOURITES
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.LANGUAGE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.LAST_PERIOD_START
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.ONBOARDING_COMPLETE
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PERIOD_LENGTH
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PERSONALITY
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PHOTO_THUMB
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.REGULARITY
import com.lumi.domain.model.Mood
import com.lumi.domain.model.SymptomSeverity
import com.lumi.domain.sync.PreferenceRestore
import com.lumi.domain.sync.RestorableAnswers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Brings an account's records down onto a phone that has none.
 *
 * The rule is one-way and cautious: the phone is never overwritten. Cycle entries are restored
 * only when this device has no cycle entries at all, and a check-in is restored only for a day
 * this device has no check-in for. A failed read changes nothing, so being offline simply
 * means the restore happens on a later launch.
 *
 * Journal entries and check-in notes are not read here because they are not on the server.
 */
@Singleton
class CloudRestore @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val cycleDao: CycleDao,
    private val checkInDao: CheckInDao,
    private val preferences: PreferencesDataSource
) {

    suspend fun restoreIfLocalEmpty(): Int = runCatching {
        // She deleted everything on this phone on purpose. Bringing it back would undo her
        // own decision without telling her.
        if (preferences.isDeviceWiped()) return@runCatching 0
        val uid = auth.currentUser?.uid ?: return@runCatching 0
        val userDoc = firestore.collection("users").document(uid)
        var restored = 0

        if (cycleDao.count() == 0) {
            userDoc.collection("cycles").get().await().documents.forEach { doc ->
                val epochDay = doc.getLong("startEpochDay")
                    ?: doc.getString("startDate")?.let { runCatching { LocalDate.parse(it).toEpochDay() }.getOrNull() }
                if (epochDay != null) {
                    cycleDao.insert(
                        CycleEntryEntity(
                            startEpochDay = epochDay,
                            createdAtMillis = doc.getLong("updatedAt") ?: System.currentTimeMillis(),
                            endEpochDay = doc.getLong("endEpochDay"),
                            flow = doc.getString("flow"),
                            spotting = doc.getBoolean("spotting") ?: false
                        )
                    )
                    restored++
                }
            }
        }

        userDoc.collection("checkIns").get().await().documents.forEach { doc ->
            val epochDay = doc.getString("date")?.let { runCatching { LocalDate.parse(it).toEpochDay() }.getOrNull() }
            val mood = doc.getString("mood")
            if (epochDay != null && mood != null && Mood.fromId(mood) != null && checkInDao.countForDay(epochDay) == 0) {
                val symptoms = (doc.get("symptoms") as? List<*>).orEmpty()
                    .mapNotNull { raw ->
                        val entry = raw as? Map<*, *> ?: return@mapNotNull null
                        val symptom = entry["symptom"] as? String
                        val severity = (entry["severity"] as? Number)?.toInt()
                        if (symptom != null && severity != null) {
                            "$symptom:${SymptomSeverity.clamp(severity)}"
                        } else {
                            null
                        }
                    }
                    .joinToString(",")
                checkInDao.insert(
                    CheckInEntity(
                        epochDay = epochDay,
                        mood = mood,
                        noteCipher = null,
                        createdAtMillis = doc.getLong("updatedAt") ?: System.currentTimeMillis(),
                        symptoms = symptoms,
                        energy = doc.getLong("energy")?.toInt(),
                        sleep = doc.getLong("sleep")?.toInt()
                    )
                )
                restored++
            }
        }

        val doc = userDoc.get().await()
        val localPrefs = preferences.data.first()

        // Her answers come back onto a phone that has none of them, so the onboarding questions
        // are never asked a second time. A phone that already answered keeps its own answers:
        // signing in must not undo what she just said.
        val writes = PreferenceRestore.plan(
            local = localAnswers(localPrefs),
            remote = remoteAnswers(doc)
        )
        if (!writes.isEmpty) {
            preferences.edit { prefs ->
                writes.language?.let { prefs[LANGUAGE] = it }
                writes.favourites?.let { prefs[FAVOURITES] = it }
                writes.dislikes?.let { prefs[DISLIKES] = it }
                writes.dietary?.let { prefs[DIETARY] = it }
                writes.allergies?.let { prefs[ALLERGIES] = it }
                writes.personality?.let { prefs[PERSONALITY] = it }
                writes.checkInSchedule?.let { prefs[CHECK_IN_SCHEDULE] = it }
                writes.cycleLength?.let { prefs[CYCLE_LENGTH] = it.toString() }
                writes.periodLength?.let { prefs[PERIOD_LENGTH] = it.toString() }
                writes.regularity?.let { prefs[REGULARITY] = it }
                writes.lastPeriodStart?.let { prefs[LAST_PERIOD_START] = it }
                if (writes.finishOnboarding) prefs[ONBOARDING_COMPLETE] = true
            }
            restored++
        }

        // Her photo comes back only if this phone has none.
        if (localPrefs[PHOTO_THUMB] == null) {
            val remotePhoto = doc.getString("photoThumb")
            if (!remotePhoto.isNullOrBlank()) {
                preferences.edit { prefs -> prefs[PHOTO_THUMB] = remotePhoto }
                restored++
            }
        }

        restored
    }.getOrElse { error ->
        Log.w("LumiSync", "restore skipped: ${error.message}")
        0
    }
    /** What this phone already holds, in the same shape the account's copy is read into. */
    private fun localAnswers(prefs: androidx.datastore.preferences.core.Preferences) =
        RestorableAnswers(
            onboardingComplete = prefs[ONBOARDING_COMPLETE] ?: false,
            language = prefs[LANGUAGE],
            favourites = prefs[FAVOURITES] ?: emptySet(),
            dislikes = prefs[DISLIKES] ?: emptySet(),
            dietary = prefs[DIETARY] ?: emptySet(),
            allergies = prefs[ALLERGIES].orEmpty(),
            personality = prefs[PERSONALITY],
            checkInSchedule = prefs[CHECK_IN_SCHEDULE],
            cycleLength = prefs[CYCLE_LENGTH]?.toIntOrNull(),
            periodLength = prefs[PERIOD_LENGTH]?.toIntOrNull(),
            regularity = prefs[REGULARITY],
            lastPeriodStart = prefs[LAST_PERIOD_START]
        )

    /** What the account holds. Anything missing or of the wrong type is simply absent. */
    private fun remoteAnswers(doc: com.google.firebase.firestore.DocumentSnapshot): RestorableAnswers {
        fun strings(key: String): Set<String> =
            (doc.get(key) as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
        return RestorableAnswers(
            onboardingComplete = doc.getBoolean("onboardingComplete") ?: false,
            language = doc.getString("language"),
            favourites = strings("favourites"),
            dislikes = strings("dislikes"),
            dietary = strings("dietary"),
            allergies = doc.getString("allergies").orEmpty(),
            personality = doc.getString("personality"),
            checkInSchedule = doc.getString("checkInSchedule"),
            cycleLength = doc.getLong("cycleLength")?.toInt(),
            periodLength = doc.getLong("periodLength")?.toInt(),
            regularity = doc.getString("regularity"),
            lastPeriodStart = doc.getString("lastPeriodStart")
        )
    }
}
