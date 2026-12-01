package com.denizcan.astrosea.presentation.more

import java.security.MessageDigest
import java.time.LocalDateTime
import java.util.Locale

internal data class ZodiacBirthDetails(
    val moment: LocalDateTime,
    val city: String,
    val country: String
) {
    // Persist a fingerprint so the birth details already in the profile need not be copied.
    val key: String = listOf(moment.toString(), city.lowercase(Locale.ROOT), country.lowercase(Locale.ROOT))
        .joinToString("") { "${it.length}:$it" }
        .toByteArray(Charsets.UTF_8)
        .let { MessageDigest.getInstance("SHA-256").digest(it) }
        .joinToString("") { "%02x".format(Locale.ROOT, it) }

    companion object {
        fun fromProfile(date: String, time: String, city: String, country: String): ZodiacBirthDetails? {
            val moment = ZodiacCalculator.birthMoment(date, time) ?: return null
            val trimmedCity = city.trim()
            val trimmedCountry = country.trim()
            if (trimmedCity.isEmpty() || trimmedCountry.isEmpty()) return null
            return ZodiacBirthDetails(moment, trimmedCity, trimmedCountry)
        }

        fun fromFirestore(data: Map<String, Any>?): ZodiacBirthDetails? = fromProfile(
            date = data?.get("birthDate") as? String ?: "",
            time = data?.get("birthTime") as? String ?: "",
            city = data?.get("city") as? String ?: "",
            country = data?.get("country") as? String ?: ""
        )
    }
}

data class SavedZodiac internal constructor(val birthKey: String, val signs: ZodiacSigns) {
    internal fun matching(details: ZodiacBirthDetails): ZodiacSigns? =
        signs.takeIf { birthKey == details.key }

    internal fun toFirestore(): Map<String, Any?> = mapOf(
        "version" to VERSION,
        "birthKey" to birthKey,
        "sun" to signs.sun.name,
        "rising" to signs.rising?.name,
        "moon" to signs.moon.name
    )

    companion object {
        internal const val FIELD = "zodiac"
        private const val VERSION = 1L

        internal fun fromFirestore(value: Any?): SavedZodiac? {
            val fields = value as? Map<*, *> ?: return null
            if (fields["version"] != VERSION || !fields.containsKey("rising")) return null
            val birthKey = fields["birthKey"] as? String ?: return null
            val sun = parseSign(fields["sun"]) ?: return null
            val moon = parseSign(fields["moon"]) ?: return null
            val rising = fields["rising"]?.let { parseSign(it) ?: return null }
            return SavedZodiac(birthKey, ZodiacSigns(sun, rising, moon))
        }

        private fun parseSign(value: Any?): ZodiacSign? =
            ZodiacSign.entries.firstOrNull { it.name == value }
    }
}
