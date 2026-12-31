package com.er.forever.core.model

import com.er.forever.feature.home.MoodOption
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

@Serializable
data class CustomMoodItem(
    val key: String = "",
    val emoji: String = "💗",
    val label: String = ""
)

@Serializable
data class BucketCategoryItem(
    val key: String = "",
    val emoji: String = "✨",
    val label: String = ""
)

@Serializable
data class HomeModuleConfig(
    val key: String,
    val visible: Boolean = true
)

enum class HomeModuleKey(val key: String, val label: String) {
    TODAY_MOOD("today_mood", "今日心情"),
    MOOD_CALENDAR("mood_calendar", "心情日历"),
    BUCKET_LIST("bucket_list", "恋爱清单"),
    ANNIVERSARIES("anniversaries", "纪念日"),
    RECENT_ACTIVITY("recent_activity", "最近动态")
}

object PersonalizationDefaults {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val DEFAULT_HOME_LAYOUT: List<HomeModuleConfig> = HomeModuleKey.entries.map {
        HomeModuleConfig(key = it.key, visible = true)
    }

    val DEFAULT_HOME_MOODS: List<CustomMoodItem> = listOf(
        CustomMoodItem("happy", "😊", "开心"),
        CustomMoodItem("sweet", "🥰", "甜蜜"),
        CustomMoodItem("miss", "💭", "想你"),
        CustomMoodItem("calm", "🍵", "平静"),
        CustomMoodItem("excited", "✨", "期待"),
        CustomMoodItem("hungry", "🍰", "嘴馋"),
        CustomMoodItem("tired", "🥱", "累了"),
        CustomMoodItem("sad", "🥺", "求抱抱")
    )

    val DEFAULT_DIARY_MOOD_TAGS: List<String> = listOf("开心", "甜蜜", "平静", "想你", "充实", "有点累")

    val DEFAULT_DIARY_WEATHER_TAGS: List<String> = listOf("晴", "多云", "小雨", "微风", "夜晚")

    val DEFAULT_BUCKET_CATEGORIES: List<BucketCategoryItem> = listOf(
        BucketCategoryItem("romance", "💕", "浪漫日常"),
        BucketCategoryItem("adventure", "🌍", "旅行冒险"),
        BucketCategoryItem("life", "🏡", "共同生活"),
        BucketCategoryItem("ritual", "✨", "仪式感")
    )

    fun decodeHomeLayout(raw: String): List<HomeModuleConfig> {
        if (raw.isBlank()) return DEFAULT_HOME_LAYOUT
        val parsed = runCatching {
            json.decodeFromString(ListSerializer(HomeModuleConfig.serializer()), raw)
        }.getOrDefault(emptyList())
        if (parsed.isEmpty()) return DEFAULT_HOME_LAYOUT
        val validKeys = HomeModuleKey.entries.map { it.key }.toSet()
        val seen = mutableSetOf<String>()
        val result = mutableListOf<HomeModuleConfig>()
        parsed.forEach { item ->
            if (item.key in validKeys && seen.add(item.key)) {
                result.add(item)
            }
        }
        HomeModuleKey.entries.forEach { def ->
            if (def.key !in seen) {
                result.add(HomeModuleConfig(key = def.key, visible = true))
            }
        }
        return result
    }

    fun encodeHomeLayout(items: List<HomeModuleConfig>): String {
        return json.encodeToString(ListSerializer(HomeModuleConfig.serializer()), items)
    }

    fun decodeCustomMoods(raw: String): List<CustomMoodItem> {
        if (raw.isBlank()) return DEFAULT_HOME_MOODS
        val parsed = runCatching {
            json.decodeFromString(ListSerializer(CustomMoodItem.serializer()), raw)
        }.getOrDefault(emptyList())
            .filter { it.key.isNotBlank() && it.label.isNotBlank() }
            .take(8)
        return parsed.ifEmpty { DEFAULT_HOME_MOODS }
    }

    fun encodeCustomMoods(items: List<CustomMoodItem>): String {
        return json.encodeToString(ListSerializer(CustomMoodItem.serializer()), items.take(8))
    }

    fun toMoodOptions(items: List<CustomMoodItem>): List<MoodOption> {
        return items.map { MoodOption(key = it.key, emoji = it.emoji.ifBlank { "💗" }, label = it.label) }
    }

    fun decodeStringTags(raw: String, fallback: List<String>): List<String> {
        if (raw.isBlank()) return fallback
        val parsed = runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), raw)
        }.getOrDefault(emptyList())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return parsed.ifEmpty { fallback }
    }

    fun encodeStringTags(items: List<String>): String {
        return json.encodeToString(ListSerializer(String.serializer()), items)
    }

    fun decodeBucketCategories(raw: String): List<BucketCategoryItem> {
        if (raw.isBlank()) return DEFAULT_BUCKET_CATEGORIES
        val parsed = runCatching {
            json.decodeFromString(ListSerializer(BucketCategoryItem.serializer()), raw)
        }.getOrDefault(emptyList())
            .filter { it.key.isNotBlank() && it.label.isNotBlank() }
            .distinctBy { it.key }
            .take(12)
        return parsed.ifEmpty { DEFAULT_BUCKET_CATEGORIES }
    }

    fun encodeBucketCategories(items: List<BucketCategoryItem>): String {
        return json.encodeToString(ListSerializer(BucketCategoryItem.serializer()), items.take(12))
    }
}
