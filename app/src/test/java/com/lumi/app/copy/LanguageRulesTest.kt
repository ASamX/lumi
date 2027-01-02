package com.lumi.app.copy

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The register rules that are cheap to check and expensive to break.
 *
 * The language spec bans pet names outright: they are the one thing in the app that would read as
 * a stranger being familiar. This walks the source and fails if one ever appears.
 */
class LanguageRulesTest {

    private val banned = listOf("حبيبتي", "حبيبتى", "يا قمر", "يا حبيبي", "يا حبيبتي")

    @Test
    fun noPetNamesAnywhereInTheSource() {
        // Unit tests run with the app module as the working directory.
        val root = File("..").canonicalFile
        val offenders = mutableListOf<String>()
        root.walkTopDown()
            .onEnter { dir -> dir.name !in setOf("build", ".gradle", ".git", "node_modules") }
            // Test sources are skipped: this file has to spell the banned words to ban them.
            .filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }
            .filter { !it.path.replace('\\', '/').contains("/src/test/") }
            .forEach { file ->
                val text = runCatching { file.readText() }.getOrNull() ?: return@forEach
                banned.forEach { word ->
                    if (text.contains(word)) offenders += "${file.path}: $word"
                }
            }
        assertTrue("pet names found:\n" + offenders.joinToString("\n"), offenders.isEmpty())
    }
}
