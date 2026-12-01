package com.denizcan.astrosea.presentation.more

import com.denizcan.astrosea.presentation.more.ZodiacSign.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedZodiacTest {
    private val details = ZodiacBirthDetails.fromProfile("04.07.1990", "18:30", "Berlin", "Germany")!!
    private val signs = ZodiacSigns(CANCER, SAGITTARIUS, SAGITTARIUS)
    private val saved = SavedZodiac(details.key, signs)

    @Test
    fun firestoreRecordIsReusableWithEquivalentOnboardingAndProfileDates() {
        val onboarding = ZodiacBirthDetails.fromProfile("4/7/1990", "18:30", " Berlin ", "GERMANY")!!
        val record = saved.toFirestore()
        assertEquals(setOf("version", "birthKey", "sun", "rising", "moon"), record.keys)
        assertTrue((record["birthKey"] as String).matches(Regex("[a-f0-9]{64}")))
        assertEquals(signs, SavedZodiac.fromFirestore(record)?.matching(onboarding))
    }

    @Test
    fun changingAnyBirthFieldInvalidatesTheSavedSigns() {
        val changedDetails = listOf(
            ZodiacBirthDetails.fromProfile("05.07.1990", "18:30", "Berlin", "Germany"),
            ZodiacBirthDetails.fromProfile("04.07.1990", "18:31", "Berlin", "Germany"),
            ZodiacBirthDetails.fromProfile("04.07.1990", "18:30", "Bremen", "Germany"),
            ZodiacBirthDetails.fromProfile("04.07.1990", "18:30", "Berlin", "France")
        )
        changedDetails.forEach { assertNull(saved.matching(it!!)) }
    }

    @Test
    fun absentAndInvalidFirestoreRecordsCanBeRecomputed() {
        val record = saved.toFirestore()
        assertNull(SavedZodiac.fromFirestore(null))
        assertNull(SavedZodiac.fromFirestore(record + ("moon" to "UNKNOWN")))
        assertNull(SavedZodiac.fromFirestore(record + ("version" to 0L)))
        assertNull(SavedZodiac.fromFirestore(record - "rising"))
        assertNull(ZodiacBirthDetails.fromFirestore(mapOf("birthDate" to "04.07.1990")))
        assertEquals(signs.copy(rising = null), SavedZodiac.fromFirestore(record + ("rising" to null))?.signs)
    }
}
