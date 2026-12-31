package com.er.forever.core.i18n

import java.util.Locale

enum class AppLanguage(val nativeLabel: String) {
    SYSTEM("跟随系统 / System / システム"),
    ZH("简体中文"),
    EN("English"),
    JA("日本語");

    companion object {
        fun fromKey(raw: String?): AppLanguage {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
        }

        fun resolveEffective(selected: AppLanguage, systemLocale: Locale = Locale.getDefault()): AppLanguage {
            if (selected != SYSTEM) return selected
            return when (systemLocale.language.lowercase(Locale.ROOT)) {
                "ja" -> JA
                "en" -> EN
                else -> ZH
            }
        }
    }
}
