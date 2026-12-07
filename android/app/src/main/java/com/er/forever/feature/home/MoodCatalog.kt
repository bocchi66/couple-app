package com.er.forever.feature.home

data class MoodOption(
    val key: String,
    val emoji: String,
    val label: String
)

object MoodCatalog {
    val options = listOf(
        MoodOption("happy", "😊", "开心"),
        MoodOption("sweet", "🥰", "甜蜜"),
        MoodOption("miss", "💭", "想你"),
        MoodOption("calm", "🍵", "平静"),
        MoodOption("excited", "✨", "期待"),
        MoodOption("hungry", "🍰", "嘴馋"),
        MoodOption("tired", "🥱", "累了"),
        MoodOption("sad", "🥺", "求抱抱")
    )

    fun find(key: String, customOptions: List<MoodOption> = emptyList()): MoodOption? {
        return customOptions.firstOrNull { it.key == key } ?: options.firstOrNull { it.key == key }
    }
}
