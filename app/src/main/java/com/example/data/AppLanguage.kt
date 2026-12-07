package com.example.data

enum class AppLanguage {
    TAMIL,
    ENGLISH
}

fun AppLanguage.t(tamil: String, english: String): String =
    if (this == AppLanguage.TAMIL) tamil else english
