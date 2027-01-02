package com.lumi.domain.overlay

import kotlinx.coroutines.flow.Flow

/**
 * The robot that sits outside the app on her period days.
 *
 * The domain only needs to know whether she wants it and how to change that; the bubble, the
 * permission and the foreground service belong to the app that draws them.
 */
interface OverlayController {
    /** Whether she has turned it on. */
    val enabled: Flow<Boolean>

    suspend fun setEnabled(enabled: Boolean)

    /** Wave it away for the rest of today without turning the feature off. */
    suspend fun hideForToday()
}
