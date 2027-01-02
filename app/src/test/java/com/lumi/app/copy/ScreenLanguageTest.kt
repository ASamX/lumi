package com.lumi.app.copy

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A screen must not take the app's language as a defaulted parameter.
 *
 * The screen that shows what keeps coming up did: it took `language: Language = ARABIC`, the route
 * called it without one, and an English app opened an Arabic screen. A default like that compiles,
 * renders, and is wrong for every reader who is not in the language it names. A preview may default
 * a language because it is drawing a sample; a destination may not.
 */
class ScreenLanguageTest {

    private fun repoRoot(): File {
        var dir: File? = File(".").absoluteFile
        repeat(6) {
            if (dir != null && File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir?.parentFile
        }
        throw AssertionError("could not find the repository root from ${File(".").absolutePath}")
    }

    private fun sources(): List<File> {
        val root = repoRoot()
        return listOf("app/src/main", "features").flatMap { part ->
            File(root, part).walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .filterNot { it.path.contains("/build/") }
                .toList()
        }
    }

    /** The parameter list of a function declaration, as text. */
    private fun params(text: String, openParen: Int): String {
        var depth = 0
        for (i in openParen until minOf(text.length, openParen + 2000)) {
            when (text[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return text.substring(openParen, i)
                }
            }
        }
        return ""
    }

    @Test
    fun noScreenDefaultsItsLanguage() {
        val offenders = mutableListOf<String>()
        var checked = 0
        sources().forEach { file ->
            val text = file.readText()
            Regex("""\nfun\s+(\w+)\s*\(""").findAll(text).forEach { match ->
                val name = match.groupValues[1]
                val block = params(text, match.range.last)
                if (!block.contains("language: Language")) return@forEach
                checked++
                val defaults = Regex("""language:\s*Language\s*=\s*Language\.\w+""").containsMatchIn(block)
                // A render entry point may default a language because it is drawing a sample;
                // screens are named after the screen, so any name carrying Preview is exempt.
                if (defaults && !name.contains("Preview")) {
                    val line = text.substring(0, match.range.first).count { it == '\n' } + 1
                    offenders += "$name (${file.relativeTo(repoRoot())}:$line)"
                }
            }
        }
        assertTrue("no screen takes a language at all, so the scan is not looking at anything", checked > 0)
        assertTrue(
            "a screen defaults the app's language, so a route that does not pass one opens the " +
                "wrong language: " + offenders.joinToString(", "),
            offenders.isEmpty()
        )
    }
}
