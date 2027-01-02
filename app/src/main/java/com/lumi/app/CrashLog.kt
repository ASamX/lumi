package com.lumi.app

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Keeps the last crash on the phone so it can be read instead of guessed at.
 *
 * A crash report that says "it closed" is not enough to fix a screen: the stack trace names the
 * line. This writes it to a file in the app's own storage, which the settings screen can share,
 * and never uploads anything on its own.
 */
object CrashLog {

    private const val FILE_NAME = "crash-last.txt"

    /** Written a couple of seconds after a launch that got as far as drawing itself. */
    private const val OK_FILE = "launch-ok.txt"

    /** Set while the handler is writing, so a crash inside the handler cannot loop back into it. */
    private val writing = java.util.concurrent.atomic.AtomicBoolean(false)

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // One write per crash, and nothing that can throw on the way out: a crash while
            // handling a crash would otherwise spin the process instead of closing it.
            if (writing.compareAndSet(false, true)) {
                runCatching { write(app, thread, error) }
            }
            runCatching { previous?.uncaughtException(thread, error) }
        }
    }

    private fun write(context: Context, thread: Thread, error: Throwable) {
        val trace = StringWriter().also { writer ->
            PrintWriter(writer).use { printer ->
                printer.println("thread: ${thread.name}")
                printer.println("time: ${System.currentTimeMillis()}")
                error.printStackTrace(printer)
            }
        }.toString()
        File(context.filesDir, FILE_NAME).writeText(trace)
        android.util.Log.e("LUMI_CRASH", trace)
    }

    /** The last crash, or null when the app has not crashed since the file was cleared. */
    fun last(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        return if (file.exists()) runCatching { file.readText() }.getOrNull() else null
    }

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }

    /**
     * A launch that got as far as the first frame. The marker is what tells a crash loop from a
     * single bad moment: if the crash file is newer than this, the last run died on its way in.
     */
    fun markLaunchOk(context: Context) {
        runCatching { File(context.filesDir, OK_FILE).writeText(System.currentTimeMillis().toString()) }
    }

    /**
     * True when the previous launch ended in a crash before it ever settled. The app then opens on
     * Home with the overlay off, because an app that cannot be opened is worse than an app that
     * forgets which tab she was on.
     */
    fun previousLaunchCrashed(context: Context): Boolean {
        val crash = File(context.filesDir, FILE_NAME)
        if (!crash.exists()) return false
        val ok = File(context.filesDir, OK_FILE)
        return crash.lastModified() > if (ok.exists()) ok.lastModified() else 0L
    }
}
