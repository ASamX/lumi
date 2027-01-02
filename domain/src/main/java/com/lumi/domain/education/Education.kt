package com.lumi.domain.education

import java.time.LocalDate

/** The six shelves the blueprint names for the educational library. */
enum class ArticleCategory { PMS, CYCLE_BASICS, SLEEP, NUTRITION, EMOTIONAL, SEEK_HELP }

/**
 * One article.
 *
 * Every article carries the date it was last checked and where its facts come from, because an
 * undated, unsourced page about her body is worth nothing. The wording avoids claims about what
 * will happen to her: it says what is usually true, and when to ask a doctor instead.
 */
data class Article(
    val id: String,
    val category: ArticleCategory,
    val titleEn: String,
    val titleAr: String,
    val paragraphsEn: List<String>,
    val paragraphsAr: List<String>,
    /** Shown as "reviewed on", never as a promise that the facts cannot change. */
    val reviewedOn: LocalDate,
    val sourceName: String,
    val sourceUrl: String,
    val readMinutes: Int = 3
) {
    val paragraphs: (Boolean) -> List<String> get() = { arabic -> if (arabic) paragraphsAr else paragraphsEn }
    fun title(arabic: Boolean): String = if (arabic) titleAr else titleEn
}

/** The library, behind an interface so the screens never reach into the data module. */
interface EducationRepository {
    fun articles(): List<Article>
    fun byCategory(category: ArticleCategory): List<Article>
    fun article(id: String): Article?
}
