package com.lumi.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CycleDao {

    @Query("SELECT * FROM cycle_entries ORDER BY startEpochDay ASC")
    fun observeAll(): Flow<List<CycleEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CycleEntryEntity): Long

    @Query("DELETE FROM cycle_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM cycle_entries ORDER BY startEpochDay DESC LIMIT 1")
    suspend fun latest(): CycleEntryEntity?

    @Query("SELECT * FROM cycle_entries WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): CycleEntryEntity?

    @Query("SELECT COUNT(*) FROM cycle_entries")
    suspend fun count(): Int

    /** How many records already start on this day: a duplicate is merged, not counted twice. */
    @Query("SELECT COUNT(*) FROM cycle_entries WHERE startEpochDay = :epochDay")
    suspend fun countOn(epochDay: Long): Int

    /**
     * What she can change on a recorded period: the start date, the end date, flow, spotting and
     * her note. The start date is here because she can correct it herself; what never rewrites a
     * recorded date is a recalculation, and that path does not come through this query.
     */
    @Query(
        "UPDATE cycle_entries SET startEpochDay = :startEpochDay, endEpochDay = :endEpochDay, " +
            "flow = :flow, spotting = :spotting, notesCipher = :notesCipher WHERE id = :id"
    )
    suspend fun updateDetails(
        id: Long,
        startEpochDay: Long,
        endEpochDay: Long?,
        flow: String?,
        spotting: Boolean,
        notesCipher: String?
    )

    @Query("SELECT * FROM cycle_entries ORDER BY startEpochDay DESC LIMIT 1")
    suspend fun latestByStart(): CycleEntryEntity?
}

@Dao
interface CheckInDao {

    @Query("SELECT * FROM check_ins WHERE epochDay = :epochDay ORDER BY createdAtMillis DESC LIMIT 1")
    fun observeForDay(epochDay: Long): Flow<CheckInEntity?>

    @Query("SELECT * FROM check_ins WHERE epochDay = :epochDay ORDER BY createdAtMillis DESC LIMIT 1")
    suspend fun forDay(epochDay: Long): CheckInEntity?

    @Query("SELECT * FROM check_ins ORDER BY createdAtMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins WHERE epochDay BETWEEN :fromEpochDay AND :toEpochDay ORDER BY epochDay ASC")
    fun observeRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<CheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CheckInEntity): Long

    /** One check-in per day, so saving again replaces that day instead of stacking a second one. */
    @Query("DELETE FROM check_ins WHERE epochDay = :epochDay")
    suspend fun deleteForDay(epochDay: Long)

    @Query("SELECT COUNT(*) FROM check_ins WHERE epochDay = :epochDay")
    suspend fun countForDay(epochDay: Long): Int
}

@Dao
interface JournalDao {

    @Query("SELECT * FROM journal_entries ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: JournalEntryEntity): Long

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ChatDao {

    @Query("SELECT * FROM chat_messages ORDER BY atMillis DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clear()
}

@Dao
interface MemoryDao {

    @Query("SELECT * FROM lumi_memory ORDER BY lastConfirmedAt DESC")
    suspend fun all(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MemoryEntity)

    @Query("DELETE FROM lumi_memory WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM lumi_memory")
    suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun tombstone(entity: MemoryTombstoneEntity)

    @Query("SELECT COUNT(*) FROM lumi_memory_tombstone WHERE id = :id")
    suspend fun tombstoneCount(id: String): Int

    @Query("SELECT id FROM lumi_memory_tombstone")
    suspend fun tombstones(): List<String>

    @Query("DELETE FROM lumi_memory_tombstone")
    suspend fun clearTombstones()
}
