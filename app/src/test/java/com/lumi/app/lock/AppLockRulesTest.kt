package com.lumi.app.lock

import com.lumi.domain.lock.AppLock
import com.lumi.domain.lock.AppLockRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the lock covers, and what it must never cover.
 *
 * The help screen is the one that matters: if the lock ever stands in front of it, the lock is the
 * reason she could not ask for help, and that would make the feature worse than not having it.
 */
class AppLockRulesTest {

    @Test
    fun thePrivateScreensAreBehindTheLock() {
        assertTrue(AppLockRules.guards("care/journal"))
        assertTrue(AppLockRules.guards("account/memory"))
    }

    @Test
    fun helpAndTheEverydayScreensAreNot() {
        listOf("help", "home", "cycle", "nourish", "care", "lumi", "care/comfort", "care/breathing")
            .forEach { route ->
                assertFalse("$route must stay open", AppLockRules.guards(route))
            }
    }

    @Test
    fun aNullRouteIsNotGuarded() {
        assertFalse(AppLockRules.guards(null))
    }

    @Test
    fun aLockWithNoPinIsNotALock() {
        // Enabled but no PIN would be a door with no handle: it has to read as off.
        assertFalse(AppLock(enabled = true, pinSet = false).active)
        assertFalse(AppLock(enabled = false, pinSet = true).active)
        assertTrue(AppLock(enabled = true, pinSet = true).active)
    }

    @Test
    fun theExportIsRefusedWhileTheLockIsShut() {
        val on = AppLock(enabled = true, pinSet = true)
        assertFalse(
            "a locked app must not put her whole record in a file",
            AppLockRules.exportAllowed(on, unlocked = false)
        )
        assertTrue(AppLockRules.exportAllowed(on, unlocked = true))
        // No lock means no PIN to ask for, so the export is simply available.
        assertTrue(AppLockRules.exportAllowed(AppLock(), unlocked = false))
        // A lock switched on with no PIN is not a lock, so it cannot refuse anything either.
        assertTrue(AppLockRules.exportAllowed(AppLock(enabled = true, pinSet = false), unlocked = false))
    }

    @Test
    fun removingTheLockNeedsThePhoneToConfirmItIsHer() {
        // The P0 from round four: without this, anyone holding the unlocked phone taps
        // "I forgot the number" and reads the journal while the screen says she is protected.
        assertFalse(
            "a phone with its own lock must confirm before the lock comes off",
            AppLockRules.canRemoveLock(deviceSecure = true, confirmedByDevice = false)
        )
        assertTrue(AppLockRules.canRemoveLock(deviceSecure = true, confirmedByDevice = true))
    }

    @Test
    fun withNoScreenLockTheAccountIsTheProof() {
        // Round five, decided: device credential first, then the account. With no screen lock on
        // the phone, "is it her" must not become "there is nothing to ask".
        assertFalse(
            "an account exists, so the password has to be entered before the lock comes off",
            AppLockRules.canRemoveLock(
                deviceSecure = false,
                confirmedByDevice = false,
                accountAvailable = true,
                confirmedByAccount = false
            )
        )
        assertTrue(
            AppLockRules.canRemoveLock(
                deviceSecure = false,
                confirmedByDevice = false,
                accountAvailable = true,
                confirmedByAccount = true
            )
        )
    }

    @Test
    fun withNeitherTheLockIsAllowedButSaidToBeUnenforceable() {
        // She can never be locked out of her own records, so removal still happens. What must not
        // happen is the app implying it protected anything on a phone that has nothing to ask.
        assertTrue(
            AppLockRules.canRemoveLock(
                deviceSecure = false,
                confirmedByDevice = false,
                accountAvailable = false,
                confirmedByAccount = false
            )
        )
    }

    @Test
    fun searchTouchesTheJournalOnlyWhenSheSaidSoAndTheLockIsOpen() {
        val on = AppLock(enabled = true, pinSet = true)
        val off = AppLock()
        assertFalse(
            "a toggle that is off keeps the journal out of search",
            AppLockRules.searchIncludesJournal(toggleOn = false, lock = off, unlocked = true)
        )
        assertTrue(AppLockRules.searchIncludesJournal(toggleOn = true, lock = off, unlocked = false))
        assertTrue(AppLockRules.searchIncludesJournal(toggleOn = true, lock = on, unlocked = true))
        assertFalse(
            "a toggle that is on beside a locked app is still a leak",
            AppLockRules.searchIncludesJournal(toggleOn = true, lock = on, unlocked = false)
        )
    }

    @Test
    fun theRecentSearchesAreHiddenWhileTheAppIsLocked() {
        val on = AppLock(enabled = true, pinSet = true)
        assertFalse(
            "a remembered query can name a symptom, so the lock hides the list",
            AppLockRules.searchHistoryVisible(lock = on, unlocked = false)
        )
        assertTrue(AppLockRules.searchHistoryVisible(lock = on, unlocked = true))
        assertTrue(AppLockRules.searchHistoryVisible(lock = AppLock(), unlocked = false))
    }
}