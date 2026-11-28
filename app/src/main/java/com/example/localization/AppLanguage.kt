package com.example.localization

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean
) {
    HEBREW("he", "עברית", "עברית", isRtl = true),
    RUSSIAN("ru", "Русский", "Русский", isRtl = false),
    ENGLISH("en", "English", "English", isRtl = false);

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return values().firstOrNull { it.code.equals(code, ignoreCase = true) } ?: HEBREW
        }
    }
}
