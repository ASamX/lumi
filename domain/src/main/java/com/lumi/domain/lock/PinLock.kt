package com.lumi.domain.lock

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * The PIN that guards the journal, the memories and the export.
 *
 * The PIN is compared, never used as a key. Her journal is encrypted with a key that lives in the
 * phone's keystore, so forgetting the PIN cannot make her own entries unreadable - see
 * docs/app-lock.md. That is the whole reason this class only ever stores a hash.
 *
 * A wrong PIN is never punished with deletion or a growing lockout: after [FREE_ATTEMPTS] wrong
 * tries the screen waits [WAIT_SECONDS] between attempts, and that is the end of it.
 */
object PinLock {

    const val MIN_DIGITS = 4
    const val MAX_DIGITS = 8

    /** Wrong tries she gets before the screen starts waiting between attempts. */
    const val FREE_ATTEMPTS = 5

    /** How long the screen waits after each wrong try past the free ones. */
    const val WAIT_SECONDS = 30L

    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SALT_BYTES = 16

    /** A PIN is 4 to 8 digits and nothing else. Letters would be a password, and this is not one. */
    fun isValid(pin: String): Boolean =
        pin.length in MIN_DIGITS..MAX_DIGITS && pin.all { it in '0'..'9' }

    /** A fresh salt, base64, one per PIN. */
    fun newSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    /** The stored form of a PIN: a slow hash with its salt. Never the PIN itself. */
    fun hash(pin: String, saltBase64: String): String {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            val key = SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
            Base64.getEncoder().encodeToString(key)
        } finally {
            spec.clearPassword()
        }
    }

    /**
     * True when the PIN is hers. Compared in constant time, because a comparison that stops at the
     * first wrong byte tells an attacker how much of the PIN was right.
     */
    fun verify(pin: String, saltBase64: String, expectedHash: String): Boolean {
        if (!isValid(pin) || saltBase64.isEmpty() || expectedHash.isEmpty()) return false
        val actual = hash(pin, saltBase64)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * How long the screen makes her wait before the next try, in seconds.
     *
     * Zero for the first few, then a flat wait. It never grows without limit and it never ends in
     * a wipe: a lock that destroys a woman's records is worse than no lock.
     */
    fun waitSecondsAfter(failedAttempts: Int): Long =
        if (failedAttempts >= FREE_ATTEMPTS) WAIT_SECONDS else 0L
}
