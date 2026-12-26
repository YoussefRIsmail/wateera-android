package com.wateera.app.core.prayer

import com.wateera.app.core.preferences.CalculationMethod
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class CityPreset(
    val nameAr: String,
    val nameEn: String,
    val lat: Double,
    val lon: Double,
    val timeZoneId: String,
    val defaultMethod: CalculationMethod
)

object CityCatalog {
    val cities = listOf(
        CityPreset("القاهرة", "Cairo", 30.0444, 31.2357, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("الإسكندرية", "Alexandria", 31.2001, 29.9187, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("الجيزة", "Giza", 30.0131, 31.2089, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("المنصورة", "Mansoura", 31.0409, 31.3785, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("طنطا", "Tanta", 30.7865, 31.0004, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("أسيوط", "Asyut", 27.1809, 31.1837, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("الأقصر", "Luxor", 25.6872, 32.6396, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("أسوان", "Aswan", 24.0889, 32.8998, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("الإسماعيلية", "Ismailia", 30.5965, 32.2715, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("بورسعيد", "Port Said", 31.2653, 32.3019, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("السويس", "Suez", 29.9668, 32.5498, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("الرياض", "Riyadh", 24.7136, 46.6753, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("جدة", "Jeddah", 21.4858, 39.1925, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("مكة المكرمة", "Makkah", 21.3891, 39.8579, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("المدينة المنورة", "Madinah", 24.5247, 39.5692, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("دبي", "Dubai", 25.2048, 55.2708, "Asia/Dubai", CalculationMethod.GULF),
        CityPreset("عمّان", "Amman", 31.9454, 35.9284, "Asia/Amman", CalculationMethod.MWL),
        CityPreset("إسطنبول", "Istanbul", 41.0082, 28.9784, "Europe/Istanbul", CalculationMethod.MWL),
        CityPreset("لندن", "London", 51.5072, -0.1276, "Europe/London", CalculationMethod.MWL),
        CityPreset("نيويورك", "New York", 40.7128, -74.0060, "America/New_York", CalculationMethod.ISNA)
    )
}

data class DailyPrayerTimes(
    val date: LocalDate,
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int
) {
    fun minutesFor(name: String): Int = when (name) {
        "FAJR" -> fajrMinutes
        "SUNRISE" -> sunriseMinutes
        "DHUHR" -> dhuhrMinutes
        "ASR" -> asrMinutes
        "MAGHRIB" -> maghribMinutes
        "ISHA" -> ishaMinutes
        else -> dhuhrMinutes
    }

    fun asList(): List<Triple<String, String, Int>> = listOf(
        Triple("FAJR", "الفجر", fajrMinutes),
        Triple("SUNRISE", "الشروق", sunriseMinutes),
        Triple("DHUHR", "الظهر", dhuhrMinutes),
        Triple("ASR", "العصر", asrMinutes),
        Triple("MAGHRIB", "المغرب", maghribMinutes),
        Triple("ISHA", "العشاء", ishaMinutes)
    )

    fun nextPrayer(nowMinutes: Int): Triple<String, String, Int> {
        val fard = asList().filter { it.first != "SUNRISE" }
        return fard.firstOrNull { it.third > nowMinutes } ?: Triple("FAJR", "الفجر", fajrMinutes + 1440)
    }

    companion object {
        fun formatMinutes12h(minutes: Int, isArabic: Boolean = true): String {
            val m = ((minutes % 1440) + 1440) % 1440
            val h24 = m / 60
            val min = m % 60
            val isPm = h24 >= 12
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            val period = if (isArabic) (if (isPm) "م" else "ص") else (if (isPm) "PM" else "AM")
            return "%d:%02d %s".format(h12, min, period)
        }
    }
}

/**
 * 100% On-device astronomical prayer time & Qibla calculator (pure Kotlin, zero network).
 */
object PrayerEngine {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        method: CalculationMethod = CalculationMethod.EGYPT,
        hanafiAsr: Boolean = false
    ): DailyPrayerTimes {
        val zone = runCatching { ZoneId.of(timeZoneId) }.getOrDefault(ZoneId.of("Africa/Cairo"))
        val tzHours = date.atTime(LocalTime.NOON).atZone(zone).offset.totalSeconds / 3600.0
        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d

        val ra = fixHour(datan2(dcos(e) * dsin(l), dcos(l)) / 15.0)
        val decl = dasin(dsin(e) * dsin(l))
        val eqT = q / 15.0 - ra

        val dhuhrHour = 12.0 + tzHours - longitude / 15.0 - eqT
        val sunriseDelta = sunAngleTime(0.833, latitude, decl)
        val fajrDelta = sunAngleTime(method.fajrAngle, latitude, decl)
        val asrShadowFactor = if (hanafiAsr) 2.0 else 1.0
        val asrAltitude = darccot(asrShadowFactor + dtan(abs(latitude - decl)))
        val asrDelta = sunAngleTime(-asrAltitude, latitude, decl)

        val sunriseHour = dhuhrHour - sunriseDelta
        val maghribHour = dhuhrHour + sunriseDelta
        val fajrHour = dhuhrHour - fajrDelta
        val asrHour = dhuhrHour + asrDelta
        val ishaHour = if (method.ishaIntervalMinutes != null) {
            maghribHour + method.ishaIntervalMinutes / 60.0
        } else {
            dhuhrHour + sunAngleTime(method.ishaAngle, latitude, decl)
        }

        // Standard Egypt/Middle East safety rounding (+2 min for Dhuhr)
        return DailyPrayerTimes(
            date = date,
            fajrMinutes = toMinutes(fajrHour),
            sunriseMinutes = toMinutes(sunriseHour),
            dhuhrMinutes = toMinutes(dhuhrHour + 2.0 / 60.0),
            asrMinutes = toMinutes(asrHour),
            maghribMinutes = toMinutes(maghribHour),
            ishaMinutes = toMinutes(ishaHour)
        )
    }

    /**
     * Qibla bearing in degrees clockwise from true North (0..360).
     */
    fun qiblaBearingDegrees(latitude: Double, longitude: Double): Double {
        val phiK = Math.toRadians(KAABA_LAT)
        val phi = Math.toRadians(latitude)
        val deltaLon = Math.toRadians(KAABA_LON - longitude)
        val y = sin(deltaLon)
        val x = cos(phi) * tan(phiK) - sin(phi) * cos(deltaLon)
        return ((Math.toDegrees(atan2(y, x)) % 360.0) + 360.0) % 360.0
    }

    fun formatHijriDate(date: LocalDate, offsetDays: Int = 0, isArabic: Boolean = true): String {
        val adjusted = date.plusDays(offsetDays.toLong())
        val hijrah = HijrahDate.from(adjusted)
        val day = hijrah.get(ChronoField.DAY_OF_MONTH)
        val month = hijrah.get(ChronoField.MONTH_OF_YEAR)
        val year = hijrah.get(ChronoField.YEAR)
        val monthsAr = arrayOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
        val monthsEn = arrayOf(
            "Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II",
            "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
        )
        val monthName = if (isArabic) monthsAr[(month - 1).coerceIn(0, 11)] else monthsEn[(month - 1).coerceIn(0, 11)]
        return if (isArabic) "$day $monthName $year هـ" else "$day $monthName $year AH"
    }

    private fun toMinutes(hours: Double): Int {
        val normalized = ((hours % 24.0) + 24.0) % 24.0
        return (normalized * 60.0 + 0.5).toInt().coerceIn(0, 1439)
    }

    private fun sunAngleTime(angle: Double, lat: Double, decl: Double): Double {
        val num = -dsin(angle) - dsin(lat) * dsin(decl)
        val den = dcos(lat) * dcos(decl)
        val cosVal = (num / den).coerceIn(-1.0, 1.0)
        return dacos(cosVal) / 15.0
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun dasin(x: Double) = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun dacos(x: Double) = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun datan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun darccot(x: Double) = Math.toDegrees(atan(1.0 / x))
    private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
    private fun fixHour(a: Double): Double = ((a % 24.0) + 24.0) % 24.0
}
