package com.lumi.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * One process-wide scope for the shared copies the repositories keep in memory.
 *
 * The repositories are singletons, so this scope lives as long as the app does. It exists so that
 * a screen opening a record does not open a second copy of it: the copy is kept here and every
 * screen reads the same one.
 */
internal object DataScope {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
