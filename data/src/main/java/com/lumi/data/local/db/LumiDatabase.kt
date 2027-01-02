package com.lumi.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CycleEntryEntity::class, CheckInEntity::class, JournalEntryEntity::class, ChatMessageEntity::class, MemoryEntity::class, MemoryTombstoneEntity::class],
    version = 6,
    exportSchema = true
)
abstract class LumiDatabase : RoomDatabase() {
    abstract fun cycleDao(): CycleDao
    abstract fun checkInDao(): CheckInDao
    abstract fun journalDao(): JournalDao
    abstract fun chatDao(): ChatDao
    abstract fun memoryDao(): MemoryDao
}
