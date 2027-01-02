package com.lumi.domain.search

import kotlinx.coroutines.flow.Flow

/** What a result is, so the screen can group them and say where each came from. */
enum class SearchKind { RECIPE, INGREDIENT, JOURNAL, ACTIVITY, ARTICLE }

/**
 * One result.
 *
 * [privateToPhone] is true for anything that came out of her journal. The screen uses it to say,
 * on the row itself, that this match was found on the phone and was never sent anywhere.
 */
data class SearchHit(
    val kind: SearchKind,
    val title: String,
    val subtitle: String,
    /** The id the screen opens: a recipe, an article, a journal entry. */
    val targetId: String,
    val privateToPhone: Boolean = false
)

/**
 * One search box over everything she has.
 *
 * It runs entirely on the phone: there is no remote index, and the journal part of it has no
 * network path at all. A search that leaves the device would turn a private diary into a query
 * someone else can read.
 */
interface SearchRepository {
    /**
     * @param includeJournal whether her journal may answer. Decided by AppLockRules, not here:
     * a locked app must not surface journal hits even when the toggle is on.
     */
    fun search(query: String, includeJournal: Boolean): Flow<List<SearchHit>>
}
