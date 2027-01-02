package com.lumi.domain.privacy

import kotlinx.coroutines.flow.Flow

/**
 * Everything she can do with what Lumi holds: read it, take a copy of it, and delete it.
 *
 * The screen that shows this is only honest if the numbers on it are the real ones and the
 * buttons below it do the thing they say, so both live here rather than in the screen.
 */
interface DataControl {

    /** What is on this phone right now, counted. */
    fun observeSummary(): Flow<DataSummary>

    /**
     * Every record and every setting on this phone, as one readable text file, in the language
     * the app is in. Journal words are included because this is her own copy of her own record.
     * The words for a mood and a symptom come in from the app, so there is one place they live.
     */
    suspend fun export(labels: ExportLabels): String

    /**
     * Deletes every record and every setting on this phone. The account itself stays, and so
     * does the copy of the records that belongs to it.
     */
    suspend fun deleteLocalData()
}

/** The counts the privacy screen prints, so it never guesses at what is here. */
data class DataSummary(
    val periods: Int = 0,
    val checkIns: Int = 0,
    val journal: Int = 0,
    val memories: Int = 0
)
