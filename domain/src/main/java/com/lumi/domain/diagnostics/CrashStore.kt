package com.lumi.domain.diagnostics

/**
 * The last crash the app kept on the phone.
 *
 * The screens ask this rather than reaching for Android: a feature module does not own the
 * phone's files, and a screen that can read a stack trace is a screen that can leak one.
 */
interface CrashStore {

    /** The last stack trace, or null when nothing has crashed since it was cleared. */
    fun lastTrace(): String?

    fun clear()
}
