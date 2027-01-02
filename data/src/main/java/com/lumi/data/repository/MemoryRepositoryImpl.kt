package com.lumi.data.repository

import com.lumi.data.crypto.CryptoManager
import com.lumi.data.local.db.MemoryDao
import com.lumi.data.local.db.MemoryEntity
import com.lumi.data.local.db.MemoryTombstoneEntity
import com.lumi.domain.memory.MemoryDraft
import com.lumi.domain.memory.MemoryRecord
import com.lumi.domain.memory.MemorySensitivity
import com.lumi.domain.memory.MemorySource
import com.lumi.domain.memory.MemoryStore
import com.lumi.domain.memory.MemoryType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Memory on the phone, encrypted, and hers to delete.
 *
 * The only writer is [confirm], which takes a card she tapped, so a fact she merely mentioned can
 * never become a memory. A delete leaves a tombstone, and the tombstone is what stops the same
 * fact from being captured again by accident.
 */
@Singleton
class MemoryRepositoryImpl @Inject constructor(
    private val dao: MemoryDao,
    private val crypto: CryptoManager
) : MemoryStore {

    override suspend fun all(): List<MemoryRecord> = dao.all().mapNotNull { entity ->
        val label = runCatching { crypto.decrypt(entity.labelCipher) }.getOrNull() ?: return@mapNotNull null
        val type = MemoryType.entries.firstOrNull { it.name == entity.type } ?: return@mapNotNull null
        val source = MemorySource.entries.firstOrNull { it.name == entity.source } ?: return@mapNotNull null
        val sensitivity = MemorySensitivity.entries.firstOrNull { it.name == entity.sensitivity }
            ?: MemorySensitivity.ORDINARY
        MemoryRecord(
            id = entity.id,
            type = type,
            label = label,
            source = source,
            sensitivity = sensitivity,
            createdAt = entity.createdAt,
            lastConfirmedAt = entity.lastConfirmedAt,
            expiresAt = entity.expiresAt
        )
    }

    override suspend fun confirm(draft: MemoryDraft, at: Long): MemoryRecord? {
        // A tombstoned fact never comes back unless she asks for it explicitly, and an explicit
        // ask clears the tombstone first.
        if (dao.tombstoneCount(draft.id) > 0) return null
        val record = MemoryRecord(
            id = draft.id,
            type = draft.type,
            label = draft.label,
            source = draft.source,
            sensitivity = draft.sensitivity,
            createdAt = at,
            lastConfirmedAt = at,
            expiresAt = if (draft.type == MemoryType.TOPIC_BOOKMARK) at + FOURTEEN_DAYS else null
        )
        dao.upsert(
            MemoryEntity(
                id = record.id,
                type = record.type.name,
                labelCipher = crypto.encrypt(record.label),
                source = record.source.name,
                sensitivity = record.sensitivity.name,
                createdAt = record.createdAt,
                lastConfirmedAt = record.lastConfirmedAt,
                expiresAt = record.expiresAt
            )
        )
        return record
    }

    override suspend fun forget(id: String, at: Long) {
        dao.delete(id)
        dao.tombstone(MemoryTombstoneEntity(id = id, at = at))
    }

    override suspend fun forgetAll(at: Long) {
        val ids = dao.all().map { it.id }
        dao.clear()
        ids.forEach { dao.tombstone(MemoryTombstoneEntity(id = it, at = at)) }
    }

    override suspend fun isForgotten(id: String): Boolean = dao.tombstoneCount(id) > 0

    private companion object {
        const val FOURTEEN_DAYS = 14L * 24L * 60L * 60L * 1000L
    }
}
