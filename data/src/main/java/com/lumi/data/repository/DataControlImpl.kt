package com.lumi.data.repository

import com.lumi.data.local.LocalDataWiper
import com.lumi.domain.auth.AuthRepository
import com.lumi.domain.memory.MemoryStore
import com.lumi.domain.privacy.DataControl
import com.lumi.domain.privacy.DataExport
import com.lumi.domain.privacy.DataSummary
import com.lumi.domain.privacy.ExportLabels
import com.lumi.domain.repository.CheckInRepository
import com.lumi.domain.repository.CycleRepository
import com.lumi.domain.repository.JournalRepository
import com.lumi.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads, exports and deletes what Lumi holds.
 *
 * Everything here goes through the same repositories the screens read, so the export carries
 * the same words she sees and the counts are the counts of the real rows.
 */
@Singleton
class DataControlImpl @Inject constructor(
    private val cycleRepository: CycleRepository,
    private val checkInRepository: CheckInRepository,
    private val journalRepository: JournalRepository,
    private val memoryStore: MemoryStore,
    private val preferencesRepository: PreferencesRepository,
    private val authRepository: AuthRepository,
    private val wiper: LocalDataWiper
) : DataControl {

    override fun observeSummary(): Flow<DataSummary> = combine(
        cycleRepository.observeEntries(),
        checkInRepository.observeAll(),
        journalRepository.observeAll()
    ) { cycles, checkIns, journal ->
        DataSummary(
            periods = cycles.size,
            checkIns = checkIns.size,
            journal = journal.size
        )
    }

    override suspend fun export(labels: ExportLabels): String {
        val periods = cycleRepository.observeEntries().first()
        val checkIns = checkInRepository.observeAll().first()
        val preferences = preferencesRepository.observe().first()
        val user = runCatching { authRepository.currentUser.first() }.getOrNull()
        val memories = runCatching { memoryStore.all().size }.getOrDefault(0)
        return DataExport.build(
            labels = labels,
            now = Instant.now(),
            zone = ZoneId.systemDefault(),
            name = user?.displayName,
            email = user?.email,
            periods = periods,
            checkIns = checkIns,
            memories = memories,
            preferences = preferences
        )
    }

    override suspend fun deleteLocalData() {
        wiper.clearLocalData()
    }
}
