package com.lumi.domain.lock

/**
 * Whether the lock is on, and whether a PIN is set for it.
 *
 * The two are separate on purpose: a lock with no PIN would be a lock she cannot open, so the
 * screen treats `enabled && !pinSet` as off rather than trusting the flag alone.
 */
data class AppLock(
    val enabled: Boolean = false,
    val pinSet: Boolean = false
) {
    /** The lock is only real when it is switched on and there is a PIN to open it with. */
    val active: Boolean get() = enabled && pinSet
}

/**
 * Which screens the lock stands in front of.
 *
 * The safety block is not in this list and never will be: a lock that sits in front of "call
 * someone" is a lock that can stop her getting help. Recipes, tracking, the comfort kit and help
 * are open too, because they are not the private part.
 */
object AppLockRules {

    private val guarded = setOf(
        "care/journal",
        "account/memory",
        "account/memory/insights",
        "account/insights"
    )

    fun guards(route: String?): Boolean = route != null && route in guarded

    /** The routes the lock covers, for the tests and for the settings explanation. */
    fun guardedRoutes(): Set<String> = guarded

    /**
     * The export puts her whole record in a file, so it is behind the lock too. It is allowed when
     * there is no lock, or when the lock has been opened in this session.
     */
    fun exportAllowed(lock: AppLock, unlocked: Boolean): Boolean = !lock.active || unlocked

    /**
     * Removing the lock has to prove it is her, or the lock protects her from nobody: anyone
     * holding the unlocked phone would tap "I forgot" and read the journal.
     *
     * The proof is the phone's own lock, because it is the only credential the app can ask for
     * that is not the PIN she just forgot. When the phone has no screen lock there is nothing to
     * confirm against, so removal is allowed - and the screen says plainly that the app lock was
     * only ever a privacy screen.
     */
    /**
     * Whether the search box may look inside her journal right now.
     *
     * Two things have to hold: she turned it on, and the lock is not standing in the way. A toggle
     * that is on beside a locked app is still a leak, because search is reachable without opening
     * the journal.
     */
    fun searchIncludesJournal(toggleOn: Boolean, lock: AppLock, unlocked: Boolean): Boolean =
        toggleOn && (!lock.active || unlocked)

    /**
     * Whether the recent searches may be shown. A remembered query about a symptom or a person
     * says almost as much as the journal line it came from, so the lock hides it too.
     */
    fun searchHistoryVisible(lock: AppLock, unlocked: Boolean): Boolean = !lock.active || unlocked

    fun canRemoveLock(
        deviceSecure: Boolean,
        confirmedByDevice: Boolean,
        accountAvailable: Boolean = false,
        confirmedByAccount: Boolean = false
    ): Boolean = when {
        // The phone's own lock is the first thing to ask, because it is the one credential that is
        // not the PIN she just forgot.
        deviceSecure -> confirmedByDevice
        // No screen lock: the account is the next thing that can prove it is her, so removing the
        // lock is not a tap anyone holding the phone can make.
        accountAvailable -> confirmedByAccount
        // Neither exists, so there is nothing to ask. Removal is still allowed - she must never be
        // locked out of her own records - but the screen says plainly that the lock cannot be
        // enforced on this phone instead of implying protection it cannot give.
        else -> true
    }
}
