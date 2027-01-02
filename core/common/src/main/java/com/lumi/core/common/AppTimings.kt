package com.lumi.core.common

import android.content.Context
import android.content.SharedPreferences

/**
 * The last measured launch and tab-switch times, in milliseconds.
 *
 * The app was reported as feeling slow, and "feels slow" cannot be fixed by guessing which change
 * did it. These are the three numbers that matter, measured where they happen and kept on disk so
 * the About row can show them after the fact: a cold start (process start to the first frame), a
 * warm start (the activity recreated in a live process, to the first frame), and the last tab tap
 * (the tap to the destination being composed).
 */
object AppTimings {
    private const val FILE = "lumi_timings"
    private const val COLD = "cold_start_ms"
    private const val WARM = "warm_start_ms"
    private const val TAB = "tab_switch_ms"

    private var prefs: SharedPreferences? = null

    /** Called once, from the activity, before anything is recorded. */
    fun attach(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        }
    }

    fun recordColdStart(ms: Long) = put(COLD, ms)
    fun recordWarmStart(ms: Long) = put(WARM, ms)
    fun recordTabSwitch(ms: Long) = put(TAB, ms)

    /** Milliseconds, or -1 when nothing has been measured yet. */
    fun coldStart(): Long = prefs?.getLong(COLD, -1L) ?: -1L
    fun warmStart(): Long = prefs?.getLong(WARM, -1L) ?: -1L
    fun tabSwitch(): Long = prefs?.getLong(TAB, -1L) ?: -1L

    private fun put(key: String, ms: Long) {
        if (ms < 0) return
        prefs?.edit()?.putLong(key, ms)?.apply()
    }
}
