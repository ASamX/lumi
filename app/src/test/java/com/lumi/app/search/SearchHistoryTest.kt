package com.lumi.app.search

import com.lumi.domain.search.SearchHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The search box keeps the words she typed, on this phone, and never a query that found a line of
 * her journal. That list is the only part of search that outlives the moment.
 */
class SearchHistoryTest {

    @Test
    fun aJournalQueryIsNeverRemembered() {
        val kept = SearchHistory.remember(listOf("tea"), "bleeding after the tablet", fromJournal = true)
        assertEquals(listOf("tea"), kept)
    }

    @Test
    fun anOrdinaryQueryGoesOnTop() {
        val kept = SearchHistory.remember(listOf("tea", "soup"), "headache")
        assertEquals(listOf("headache", "tea", "soup"), kept)
    }

    @Test
    fun theSameQueryMovesUpInsteadOfAppearingTwice() {
        val kept = SearchHistory.remember(listOf("tea", "soup", "headache"), "soup")
        assertEquals(listOf("soup", "tea", "headache"), kept)
    }

    @Test
    fun theListNeverGrowsPastSix() {
        val full = listOf("a1", "a2", "a3", "a4", "a5", "a6")
        val kept = SearchHistory.remember(full, "new")
        assertEquals(SearchHistory.MAX, kept.size)
        assertEquals("new", kept.first())
        assertTrue("the oldest one falls off", "a6" !in kept)
    }

    @Test
    fun aTapThatIsNotASearchIsNotKept() {
        assertEquals(emptyList<String>(), SearchHistory.remember(emptyList(), "a"))
        assertEquals(listOf("tea"), SearchHistory.remember(listOf("tea"), "   "))
    }

    @Test
    fun theWordsAreTrimmedBeforeTheyAreKept() {
        assertEquals(listOf("headache"), SearchHistory.remember(emptyList(), "  headache  "))
    }
}
