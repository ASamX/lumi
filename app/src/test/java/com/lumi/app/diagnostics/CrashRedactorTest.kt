package com.lumi.app.diagnostics

import com.lumi.domain.diagnostics.CrashRedactor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The crash file is her data leaving the phone, so the preview and the share both use this.
 */
class CrashRedactorTest {

    private val trace = """
        thread: main
        time: 1767000000000
        java.lang.IllegalStateException: failed while saving "ملاحظة عن الدكتورة"
        	at com.lumi.data.repository.JournalRepositoryImpl.save(JournalRepositoryImpl.kt:41)
        	at com.lumi.app.MainActivity.onCreate(MainActivity.kt:22)
        Caused by: java.io.FileNotFoundException: /data/user/0/com.lumi.app/files/journal/2027-01-01.txt
        contact: someone@example.com or +20 106 526 5005
    """.trimIndent()

    @Test
    fun herWordsNeverSurvive() {
        val clean = CrashRedactor.redact(trace)
        assertFalse("Arabic text from her record survived", clean.any { it in '\u0600'..'\u06FF' })
        assertFalse("a quoted message survived", "ملاحظة" in clean)
        assertFalse(clean.contains("someone@example.com"))
        assertFalse("a phone number survived", clean.contains("106 526 5005"))
    }

    @Test
    fun pathsAreGone() {
        val clean = CrashRedactor.redact(trace)
        assertFalse("a path into her storage survived", clean.contains("/data/user/0"))
        assertFalse(clean.contains("journal/2027-01-01.txt"))
    }

    @Test
    fun whatMakesItUsefulStays() {
        val clean = CrashRedactor.redact(trace)
        assertTrue("the exception class is what fixes the crash", clean.contains("IllegalStateException"))
        assertTrue("the frame names the line", clean.contains("JournalRepositoryImpl.kt:41"))
        assertTrue("the thread is kept", clean.contains("thread: main"))
    }

    @Test
    fun anEmptyFileStaysEmpty() {
        assertTrue(CrashRedactor.redact("").isEmpty())
        assertTrue(CrashRedactor.redact("   ").isEmpty())
    }

    @Test
    fun aHugeFileIsCut() {
        val clean = CrashRedactor.redact((1..5000).joinToString("\n") { "at com.lumi.Some.kt:$it" })
        assertTrue(clean.length <= 8100)
        assertTrue(clean.contains("[cut]"))
    }

    @Test
    fun deviceAndAccountIdentifiersAreGone() {
        val raw = """
            thread: main
            android_id: 9774d56d682e549c
            account: 8f3c2a1b9e7d4c6a5b0f1e2d3c4b5a6978
            session: 3f2504e0-4f89-11d3-9a0c-0305e82c3301
            at com.lumi.app.Sync.kt:12
        """.trimIndent()
        val clean = CrashRedactor.redact(raw)
        assertFalse("a device id survived", clean.contains("9774d56d682e549c"))
        assertFalse("an account id survived", clean.contains("8f3c2a1b9e7d4c6a5b0f1e2d3c4b5a6978"))
        assertFalse("a uuid survived", clean.contains("3f2504e0-4f89-11d3-9a0c-0305e82c3301"))
        assertTrue("the frame must survive", clean.contains("com.lumi.app.Sync.kt:12"))
    }
}
