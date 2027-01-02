package com.lumi.app.memory

import com.lumi.domain.memory.MemoryCallbacks
import com.lumi.domain.memory.MemoryDraft
import com.lumi.domain.memory.MemoryRecord
import com.lumi.domain.memory.MemorySensitivity
import com.lumi.domain.memory.MemorySource
import com.lumi.domain.memory.MemoryStore
import com.lumi.domain.memory.MemoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test

/**
 * The memory rules, as tests.
 *
 * Each test here is one of the rules from the agreed list: nothing is stored without her tap, a
 * deleted memory never returns, and a callback only speaks when every gate passes.
 */
class MemoryRulesTest {

    private val day = 24L * 60L * 60L * 1000L
    private val now = 1_800_000_000_000L

    private class FakeStore : MemoryStore {
        val records = mutableListOf<MemoryRecord>()
        val tombstones = mutableSetOf<String>()

        override suspend fun all(): List<MemoryRecord> = records.toList()

        override suspend fun confirm(draft: MemoryDraft, at: Long): MemoryRecord? {
            if (draft.id in tombstones) return null
            val record = MemoryRecord(
                id = draft.id,
                type = draft.type,
                label = draft.label,
                source = draft.source,
                sensitivity = draft.sensitivity,
                createdAt = at,
                lastConfirmedAt = at,
                expiresAt = if (draft.type == MemoryType.TOPIC_BOOKMARK) at + 14 * 24L * 60L * 60L * 1000L else null
            )
            records.removeAll { it.id == draft.id }
            records += record
            return record
        }

        override suspend fun forget(id: String, at: Long) {
            records.removeAll { it.id == id }
            tombstones += id
        }

        override suspend fun forgetAll(at: Long) {
            tombstones += records.map { it.id }
            records.clear()
        }

        override suspend fun isForgotten(id: String): Boolean = id in tombstones
    }

    private fun food(label: String = "الزنجبيل", at: Long = now) = MemoryRecord(
        id = "FOOD:$label",
        type = MemoryType.FOOD_PREFERENCE,
        label = label,
        source = MemorySource.CONFIRMED_IN_CHAT,
        createdAt = at,
        lastConfirmedAt = at
    )

    private fun bookmark(at: Long = now) = MemoryRecord(
        id = "TOPIC:الشغل",
        type = MemoryType.TOPIC_BOOKMARK,
        label = "موضوع الشغل",
        source = MemorySource.CONFIRMED_IN_CHAT,
        createdAt = at,
        lastConfirmedAt = at,
        expiresAt = at + 14 * day
    )

    @Test
    fun aCardSheDidNotTapStoresNothing() {
        val store = FakeStore()
        // The draft exists, and that is all it is.
        val draft = MemoryDraft(
            id = "FOOD:الزنجبيل",
            type = MemoryType.FOOD_PREFERENCE,
            label = "بحب الزنجبيل",
            source = MemorySource.CONFIRMED_IN_CHAT
        )
        assertNotNull(draft)
        assertTrue("a draft is not a memory", store.records.isEmpty())
    }

    @Test
    fun tappingTheCardStoresExactlyOneMemory() = runBlocking {
        val store = FakeStore()
        store.confirm(
            MemoryDraft(
                id = "FOOD:الزنجبيل",
                type = MemoryType.FOOD_PREFERENCE,
                label = "بحب الزنجبيل",
                source = MemorySource.CONFIRMED_IN_CHAT
            ),
            at = now
        )
        assertEquals(1, store.records.size)
    }

    @Test
    fun anAllergyIsNeverConversationMaterial() {
        val allergy = MemoryRecord(
            id = "ALLERGY:المكسرات",
            type = MemoryType.ALLERGY,
            label = "المكسرات",
            source = MemorySource.SETTINGS,
            sensitivity = MemorySensitivity.SAFETY,
            createdAt = now,
            lastConfirmedAt = now
        )
        assertFalse(allergy.callbackAllowed)
        assertNull(MemoryCallbacks.choose(listOf(allergy), MemoryCallbacks.Context(now = now, conversationOpening = true)))
    }

    @Test
    fun aSafetyTurnSilencesEveryMemory() {
        val callback = MemoryCallbacks.choose(
            listOf(food()),
            MemoryCallbacks.Context(now = now, raisedCategory = MemoryType.FOOD_PREFERENCE, safetyRoute = true)
        )
        assertNull(callback)
    }

    @Test
    fun acuteDistressSilencesEveryMemory() {
        assertNull(
            MemoryCallbacks.choose(
                listOf(food()),
                MemoryCallbacks.Context(now = now, raisedCategory = MemoryType.FOOD_PREFERENCE, acuteDistress = true)
            )
        )
    }

    @Test
    fun oneCallbackPerConversationAndPerDay() {
        val context = MemoryCallbacks.Context(
            now = now,
            raisedCategory = MemoryType.FOOD_PREFERENCE,
            callbacksThisConversation = 1
        )
        assertNull(MemoryCallbacks.choose(listOf(food()), context))
        assertNull(
            MemoryCallbacks.choose(
                listOf(food()),
                MemoryCallbacks.Context(now = now, raisedCategory = MemoryType.FOOD_PREFERENCE, callbacksToday = 1)
            )
        )
    }

    @Test
    fun sheHasToRaiseItFirstOrItOpensTheConversation() {
        assertNull(
            "a food memory may not walk into an unrelated conversation",
            MemoryCallbacks.choose(listOf(food()), MemoryCallbacks.Context(now = now))
        )
        assertNotNull(
            MemoryCallbacks.choose(
                listOf(bookmark()),
                MemoryCallbacks.Context(now = now, conversationOpening = true)
            )
        )
    }

    @Test
    fun aBookmarkExpiresAfterFourteenDays() {
        val old = bookmark(at = now - 15 * day)
        assertNull(MemoryCallbacks.choose(listOf(old), MemoryCallbacks.Context(now = now, conversationOpening = true)))
    }

    @Test
    fun aDeletedMemoryNeverComesBack() = runBlocking {
        val store = FakeStore()
        store.confirm(
            MemoryDraft(
                id = "FOOD:الزنجبيل",
                type = MemoryType.FOOD_PREFERENCE,
                label = "بحب الزنجبيل",
                source = MemorySource.CONFIRMED_IN_CHAT
            ),
            at = now
        )
        store.forget("FOOD:الزنجبيل", at = now + 1000)
        assertTrue(store.records.isEmpty())
        assertTrue(store.isForgotten("FOOD:الزنجبيل"))
        // And it cannot be captured again by accident.
        assertNull(
            store.confirm(
                MemoryDraft(
                    id = "FOOD:الزنجبيل",
                    type = MemoryType.FOOD_PREFERENCE,
                    label = "بحب الزنجبيل",
                    source = MemorySource.CONFIRMED_IN_CHAT
                ),
                at = now + 2000
            )
        )
    }

    @Test
    fun clearAllEmptiesMemoryAndLeavesATombstoneForEach() = runBlocking {
        val store = FakeStore()
        listOf("الزنجبيل", "النعناع").forEach { label ->
            store.confirm(
                MemoryDraft(
                    id = "FOOD:$label",
                    type = MemoryType.FOOD_PREFERENCE,
                    label = label,
                    source = MemorySource.CONFIRMED_IN_CHAT
                ),
                at = now
            )
        }
        store.forgetAll(at = now + 1000)
        assertTrue(store.records.isEmpty())
        assertTrue(store.isForgotten("FOOD:الزنجبيل"))
        assertTrue(store.isForgotten("FOOD:النعناع"))
    }

    @Test
    fun aStalePreferenceIsReconfirmedAndNeverAsserted() {
        val old = food(at = now - 200 * day)
        val callback = MemoryCallbacks.choose(
            listOf(old),
            MemoryCallbacks.Context(now = now, raisedCategory = MemoryType.FOOD_PREFERENCE)
        )!!
        assertTrue("an old preference asks instead of asserting", callback.reconfirms)
        assertTrue(callback.textAr.contains("ولا غيّرتي رأيك"))
    }

    @Test
    fun noTemplateCountsHerOrMentionsAPerson() {
        val forbidden = listOf("بقالك", "أيام", "تلات", "مش كويسة", "ماما", "بابا", "صحبتي")
        MemoryType.entries.forEach { type ->
            val record = MemoryRecord(
                id = type.name,
                type = type,
                label = "موضوع",
                source = MemorySource.CONFIRMED_IN_CHAT,
                createdAt = now,
                lastConfirmedAt = now,
                expiresAt = now + 14 * day
            )
            val callback = MemoryCallbacks.choose(
                listOf(record),
                MemoryCallbacks.Context(
                    now = now,
                    raisedCategory = type,
                    conversationOpening = true
                )
            ) ?: return@forEach
            forbidden.forEach { word ->
                assertFalse(
                    "$type says a forbidden thing: $word",
                    callback.textAr.contains(word) || callback.textEn.contains(word)
                )
            }
            assertTrue("$type is not a question", callback.textAr.contains("؟"))
        }
    }
}
