package com.lumi.data.repository

import com.lumi.data.local.db.CycleDao
import com.lumi.data.local.db.CycleEntryEntity
import com.lumi.data.local.prefs.PreferencesDataSource
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.CYCLE_LENGTH
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.LAST_PERIOD_START
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.PERIOD_LENGTH
import com.lumi.data.local.prefs.PreferencesDataSource.Companion.REGULARITY
import com.lumi.domain.model.CycleEntry
import com.lumi.domain.model.CycleSettings
import com.lumi.domain.model.Regularity
import com.lumi.domain.repository.CycleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CycleRepositoryImpl @Inject constructor(
    private val cycleDao: CycleDao,
    private val preferences: PreferencesDataSource
) : CycleRepository {

    override fun observeEntries(): Flow<List<CycleEntry>> =
        cycleDao.observeAll().map { rows ->
            rows.map { CycleEntry(it.id, LocalDate.ofEpochDay(it.startEpochDay), it.createdAtMillis) }
        }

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
        cycleDao.insert(
            CycleEntryEntity(
                startEpochDay = date.toEpochDay(),
                createdAtMillis = System.currentTimeMillis()
            )
        )
        preferences.edit { prefs -> prefs[LAST_PERIOD_START] = date.toString() }
    }

    override suspend fun deleteEntry(id: Long) {
        cycleDao.delete(id)
        val latest = cycleDao.latest()
        preferences.edit { prefs ->
            if (latest == null) {
                prefs.remove(LAST_PERIOD_START)
            } else {
                prefs[LAST_PERIOD_START] = LocalDate.ofEpochDay(latest.startEpochDay).toString()
            }
        }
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
    }
}
