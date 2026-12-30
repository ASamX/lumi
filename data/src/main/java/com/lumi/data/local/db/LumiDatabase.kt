package com.lumi.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CycleEntryEntity::class, CheckInEntity::class, JournalEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LumiDatabase : RoomDatabase() {
    abstract fun cycleDao(): CycleDao
    abstract fun checkInDao(): CheckInDao
    abstract fun journalDao(): JournalDao
}
