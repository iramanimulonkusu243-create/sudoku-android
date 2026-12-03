package me.zakharenka.sudoku.data

/** How the digits 1–9 are written on the board and the keypad. */
enum class NumeralStyle(val key: String) {
    ARABIC("arabic"),
    ROMAN("roman"),
    ;

    fun format(value: Int): String = when (this) {
        ARABIC -> value.toString()
        ROMAN -> ROMAN_DIGITS.getOrElse(value) { value.toString() }
    }

    companion object {
        private val ROMAN_DIGITS = listOf("", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX")

        fun fromKey(key: String?): NumeralStyle = entries.firstOrNull { it.key == key } ?: ARABIC
    }
}
