package com.lumi.features.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log

/**
 * Opening the "draw over other apps" screen, on phones that rename it or refuse to open it.
 *
 * The standard route is ACTION_MANAGE_OVERLAY_PERMISSION. Some ROMs (Honor and Huawei among
 * them) answer that intent with nothing, so each known route is tried in turn and the last one
 * is the phone's own settings list. If not one of them opens, the caller says in plain words
 * where the switch lives instead of leaving her on a screen that does nothing.
 */
object OverlayPermission {

    private const val TAG = "LumiOverlay"

    /** Tries each known route in order. True when one of them actually opened. */
    fun open(context: Context): Boolean {
        val packageUri = Uri.parse("package:${context.packageName}")
        val routes = listOf(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri),
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
            Intent(Settings.ACTION_APPLICATION_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )

        routes.forEach { route ->
            route.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (route.resolveActivity(context.packageManager) == null) return@forEach
            try {
                context.startActivity(route)
                return true
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "settings route not found: ${route.action}", e)
            } catch (e: SecurityException) {
                Log.w(TAG, "settings route refused: ${route.action}", e)
            } catch (e: Exception) {
                Log.w(TAG, "settings route failed: ${route.action}", e)
            }
        }
        Log.w(TAG, "no settings route opened on this phone")
        return false
    }
}
