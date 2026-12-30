package com.wateera.app.core.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.wateera.app.core.preferences.AppLocaleMode
import java.util.Locale

/**
 * Centralized localization & numeral helper for Wateera v3.1+.
 * Supports instant per-app switching across Egyptian Arabic (ar-EG), MSA (ar),
 * English (en), and System Default on Android 8–16.
 */
object LocaleHelper {
    const val TAG_SYSTEM = ""
    const val TAG_EGYPTIAN = "ar-EG"
    const val TAG_MSA = "ar"
    const val TAG_ENGLISH = "en"

    private val EASTERN_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun applyAppLocale(tag: String) {
        val locales = if (tag.isBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun applyAppLocale(mode: AppLocaleMode) = applyAppLocale(mode.tag)

    fun isRtlLocale(tag: String? = null): Boolean {
        val resolved = tag?.takeIf { it.isNotBlank() }
            ?: AppCompatDelegate.getApplicationLocales().toLanguageTags().takeIf { it.isNotBlank() }
            ?: Locale.getDefault().toLanguageTag()
        val lang = resolved.lowercase(Locale.ROOT).substringBefore('-')
        return lang == "ar" || lang == "ur" || lang == "fa" || lang == "he"
    }

    /**
     * Wraps LTR tokens (phone numbers, emails, URLs, version tags, percentages)
     * in Unicode Left-to-Right Isolate characters (U+2066..U+2069) so they never
     * scramble inside RTL Arabic sentences.
     */
    fun ltrIsolate(text: String): String = "\u2066$text\u2069"

    /**
     * Converts Western digits (0-9) to Eastern Arabic digits (٠-٩) only when requested.
     * Western tabular digits remain the clean default for clocks & counters.
     */
    fun formatDigits(input: String, useEasternArabic: Boolean): String {
        if (!useEasternArabic) return input
        return buildString(input.length) {
            input.forEach { ch ->
                if (ch in '0'..'9') append(EASTERN_DIGITS[ch - '0']) else append(ch)
            }
        }
    }

    fun activeLanguageLabel(mode: AppLocaleMode): String = when (mode) {
        AppLocaleMode.EGYPTIAN -> "العربية (مصر)"
        AppLocaleMode.MSA -> "العربية (الفصحى)"
        AppLocaleMode.ENGLISH -> "English"
    }
}
