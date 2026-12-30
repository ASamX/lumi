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
            averageCycleLength = prefs[CYCLE_LENGTH]?.toIntOrNull() ?: 28,
            periodLength = prefs[PERIOD_LENGTH]?.toIntOrNull() ?: 5,
            regularity = runCatching { Regularity.valueOf(prefs[REGULARITY] ?: "UNSURE") }
                .getOrDefault(Regularity.UNSURE),
            lastPeriodStart = prefs[LAST_PERIOD_START]?.let { value ->
                runCatching { LocalDate.parse(value) }.getOrNull()
            }
        )
    }

    override suspend fun addPeriodStart(date: LocalDate) {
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
    }

    override suspend fun saveSettings(settings: CycleSettings) {
        preferences.edit { prefs ->
            prefs[CYCLE_LENGTH] = settings.averageCycleLength.toString()
            prefs[PERIOD_LENGTH] = settings.periodLength.toString()
            prefs[REGULARITY] = settings.regularity.name
            settings.lastPeriodStart?.let { prefs[LAST_PERIOD_START] = it.toString() }
        }
    }
}
