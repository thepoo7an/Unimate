package com.thepoo7an.unimate.presentation.util

import com.thepoo7an.unimate.domain.model.AppLanguage

/**
 * Converts ASCII digits to Persian digits when the active UI language is Persian.
 */
object PersianDigits {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun format(text: String, language: AppLanguage): String {
        if (language != AppLanguage.PERSIAN) return text
        return buildString(text.length) {
            for (ch in text) {
                if (ch in '0'..'9') {
                    append(persianDigits[ch - '0'])
                } else {
                    append(ch)
                }
            }
        }
    }

    fun formatNumber(value: Number, language: AppLanguage): String {
        val raw = when (value) {
            is Double -> if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
            is Float -> if (value % 1.0f == 0.0f) value.toInt().toString() else value.toString()
            else -> value.toString()
        }
        return format(raw, language)
    }

    fun formatDecimal(
        value: Double,
        decimals: Int = 2,
        language: AppLanguage
    ): String {
        val raw = "%.${decimals}f".format(java.util.Locale.US, value)
        return format(raw, language)
    }

    fun normalizeToAscii(input: String): String {
        return buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                    in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                    '٫', '،' -> append('.')
                    else -> append(ch)
                }
            }
        }
    }
}
