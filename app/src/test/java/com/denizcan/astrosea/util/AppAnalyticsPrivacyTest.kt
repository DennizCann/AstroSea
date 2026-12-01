package com.denizcan.astrosea.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppAnalyticsPrivacyTest {
    @Test fun authenticationRoutesAndUnknownValuesAreExcluded() {
        listOf(null, "auth", "email_validation/test@example.invalid/password", "profile_completion_2", "unexpected_personal_value")
            .forEach { assertNull(AppAnalytics.featureName(it)) }
    }

    @Test fun dynamicNavigationArgumentsAreNeverReported() {
        assertEquals("tarot_detail", AppAnalytics.featureName("tarot_detail/private_value"))
        assertEquals("reading", AppAnalytics.premiumSource("general_reading_detail/private_value"))
        assertEquals("other", AppAnalytics.premiumSource("email_validation/test@example.invalid/password"))
    }

    @Test fun unknownReadingNamesAreNotPassedThrough() {
        assertEquals("unknown", AppAnalytics.spreadId("test@example.invalid"))
        assertEquals("daily_reading", AppAnalytics.spreadId(" GÜNLÜK AÇILIM "))
    }
}
