package com.safechrome.browser.domain.model

data class ArticleContent(
    val title: String,
    val author: String?,
    val content: String,
    val url: String,
    val imageUrl: String?,
    val articleImages: List<ArticleImage>,
    val estimatedReadTime: Int,
    val videoUrl: String?
)

data class ArticleImage(
    val url: String,
    val alt: String
)

data class ReadingPreferences(
    val fontSize: Int = 18,
    val theme: ReadingTheme = ReadingTheme.LIGHT,
    val fontFamily: String = "-apple-system"
)

enum class ReadingTheme(val backgroundColor: String, val textColor: String) {
    LIGHT("#FFFFFF", "#333333"),
    SEPIA("#F4ECD8", "#5B4636"),
    DARK("#1A1A1A", "#E0E0E0")
}
