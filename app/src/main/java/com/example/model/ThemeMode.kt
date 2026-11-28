package com.example.model

enum class ThemeMode(val code: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromCode(code: String?): ThemeMode = when (code) {
            "dark" -> DARK
            "light" -> LIGHT
            else -> SYSTEM
        }
    }
}
