package com.lumi.domain.search

/**
 * The list under the search box, «آخر ما دوّرتي عليه».
 *
 * It is a list of words she typed, and it is the one place on the search screen that could hold
 * something she did not mean to leave there. A query that found a line of her journal is exactly
 * that: keeping it would put a piece of her private life on a screen the journal toggle exists to
 * keep it off. So a journal hit is never remembered, and what is remembered is only ever the
 * words she typed, on this phone, until she clears it.
 */
object SearchHistory {

    /** How many she can see. Enough to be useful, few enough to read at a glance. */
    const val MAX = 6

    /** A single letter is not a search; it is a tap that has not finished. */
    private const val MIN_LENGTH = 2

    fun remember(current: List<String>, query: String, fromJournal: Boolean = false): List<String> {
        val clean = query.trim()
        if (clean.length < MIN_LENGTH) return current
        if (fromJournal) return current
        return (listOf(clean) + current.filterNot { it == clean }).take(MAX)
    }
}
