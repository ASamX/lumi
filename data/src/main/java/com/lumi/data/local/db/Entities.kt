package com.lumi.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cycle_entries")
data class CycleEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startEpochDay: Long,
    val createdAtMillis: Long,
    /** The day she said it ended, or null while it is open or she did not say. */
    val endEpochDay: Long? = null,
    val flow: String? = null,
    val spotting: Boolean = false,
    /** Her own words about this period, encrypted on the phone and never uploaded. */
    val notesCipher: String? = null
)

@Entity(tableName = "check_ins")
data class CheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val mood: String,
    val noteCipher: String?,
    val createdAtMillis: Long,
    /** "cramps:3,headache:1" — fixed and small, so it needs no second table. */
    val symptoms: String = "",
    val energy: Int? = null,
    val sleep: Int? = null
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAtMillis: Long,
    val titleCipher: String,
    val bodyCipher: String,
    /** Mood id, or empty when she did not pick one. */
    val mood: String = "",
    /** Comma-separated tags, encrypted with the rest of the entry. */
    val tagsCipher: String = "",
    val noteCipher: String? = null
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromLumi: Boolean,
    /** Encrypted on the phone, with the same key that protects the journal. */
    val textCipher: String,
    val atMillis: Long,
    val state: String
)

/**
 * One memory she was shown and tapped to keep. The label is the exact wording she approved,
 * encrypted with the journal key, because a food she likes is as private as anything else.
 */
@Entity(tableName = "lumi_memory")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val type: String,
    val labelCipher: String,
    val source: String,
    val sensitivity: String,
    val createdAt: Long,
    val lastConfirmedAt: Long,
    val expiresAt: Long?
)

/** A deleted memory's id, so the same fact cannot come back on its own. */
@Entity(tableName = "lumi_memory_tombstone")
data class MemoryTombstoneEntity(
    @PrimaryKey val id: String,
    val at: Long
)
