package com.wateera.app.core.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.wateera.app.R

/**
 * Curated offline Arabic font library (6 bundled fonts in res/font/).
 */
enum class ArabicFontPreset(val labelAr: String, val labelEn: String, val descAr: String) {
    IBM_PLEX_ARABIC("IBM Plex Sans Arabic", "IBM Plex Sans Arabic", "عصري ونظيف (افتراضي)"),
    CAIRO("Cairo", "Cairo", "هندسي مميز للعناوين والكروت"),
    TAJAWAL("Tajawal", "Tajawal", "ناعم وودود ومريح للقراءة"),
    ALEXANDRIA("Alexandria", "Alexandria", "هندسي معاصر وأنيق"),
    RUBIK("Rubik", "Rubik", "دائري وحيوي (M3 Expressive)"),
    AMIRI("Amiri", "Amiri", "نسخ كلاسيكي للقرآن والأذكار")
}

/**
 * Curated offline English / Latin font library (6 bundled fonts in res/font/).
 */
enum class EnglishFontPreset(val label: String, val descAr: String) {
    PLUS_JAKARTA_SANS("Plus Jakarta Sans", "واجهة عصرية متوازنة (افتراضي)"),
    INTER("Inter", "معيار الوضوح والدقة"),
    OUTFIT("Outfit", "هندسي حيوي متناغم"),
    DM_SANS("DM Sans", "بسيط وأنيق"),
    SPACE_GROTESK("Space Grotesk", "تقني مميز للإحصائيات"),
    MERRIWEATHER("Merriweather", "دافئ ومريح للقراءة الطويلة")
}

@OptIn(ExperimentalTextApi::class)
private fun variableFamily(resId: Int): FontFamily = FontFamily(
    Font(
        resId = resId,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = resId,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = resId,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = resId,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

object WateeraFonts {
    private val IbmPlexArabicFamily by lazy {
        FontFamily(
            Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
            Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
            Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
            Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
        )
    }

    private val CairoFamily by lazy {
        FontFamily(
            Font(R.font.cairo_regular, FontWeight.Normal),
            Font(R.font.cairo_medium, FontWeight.Medium),
            Font(R.font.cairo_semibold, FontWeight.SemiBold),
            Font(R.font.cairo_bold, FontWeight.Bold)
        )
    }

    private val TajawalFamily by lazy {
        FontFamily(
            Font(R.font.tajawal_regular, FontWeight.Normal),
            Font(R.font.tajawal_medium, FontWeight.Medium),
            Font(R.font.tajawal_bold, FontWeight.SemiBold),
            Font(R.font.tajawal_bold, FontWeight.Bold)
        )
    }

    private val AlexandriaFamily by lazy { variableFamily(R.font.alexandria_var) }
    private val RubikFamily by lazy { variableFamily(R.font.rubik_var) }
    private val AmiriFamily by lazy {
        FontFamily(
            Font(R.font.amiri_regular, FontWeight.Normal),
            Font(R.font.amiri_regular, FontWeight.Medium),
            Font(R.font.amiri_bold, FontWeight.SemiBold),
            Font(R.font.amiri_bold, FontWeight.Bold)
        )
    }

    private val PlusJakartaSansFamily by lazy { variableFamily(R.font.plus_jakarta_sans_var) }
    private val InterFamily by lazy { variableFamily(R.font.inter_var) }
    private val OutfitFamily by lazy { variableFamily(R.font.outfit_var) }
    private val DmSansFamily by lazy { variableFamily(R.font.dm_sans_var) }
    private val SpaceGroteskFamily by lazy { variableFamily(R.font.space_grotesk_var) }
    private val MerriweatherFamily by lazy {
        FontFamily(
            Font(R.font.merriweather_regular, FontWeight.Normal),
            Font(R.font.merriweather_regular, FontWeight.Medium),
            Font(R.font.merriweather_bold, FontWeight.SemiBold),
            Font(R.font.merriweather_bold, FontWeight.Bold)
        )
    }

    val CodeMonoFamily: FontFamily by lazy { variableFamily(R.font.jetbrains_mono_var) }

    fun fontFamily(preset: ArabicFontPreset): FontFamily = when (preset) {
        ArabicFontPreset.IBM_PLEX_ARABIC -> IbmPlexArabicFamily
        ArabicFontPreset.CAIRO -> CairoFamily
        ArabicFontPreset.TAJAWAL -> TajawalFamily
        ArabicFontPreset.ALEXANDRIA -> AlexandriaFamily
        ArabicFontPreset.RUBIK -> RubikFamily
        ArabicFontPreset.AMIRI -> AmiriFamily
    }

    fun fontFamily(preset: EnglishFontPreset): FontFamily = when (preset) {
        EnglishFontPreset.PLUS_JAKARTA_SANS -> PlusJakartaSansFamily
        EnglishFontPreset.INTER -> InterFamily
        EnglishFontPreset.OUTFIT -> OutfitFamily
        EnglishFontPreset.DM_SANS -> DmSansFamily
        EnglishFontPreset.SPACE_GROTESK -> SpaceGroteskFamily
        EnglishFontPreset.MERRIWEATHER -> MerriweatherFamily
    }
}
