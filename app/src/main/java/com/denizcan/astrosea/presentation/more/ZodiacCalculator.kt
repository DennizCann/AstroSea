package com.denizcan.astrosea.presentation.more

import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.rotationEqdEct
import io.github.cosinekitty.astronomy.rotationHorEqd
import io.github.cosinekitty.astronomy.sunPosition
import java.time.DateTimeException
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

internal data class ZodiacPlace(val latitude: Double, val longitude: Double, val zone: ZoneId) {
    init {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
    }
}

data class ZodiacSigns(val sun: ZodiacSign, val rising: ZodiacSign?, val moon: ZodiacSign)

enum class ZodiacSign {
    ARIES, TAURUS, GEMINI, CANCER, LEO, VIRGO, LIBRA, SCORPIO, SAGITTARIUS, CAPRICORN, AQUARIUS, PISCES;

    companion object {
        fun forLongitude(longitude: Double): ZodiacSign {
            val wrapped = ((longitude % 360.0) + 360.0) % 360.0
            return entries[(wrapped / 30.0).toInt()]
        }
    }
}

internal object ZodiacCalculator {
    private val datePattern = Regex("""(\d{1,2})([/.])(\d{1,2})\2(\d{4})""")
    private val timePattern = Regex("""(\d{1,2}):(\d{2})""")

    fun birthMoment(date: String, time: String): LocalDateTime? {
        val birthDate = datePattern.matchEntire(date.asciiDigits()) ?: return null
        val birthTime = timePattern.matchEntire(time.asciiDigits()) ?: return null
        return try {
            LocalDateTime.of(
                birthDate.groupValues[4].toInt(),
                birthDate.groupValues[3].toInt(),
                birthDate.groupValues[1].toInt(),
                birthTime.groupValues[1].toInt(),
                birthTime.groupValues[2].toInt()
            )
        } catch (_: DateTimeException) {
            null
        }
    }

    fun calculate(birthMoment: LocalDateTime, place: ZodiacPlace): ZodiacSigns? {
        // In a clock gap no such time exists. During a repeated hour, require that both
        // possible instants give the same signs before showing them.
        return place.zone.rules.getValidOffsets(birthMoment)
            .map { calculateAt(birthMoment, it, place) }
            .distinct()
            .singleOrNull()
    }

    private fun calculateAt(moment: LocalDateTime, offset: ZoneOffset, place: ZodiacPlace): ZodiacSigns {
        val utc = moment.atOffset(offset).withOffsetSameInstant(ZoneOffset.UTC)
        val time = Time(utc.year, utc.monthValue, utc.dayOfMonth, utc.hour, utc.minute, 0.0)
        return ZodiacSigns(
            sun = ZodiacSign.forLongitude(sunPosition(time).elon),
            rising = risingLongitude(time, place)?.let(ZodiacSign::forLongitude),
            moon = ZodiacSign.forLongitude(eclipticGeoMoon(time).lon)
        )
    }

    private fun risingLongitude(time: Time, place: ZodiacPlace): Double? {
        val observer = Observer(place.latitude, place.longitude, 0.0)
        val toEcliptic = rotationHorEqd(time, observer) combine rotationEqdEct(time)
        val up = toEcliptic.rotate(Vector(0.0, 0.0, 1.0, time))
        val west = toEcliptic.rotate(Vector(0.0, 1.0, 0.0, time))

        // Intersect the horizon with the ecliptic, then select the eastern intersection.
        val x = -up.y
        val y = up.x
        val length = hypot(x, y)
        if (length < 1e-12) return null
        val westProjection = x * west.x + y * west.y
        if (abs(westProjection) < 1e-12 * length) return null
        val angle = Math.toDegrees(atan2(y, x))
        return if (westProjection > 0) angle + 180.0 else angle
    }

    private fun String.asciiDigits(): String = trim().map { char ->
        char.digitToIntOrNull()?.digitToChar() ?: char
    }.joinToString("")
}
