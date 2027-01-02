package com.lumi.data.search

import com.lumi.data.education.EducationLibrary
import com.lumi.domain.care.CareNeed
import com.lumi.domain.care.TakeCarePlans
import com.lumi.domain.education.Article
import com.lumi.domain.model.Language
import com.lumi.domain.model.Recipe
import com.lumi.domain.repository.JournalRepository
import com.lumi.domain.repository.NourishRepository
import com.lumi.domain.repository.PreferencesRepository
import com.lumi.domain.search.SearchHit
import com.lumi.domain.search.SearchKind
import com.lumi.domain.search.SearchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The one search box, running on the phone.
 *
 * Recipes and ingredients come through the same allergy and diet gate as the Nourish screens, so
 * a search cannot surface a recipe she is not allowed to see. Journal entries are matched here,
 * on the device, and the result says so.
 */
@Singleton
class SearchRepositoryImpl @Inject constructor(
    private val nourish: NourishRepository,
    private val journal: JournalRepository,
    private val preferences: PreferencesRepository
) : SearchRepository {

    override fun search(query: String, includeJournal: Boolean): Flow<List<SearchHit>> {
        val needle = query.trim()
        return combine(preferences.observe(), journal.observeAll()) { prefs, entries ->
            if (needle.length < 2) return@combine emptyList()
            val arabic = prefs.language == Language.ARABIC
            val hits = mutableListOf<SearchHit>()

            nourish.recipes(prefs).forEach { recipe ->
                if (recipe.title(prefs.language).contains(needle, ignoreCase = true) ||
                    recipe.why(prefs.language).contains(needle, ignoreCase = true)
                ) {
                    hits += SearchHit(
                        kind = SearchKind.RECIPE,
                        title = recipe.title(prefs.language),
                        subtitle = if (arabic) "وصفة" else "Recipe",
                        targetId = recipe.id
                    )
                } else {
                    val ingredient = recipe.ingredients.firstOrNull { line ->
                        line.id.nameEn.contains(needle, ignoreCase = true) ||
                            line.id.nameAr.contains(needle)
                    }
                    if (ingredient != null) {
                        hits += SearchHit(
                            kind = SearchKind.INGREDIENT,
                            title = if (arabic) ingredient.id.nameAr else ingredient.id.nameEn,
                            subtitle = recipe.title(prefs.language),
                            targetId = recipe.id
                        )
                    }
                }
            }

            EducationLibrary.articles.forEach { article: Article ->
                if (article.title(arabic).contains(needle, ignoreCase = true) ||
                    article.paragraphs(arabic).any { it.contains(needle, ignoreCase = true) }
                ) {
                    hits += SearchHit(
                        kind = SearchKind.ARTICLE,
                        title = article.title(arabic),
                        subtitle = if (arabic) "من المكتبة" else "From the library",
                        targetId = article.id
                    )
                }
            }

            // The journal answers only when she has said the search box may look there. Off by
            // default, because a search field is the one place a borrowed phone might type.
            entries.takeIf { includeJournal }.orEmpty().forEach { entry ->
                if (entry.title.contains(needle, ignoreCase = true) ||
                    entry.body.contains(needle, ignoreCase = true) ||
                    entry.tags.any { it.contains(needle, ignoreCase = true) }
                ) {
                    hits += SearchHit(
                        kind = SearchKind.JOURNAL,
                        title = entry.title.ifBlank { entry.body.take(40) },
                        // The date only: the line under the row already says where it came from,
                        // and saying it twice read like a bug.
                        subtitle = java.time.format.DateTimeFormatter
                            .ofPattern(
                                "d MMMM yyyy",
                                if (arabic) java.util.Locale("ar", "EG") else java.util.Locale.ENGLISH
                            )
                            .format(
                                java.time.Instant.ofEpochMilli(entry.createdAtMillis)
                                    .atZone(java.time.ZoneId.systemDefault())
                            ),
                        targetId = entry.id.toString(),
                        privateToPhone = true
                    )
                }
            }

            // The care actions she can search are the ones the plan can actually offer today.
            CareNeed.entries.flatMap { need -> TakeCarePlans.plan(need, 0) }.distinctBy { it.id }.forEach { action ->
                if (action.titleAr.contains(needle) || action.titleEn.contains(needle, ignoreCase = true)) {
                    hits += SearchHit(
                        kind = SearchKind.ACTIVITY,
                        title = if (arabic) action.titleAr else action.titleEn,
                        subtitle = if (arabic) "حاجة تريّحك" else "Something that helps",
                        targetId = action.id
                    )
                }
            }

            hits.take(40)
        }
    }
}
