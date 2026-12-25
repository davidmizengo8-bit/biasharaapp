package com.example.data.i18n

enum class AppLanguage(val code: String, val label: String) {
    SW("sw", "Kiswahili"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}
