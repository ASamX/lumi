package com.lumi.app.nourish

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The mirror of OneEstimateEverywhereTest, for food.
 *
 * Chat and the comfort kit are the two surfaces the review could not see from the files. The claim
 * is that neither carries a recipe at all - chat answers "something to eat" with quick replies and
 * names no dish, and the comfort kit is a list of things she typed herself. This scans the sources
 * and fails if that stops being true: a recipe list built, or a dish named, outside the nourish
 * feature would be a food surface the ingredient engine never sees.
 */
class NoFoodOutsideTheNourishFeatureTest {

    private fun repoRoot(): File {
        var dir: File? = File(".").absoluteFile
        repeat(6) {
            if (dir != null && File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir?.parentFile
        }
        throw AssertionError("could not find the repository root from ${File(".").absoluteFile.path}")
    }

    /** The one feature allowed to know what a recipe is. */
    private val allowed = listOf("features/nourish", "data/src/main/java/com/lumi/data/nourish", "data/src/main/java/com/lumi/data/search")

    @Test
    fun nothingOutsideTheNourishFeatureBuildsFoodOrNamesADish() {
        val root = repoRoot()
        val offenders = mutableListOf<String>()
        File(root, "features").walkTopDown()
            .filter { it.isFile && it.extension == "kt" && !it.path.contains("/build/") }
            .filter { file -> allowed.none { file.path.removePrefix(root.path).startsWith("/$it") } }
            .forEach { file ->
                val text = file.readText()
                val relative = file.path.removePrefix(root.path)
                // Calling the engine from another feature is the point, not the problem. Building
                // food by hand, or listing recipes without the filter, is the problem.
                val usesEngine = text.contains("RecipeSelection.") ||
                    text.contains("RecipeFilter.") ||
                    text.contains("DietEngine.") ||
                    text.contains("nourish.recipes(")
                if (text.contains("NourishLibrary.recipes") && !usesEngine) {
                    offenders += "$relative lists recipes without the engine"
                }
                // A recipe built by hand, not a callback whose name happens to end in "Recipe(".
                val built = Regex("""(=\s*Recipe\(|return\s+Recipe\(|Recipe\(\s*id\s*=)""")
                if (built.containsMatchIn(text) && !usesEngine && !relative.contains("nourish")) {
                    offenders += "$relative builds a recipe by hand"
                }
                // A dish named in code is a food suggestion that never met the engine.
                val dishes = listOf("شاي زنجبيل", "Ginger tea", "Chamomile tea", "بابونج")
                dishes.forEach { dish ->
                    if (text.contains(dish)) offenders += "$relative names a dish ($dish)"
                }
            }
        assertTrue("food outside the one feature: $offenders", offenders.isEmpty())
    }

    @Test
    fun chatAndTheComfortKitCarryNoRecipes() {
        val root = repoRoot()
        val chat = File(root, "domain/src/main/java/com/lumi/domain/usecase/LumiConversationEngine.kt")
        val comfort = File(root, "features/care/src/main/java/com/lumi/features/care/ComfortKitScreen.kt")
        assertTrue("the chat engine is missing", chat.exists())
        assertTrue("the comfort kit screen is missing", comfort.exists())
        assertTrue("chat must not build a recipe", !chat.readText().contains("RecipeSelection"))
        assertTrue("the comfort kit must not build a recipe", !comfort.readText().contains("RecipeSelection"))
    }
}
