package me.zakharenka.sudoku.data

enum class ThemeMode(val key: String) {
    LAKE("lake"),
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: LIGHT
    }
}
