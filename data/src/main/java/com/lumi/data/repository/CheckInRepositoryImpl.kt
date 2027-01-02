package com.lumi.data.repository

import com.lumi.data.crypto.CryptoManager
import com.lumi.data.local.db.CheckInDao
import com.lumi.data.local.db.CheckInEntity
import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.CheckInDraft
import com.lumi.domain.model.Mood
import com.lumi.domain.model.Symptom
import com.lumi.domain.model.SymptomSeverity
import com.lumi.domain.repository.CheckInRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CheckInRepositoryImpl @Inject constructor(
    private val checkInDao: CheckInDao,
    private val crypto: CryptoManager,
    private val cloudSync: com.lumi.domain.sync.CloudSync
) : CheckInRepository {

    override fun observeToday(date: LocalDate): Flow<CheckIn?> = observeForDate(date)

    override fun observeForDate(date: LocalDate): Flow<CheckIn?> =
        checkInDao.observeForDay(date.toEpochDay()).map { it?.toDomain() }

    override fun observeRecent(limit: Int): Flow<List<CheckIn>> =
        checkInDao.observeRecent(limit).map { rows -> rows.mapNotNull { it.toDomain() } }

    /**
     * The one copy of every check-in in the process, shared for the same reason as the cycle
     * entries: several screens read this list and each used to query and decrypt it for itself.
     */
    private val all: StateFlow<List<CheckIn>> = checkInDao.observeAll()
        .map { rows -> rows.mapNotNull { it.toDomain() } }
        .stateIn(com.lumi.data.DataScope.scope, SharingStarted.WhileSubscribed(30_000), emptyList())

    override fun observeAll(): Flow<List<CheckIn>> = all

    override fun observeRange(from: LocalDate, to: LocalDate): Flow<List<CheckIn>> =
        checkInDao.observeRange(from.toEpochDay(), to.toEpochDay())
            .map { rows -> rows.mapNotNull { it.toDomain() } }

    override suspend fun save(draft: CheckInDraft) {
        // One check-in per day: saving again replaces that day instead of stacking a second one.
        checkInDao.deleteForDay(draft.date.toEpochDay())
        checkInDao.insert(
            CheckInEntity(
                epochDay = draft.date.toEpochDay(),
                mood = draft.mood.id,
                noteCipher = draft.note?.takeIf { it.isNotBlank() }?.let { crypto.encrypt(it) },
                createdAtMillis = System.currentTimeMillis(),
                symptoms = encodeSymptoms(draft.symptoms),
                energy = draft.energy?.let { SymptomSeverity.clamp(it) },
                sleep = draft.sleep?.let { SymptomSeverity.clamp(it) }
            )
        )
        // Mood, symptoms, energy and sleep go to her account. The note never leaves the phone.
        cloudSync.checkInSaved(draft)
    }

    private fun encodeSymptoms(symptoms: List<SymptomSeverity>): String =
        symptoms.joinToString(",") { "${it.symptom.id}:${SymptomSeverity.clamp(it.severity)}" }

    private fun parseSymptoms(stored: String): List<SymptomSeverity> =
        stored.split(',')
            .mapNotNull { part ->
                val pieces = part.split(':')
                val symptom = Symptom.fromId(pieces.getOrNull(0)?.trim())
                val severity = pieces.getOrNull(1)?.trim()?.toIntOrNull()
                if (symptom != null && severity != null) {
                    SymptomSeverity(symptom, SymptomSeverity.clamp(severity))
                } else {
                    null
                }
            }

    private fun CheckInEntity.toDomain(): CheckIn? {
        val parsed = Mood.fromId(mood) ?: return null
        return CheckIn(
            id = id,
            date = LocalDate.ofEpochDay(epochDay),
            mood = parsed,
            note = noteCipher?.let { crypto.decrypt(it) },
            createdAtMillis = createdAtMillis,
            symptoms = parseSymptoms(symptoms),
            energy = energy,
            sleep = sleep
        )
    }
}
