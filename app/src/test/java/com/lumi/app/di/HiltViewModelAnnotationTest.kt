package com.lumi.app.di

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A ViewModel that a screen asks Hilt for must carry @HiltViewModel.
 *
 * Without the annotation the class compiles, the screen compiles, and the app closes the moment
 * the screen opens: Hilt has no factory for a class it was never told about, and the exception
 * arrives inside composition. That is exactly how the Care tab died, and a static scan is the
 * only test that catches it without an instrumented launch.
 */
class HiltViewModelAnnotationTest {

    private fun repoRoot(): File {
        var dir: File? = File(".").absoluteFile
        repeat(6) {
            if (dir != null && File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir?.parentFile
        }
        // Failing here is the point: a source scan that silently passes when it cannot find the
        // sources is green and worthless at the same time.
        throw AssertionError("could not find the repository root from ${File(".").absolutePath}")
    }

    /** Every main-source file that can declare a screen or a view model. */
    private fun sources(): List<File> {
        val root = repoRoot()
        return listOf("app", "features").flatMap { module ->
            File(root, module).walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .filterNot { it.path.contains("/build/") }
                .filterNot { it.path.contains("/src/test/") }
                .filterNot { it.path.contains("/src/androidTest/") }
                .toList()
        }
    }

    @Test
    fun everyInjectedViewModelCarriesTheHiltAnnotation() {
        val offenders = mutableListOf<String>()
        var checked = 0
        sources().forEach { file ->
            val lines = file.readLines()
            lines.forEachIndexed { index, line ->
                if (!Regex("""^class (\w+) @Inject constructor\(""").containsMatchIn(line)) return@forEachIndexed
                // Only classes that really are ViewModels: the type appears in the header or the
                // first few lines of the body.
                val header = lines.drop(index).take(12).joinToString("\n")
                if (!header.contains(": ViewModel()") && !header.contains(") : ViewModel()")) {
                    return@forEachIndexed
                }
                checked++
                val above = lines.subList(maxOf(0, index - 4), index).joinToString("\n")
                if (!above.contains("@HiltViewModel")) {
                    val name = Regex("""^class (\w+)""").find(line)?.groupValues?.get(1) ?: line
                    offenders += "$name in ${file.relativeTo(repoRoot())}"
                }
            }
        }
        assertTrue("no view models found to check", checked > 0)
        assertTrue(
            "a view model Hilt is asked for has no @HiltViewModel, so its screen closes on open: " +
                offenders.joinToString(", "),
            offenders.isEmpty()
        )
    }

    @Test
    fun everyScreenThatAsksHiltForAViewModelNamesAnAnnotatedOne() {
        val annotated = mutableSetOf<String>()
        sources().forEach { file ->
            val lines = file.readLines()
            lines.forEachIndexed { index, line ->
                if (!Regex("""^class (\w+) @Inject constructor\(""").containsMatchIn(line)) return@forEachIndexed
                val above = lines.subList(maxOf(0, index - 4), index).joinToString("\n")
                if (above.contains("@HiltViewModel")) {
                    Regex("""^class (\w+)""").find(line)?.groupValues?.get(1)?.let { annotated += it }
                }
            }
        }
        val offenders = mutableListOf<String>()
        var callSites = 0
        sources().forEach { file ->
            file.readLines().forEach { line ->
                val match = Regex("""(\w+)\s*=\s*(?:androidx\.hilt\.navigation\.compose\.)?hiltViewModel\(""")
                    .find(line) ?: return@forEach
                callSites++
                val type = match.groupValues[1]
                if (type !in annotated) offenders += "$type asked for in ${file.relativeTo(repoRoot())}"
            }
        }
        assertTrue("no hiltViewModel() call sites found", callSites > 0)
        assertTrue(
            "a screen asks Hilt for a view model it was never told about: " +
                offenders.joinToString(", "),
            offenders.isEmpty()
        )
    }
}
