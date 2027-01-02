package com.lumi.data.repository

import com.lumi.data.crypto.CryptoManager
import com.lumi.data.local.db.CycleDao
import com.lumi.data.local.db.CycleEntryEntity
import com.lumi.data.local.prefs.PreferencesDataSource
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.CYCLE_LENGTH
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.LAST_PERIOD_START
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PERIOD_LENGTH
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.REGULARITY
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.FlowLevel
import com.lumi.domain.model.Regularity
import com.lumi.domain.repository.CycleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CycleRepositoryImpl @Inject constructor(
    private val cycleDao: CycleDao,
    private val preferences: PreferencesDataSource,
    private val crypto: CryptoManager,
    private val cloudSync: com.lumi.domain.sync.CloudSync
) : CycleRepository {

    /**
     * The one copy of her cycle entries in the process.
     *
     * Every screen that showed them ran its own query and its own decryption of the rows, so a tab
     * switch paid for the same work again. Kept here and shared, the query runs once and stays warm
     * for a while after the last screen stops looking, which is exactly the gap a tab switch sits in.
     */
    private val entries: StateFlow<List<CycleEntry>> = cycleDao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .stateIn(com.lumi.data.DataScope.scope, SharingStarted.WhileSubscribed(30_000), emptyList())

    override fun observeEntries(): Flow<List<CycleEntry>> = entries

    override fun observeSettings(): Flow<CycleSettings> = preferences.data.map { prefs ->
        CycleSettings(
            averageCycleLength = prefs[CYCLE_LENGTH]?.toIntOrNull(),
            periodLength = prefs[PERIOD_LENGTH]?.toIntOrNull(),
            regularity = runCatching { Regularity.valueOf(prefs[REGULARITY] ?: "UNSURE") }
                .getOrDefault(Regularity.UNSURE),
            lastPeriodStart = prefs[LAST_PERIOD_START]?.let { value ->
                runCatching { LocalDate.parse(value) }.getOrNull()
            }
        )
    }

    override suspend fun addPeriodStart(date: LocalDate) {
        if (date.isAfter(LocalDate.now())) return
        // Two records on one day are one period. Counting it twice used to inflate the count and
        // put a zero-day gap into the history, which is how a duplicate became a wrong cycle.
        if (cycleDao.countOn(date.toEpochDay()) > 0) return
        val now = System.currentTimeMillis()
        val id = cycleDao.insert(
            CycleEntryEntity(startEpochDay = date.toEpochDay(), createdAtMillis = now)
        )
        preferences.edit { prefs -> prefs[LAST_PERIOD_START] = date.toString() }
        // Server copy is best effort; the phone keeps the record either way.
        cloudSync.cycleEntrySaved(
            CycleEntry(id = id, startDate = date, createdAtMillis = now)
        )
    }

    override suspend fun updateEntry(entry: CycleEntry): Boolean {
        // A period cannot start tomorrow: a future date is refused, not saved and not silently
        // replaced with something else, so the screen can say so.
        if (entry.startDate.isAfter(LocalDate.now())) return false
        // An end date before the start date is not a period; it is dropped, not saved.
        val end = entry.endDate?.takeIf { !it.isBefore(entry.startDate) }
        val notes = entry.notes?.takeIf { it.isNotBlank() }
        cycleDao.updateDetails(
            id = entry.id,
            startEpochDay = entry.startDate.toEpochDay(),
            endEpochDay = end?.toEpochDay(),
            flow = entry.flow?.id,
            spotting = entry.spotting,
            notesCipher = notes?.let { crypto.encrypt(it) }
        )
        // The estimate reads its start from preferences, so an edited date has to land there too.
        val latest = cycleDao.latestByStart()
        if (latest?.id == entry.id) {
            preferences.edit { prefs ->
                prefs[LAST_PERIOD_START] = entry.startDate.toString()
            }
        }
        cloudSync.cycleEntrySaved(entry.copy(endDate = end))
        return true
    }

    override suspend fun deleteEntry(id: Long) {
        val removed = cycleDao.byId(id)
        cycleDao.delete(id)
        val latest = cycleDao.latest()
        preferences.edit { prefs ->
            if (latest == null) {
                prefs.remove(LAST_PERIOD_START)
            } else {
                prefs[LAST_PERIOD_START] = LocalDate.ofEpochDay(latest.startEpochDay).toString()
            }
        }
        removed?.let { cloudSync.cycleEntryDeleted(LocalDate.ofEpochDay(it.startEpochDay)) }
    }

    override suspend fun saveSettings(settings: CycleSettings) {
        preferences.edit { prefs ->
            val length = settings.averageCycleLength
            val period = settings.periodLength
            if (length == null) prefs.remove(CYCLE_LENGTH) else prefs[CYCLE_LENGTH] = length.toString()
            if (period == null) prefs.remove(PERIOD_LENGTH) else prefs[PERIOD_LENGTH] = period.toString()
            prefs[REGULARITY] = settings.regularity.name
            val start = settings.lastPeriodStart
            if (start == null) prefs.remove(LAST_PERIOD_START) else prefs[LAST_PERIOD_START] = start.toString()
        }
        cloudSync.cycleSettingsChanged(settings)
    }

    private fun CycleEntryEntity.toDomain(): CycleEntry = CycleEntry(
        id = id,
        startDate = LocalDate.ofEpochDay(startEpochDay),
        createdAtMillis = createdAtMillis,
        endDate = endEpochDay?.let { LocalDate.ofEpochDay(it) },
        flow = FlowLevel.fromId(flow),
        spotting = spotting,
        notes = notesCipher?.let { crypto.decrypt(it) }
    )
}
