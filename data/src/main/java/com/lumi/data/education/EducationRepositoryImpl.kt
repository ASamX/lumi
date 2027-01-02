package com.lumi.data.education

import com.lumi.domain.education.Article
import com.lumi.domain.education.ArticleCategory
import com.lumi.domain.education.EducationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EducationRepositoryImpl @Inject constructor() : EducationRepository {
    override fun articles(): List<Article> = EducationLibrary.articles
    override fun byCategory(category: ArticleCategory): List<Article> = EducationLibrary.byCategory(category)
    override fun article(id: String): Article? = EducationLibrary.article(id)
}
