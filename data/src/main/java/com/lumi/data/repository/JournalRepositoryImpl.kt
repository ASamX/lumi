package com.lumi.data.repository

import com.lumi.data.crypto.CryptoManager
import com.lumi.data.local.db.JournalDao
import com.lumi.data.local.db.JournalEntryEntity
import com.lumi.domain.model.JournalEntry
import com.lumi.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JournalRepositoryImpl @Inject constructor(
    private val journalDao: JournalDao,
    private val crypto: CryptoManager
) : JournalRepository {

    override fun observeAll(): Flow<List<JournalEntry>> =
        journalDao.observeAll().map { rows ->
            rows.map {
                JournalEntry(
                    id = it.id,
                    createdAtMillis = it.createdAtMillis,
                    title = crypto.decrypt(it.titleCipher),
                    body = crypto.decrypt(it.bodyCipher)
                )
            }
        }

    override suspend fun add(title: String, body: String): Long =
        journalDao.insert(
            JournalEntryEntity(
                createdAtMillis = System.currentTimeMillis(),
                titleCipher = crypto.encrypt(title),
                bodyCipher = crypto.encrypt(body)
            )
        )

    override suspend fun delete(id: Long) = journalDao.delete(id)
}
