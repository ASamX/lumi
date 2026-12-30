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
}

@Dao
interface CheckInDao {

    @Query("SELECT * FROM check_ins WHERE epochDay = :epochDay ORDER BY createdAtMillis DESC LIMIT 1")
    fun observeForDay(epochDay: Long): Flow<CheckInEntity?>

    @Query("SELECT * FROM check_ins ORDER BY createdAtMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<CheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CheckInEntity): Long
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
