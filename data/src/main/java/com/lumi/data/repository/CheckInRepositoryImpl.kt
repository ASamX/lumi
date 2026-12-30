package com.lumi.data.repository

import com.lumi.data.crypto.CryptoManager
import com.lumi.data.local.db.CheckInDao
import com.lumi.data.local.db.CheckInEntity
import com.lumi.domain.model.CheckIn
import com.lumi.domain.model.Mood
import com.lumi.domain.repository.CheckInRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CheckInRepositoryImpl @Inject constructor(
    private val checkInDao: CheckInDao,
    private val crypto: CryptoManager
) : CheckInRepository {

    override fun observeToday(date: LocalDate): Flow<CheckIn?> =
        checkInDao.observeForDay(date.toEpochDay()).map { it?.toDomain() }

    override fun observeRecent(limit: Int): Flow<List<CheckIn>> =
        checkInDao.observeRecent(limit).map { rows -> rows.mapNotNull { it.toDomain() } }

    override suspend fun save(mood: Mood, note: String?) {
        val today = LocalDate.now()
        checkInDao.insert(
            CheckInEntity(
                epochDay = today.toEpochDay(),
                mood = mood.id,
                noteCipher = note?.takeIf { it.isNotBlank() }?.let { crypto.encrypt(it) },
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    private fun CheckInEntity.toDomain(): CheckIn? {
        val parsed = Mood.fromId(mood) ?: return null
        return CheckIn(
            id = id,
            date = LocalDate.ofEpochDay(epochDay),
            mood = parsed,
            note = noteCipher?.let { crypto.decrypt(it) },
            createdAtMillis = createdAtMillis
        )
    }
}
