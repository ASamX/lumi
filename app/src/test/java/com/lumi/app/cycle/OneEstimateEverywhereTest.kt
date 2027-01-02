package com.lumi.app.cycle

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The estimate is one calculation, read by every screen.
 *
 * Home, the cycle screen, Lumi, the check-in worker and the robot outside the app all ask
 * GetCycleEstimateUseCase. A second place that works out a date is how two screens end up telling
 * her two different things, so this walks the sources and fails if one appears.
 */
class OneEstimateEverywhereTest {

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

    @Test
    fun nothingOutsideTheUseCaseCalculatesAnEstimate() {
        val root = repoRoot()
        val offenders = mutableListOf<String>()
        File(root, "features").walkTopDown()
            .filter { it.isFile && it.extension == "kt" && !it.path.contains("/build/") }
            .forEach { file ->
                val text = file.readText()
                if (text.contains("CycleCalculator.estimate")) offenders += file.path.removePrefix(root.path)
            }
        assertTrue("an estimate is calculated outside the one use case: $offenders", offenders.isEmpty())
    }

    @Test
    fun everyScreenAsksTheSameUseCase() {
        val root = repoRoot()
        val screens = listOf(
            "features/home/src/main/java/com/lumi/features/home/HomeViewModel.kt",
            "features/cycle/src/main/java/com/lumi/features/cycle/CycleViewModel.kt",
            "features/lumi/src/main/java/com/lumi/features/lumi/LumiViewModel.kt"
        )
        screens.forEach { relative ->
            val file = File(root, relative)
            assertTrue("$relative is missing", file.exists())
            assertTrue(
                "$relative no longer reads the one estimate",
                file.readText().contains("GetCycleEstimateUseCase")
            )
        }
    }
}
