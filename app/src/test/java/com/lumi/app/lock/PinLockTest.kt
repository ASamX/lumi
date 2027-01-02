package com.lumi.app.lock

import com.lumi.domain.lock.PinLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The PIN's own rules. The one that matters most: a forgotten PIN must never be the end of her
 * records, which is why nothing here can delete anything, and why the wait never grows.
 */
class PinLockTest {

    @Test
    fun aPinIsFourToEightDigits() {
        assertFalse("three digits is too short", PinLock.isValid("123"))
        assertTrue(PinLock.isValid("1234"))
        assertTrue(PinLock.isValid("12345678"))
        assertFalse("nine digits is too long", PinLock.isValid("123456789"))
        assertFalse("letters are not a pin", PinLock.isValid("12a4"))
        assertFalse("empty is not a pin", PinLock.isValid(""))
    }

    @Test
    fun theStoredValueIsNeverThePin() {
        val salt = PinLock.newSalt()
        val hash = PinLock.hash("4821", salt)
        assertNotEquals("4821", hash)
        assertFalse("the pin must not appear in what is stored", hash.contains("4821"))
    }

    @Test
    fun theRightPinOpensAndTheWrongOneDoesNot() {
        val salt = PinLock.newSalt()
        val hash = PinLock.hash("4821", salt)
        assertTrue(PinLock.verify("4821", salt, hash))
        assertFalse(PinLock.verify("4822", salt, hash))
        assertFalse("another pin with the same digits in another order", PinLock.verify("1284", salt, hash))
    }

    @Test
    fun twoPinsWithTheSameValueHashDifferently() {
        // Different salts, so two people with the same PIN do not share a stored value.
        val a = PinLock.newSalt()
        val b = PinLock.newSalt()
        assertNotEquals(a, b)
        assertNotEquals(PinLock.hash("1111", a), PinLock.hash("1111", b))
    }

    @Test
    fun aWrongPinNeverDeletesAndTheWaitNeverGrows() {
        assertEquals("the first tries are free", 0L, PinLock.waitSecondsAfter(0))
        assertEquals(0L, PinLock.waitSecondsAfter(4))
        assertEquals("then a flat wait", PinLock.WAIT_SECONDS, PinLock.waitSecondsAfter(5))
        assertEquals(
            "and the same wait at a hundred tries: no escalation, no wipe",
            PinLock.WAIT_SECONDS,
            PinLock.waitSecondsAfter(100)
        )
    }

    @Test
    fun anEmptyStoredValueNeverOpens() {
        assertFalse(PinLock.verify("4821", "", ""))
        assertFalse(PinLock.verify("4821", PinLock.newSalt(), ""))
    }
}
