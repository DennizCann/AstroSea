package com.denizcan.astrosea.util

import android.content.Context
import android.os.Bundle
import com.denizcan.astrosea.BuildConfig
import com.google.firebase.analytics.FirebaseAnalytics

/** Usage events only: never pass profile data, reading text or exception messages. */
internal object AppAnalytics {
    fun log(context: Context, event: String, vararg parameters: Pair<String, String>) {
        if (!PrivacyPreferences.analyticsEnabled(context)) return
        // Analytics must never interrupt a reading, an ad reward or a purchase.
        runCatching {
            FirebaseAnalytics.getInstance(context.applicationContext).logEvent(event, Bundle().apply {
                putString("app_build_type", if (BuildConfig.DEBUG) "debug" else "release")
                parameters.forEach { (key, value) -> putString(key, value) }
            })
        }
    }

    // Fixed, language-independent values; unknown input is never sent verbatim.
    fun spreadId(readingType: String): String = when (readingType.trim()) {
        "GÜNLÜK AÇILIM" -> "daily_reading"
        "TEK KART AÇILIMI" -> "single_card_reading"
        "EVET – HAYIR AÇILIMI" -> "yes_no_reading"
        "GEÇMİŞ, ŞİMDİ, GELECEK" -> "past_present_future"
        "DURUM, AKSİYON, SONUÇ" -> "situation_action_result"
        "İLİŞKİ AÇILIMI" -> "relationship_reading"
        "UYUMLULUK AÇILIMI" -> "compatibility_reading"
        "DETAYLI İLİŞKİ AÇILIMI" -> "detailed_relationship_reading"
        "MÜCADELELER AÇILIMI" -> "challenges_reading"
        "TAMAM MI, DEVAM MI" -> "continue_or_stop_reading"
        "GELECEĞİNE GİDEN YOL" -> "path_to_future_reading"
        "İŞ YERİNDEKİ PROBLEMLER" -> "workplace_problems_reading"
        "FİNANSAL DURUM" -> "financial_situation_reading"
        else -> "unknown"
    }

    fun premiumSource(route: String?): String = when (route?.substringBefore('/')) {
        "home" -> "home"
        "profile" -> "profile"
        "more" -> "more"
        "general_reading_detail" -> "reading"
        "introduction_popup" -> "introduction"
        else -> "other"
    }

    fun featureName(route: String?): String? {
        val name = route?.substringBefore('/') ?: return null
        return name.takeIf { it in setOf(
            "home", "profile", "horoscope", "birth_chart", "motivation", "tarot_meanings",
            "tarot_detail", "notifications", "general_readings", "relationship_readings",
            "career_reading", "more"
        ) } // Never send auth routes, arguments or arbitrary navigation values.
    }
}
