package com.denizcan.astrosea.presentation.more

import com.denizcan.astrosea.presentation.more.ZodiacSign.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ZodiacCalculatorTest {
    private val istanbul = ZodiacPlace(41.01384, 28.94966, ZoneId.of("Europe/Istanbul"))
    private val berlin = ZodiacPlace(52.52437, 13.41053, ZoneId.of("Europe/Berlin"))

    @Test
    fun parsesProfileAndRegistrationDateFormats() {
        val expected = LocalDateTime.of(1990, 7, 4, 18, 30)
        assertEquals(expected, ZodiacCalculator.birthMoment("04/07/1990", "18:30"))
        assertEquals(expected, ZodiacCalculator.birthMoment("04.07.1990", "18:30"))
        assertEquals(expected, ZodiacCalculator.birthMoment("٠٤.٠٧.١٩٩٠", "١٨:٣٠"))
        assertNull(ZodiacCalculator.birthMoment("31/02/1990", "18:30"))
        assertNull(ZodiacCalculator.birthMoment("04/07/1990", "24:00"))
    }

    @Test
    fun calculatesSignsOnBothSidesOfTheSpringEquinox() {
        // Swiss Ephemeris reference positions, 2024-03-20 at 03:00 and 04:00 UTC.
        assertEquals(
            ZodiacSigns(PISCES, AQUARIUS, LEO),
            ZodiacCalculator.calculate(LocalDateTime.of(2024, 3, 20, 6, 0), istanbul)
        )
        assertEquals(
            ZodiacSigns(ARIES, PISCES, LEO),
            ZodiacCalculator.calculate(LocalDateTime.of(2024, 3, 20, 7, 0), istanbul)
        )
    }

    @Test
    fun usesBirthplacesHistoricalSummerTime() {
        // Swiss Ephemeris, 1990-07-04 at 16:30 UTC (18:30 local).
        assertEquals(
            ZodiacSigns(CANCER, SAGITTARIUS, SAGITTARIUS),
            ZodiacCalculator.calculate(LocalDateTime.of(1990, 7, 4, 18, 30), berlin)
        )
    }

    @Test
    fun skipsNonexistentLocalTimeAndKeepsAgreedSignsDuringRepeatedHour() {
        assertNull(ZodiacCalculator.calculate(LocalDateTime.of(2018, 3, 25, 2, 30), berlin))
        // The 00:30 and 01:30 UTC reference charts have identical signs.
        assertEquals(
            ZodiacSigns(SCORPIO, VIRGO, GEMINI),
            ZodiacCalculator.calculate(LocalDateTime.of(2018, 10, 28, 2, 30), berlin)
        )
    }
}
