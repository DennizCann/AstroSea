package com.denizcan.astrosea.util

import android.content.Context
import com.denizcan.astrosea.notifications.PremiumReminderScheduler
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth

/** Optional choices stay on this installation and are never inferred from reading the notice. */
object PrivacyPreferences {
    const val NOTICE_VERSION = "2026-11-04"
    private const val FILE = "privacy_choices"
    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private fun marketingKey(uid: String) = "premium_promotions_$uid"

    fun analyticsEnabled(context: Context) = prefs(context).getBoolean("analytics", false)
    fun noticeRead(context: Context) = prefs(context).getString("notice_read", null) == NOTICE_VERSION
    fun markNoticeRead(context: Context) {
        prefs(context).edit().putString("notice_read", NOTICE_VERSION).apply()
    }

    fun promotionsEnabled(context: Context): Boolean {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return false
        return prefs(context).getBoolean(marketingKey(uid), false)
    }

    fun initialize(context: Context) {
        // Migrate old versions which saved a raw password. Firebase manages the signed-in session.
        context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE).edit()
            .remove("saved_password").apply()
        applyAnalyticsChoice(context, analyticsEnabled(context))
        if (!promotionsEnabled(context)) PremiumReminderScheduler.cancelAllReminders(context)
    }

    fun setAnalyticsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean("analytics", enabled)
            .putString("analytics_notice_version", NOTICE_VERSION)
            .putLong("analytics_changed_at", System.currentTimeMillis()).apply()
        applyAnalyticsChoice(context, enabled)
        if (!enabled) FirebaseAnalytics.getInstance(context).resetAnalyticsData()
    }

    private fun applyAnalyticsChoice(context: Context, enabled: Boolean) {
        val analytics = FirebaseAnalytics.getInstance(context.applicationContext)
        analytics.setConsent(mapOf(
            FirebaseAnalytics.ConsentType.ANALYTICS_STORAGE to if (enabled)
                FirebaseAnalytics.ConsentStatus.GRANTED else FirebaseAnalytics.ConsentStatus.DENIED,
            FirebaseAnalytics.ConsentType.AD_STORAGE to FirebaseAnalytics.ConsentStatus.DENIED,
            FirebaseAnalytics.ConsentType.AD_USER_DATA to FirebaseAnalytics.ConsentStatus.DENIED,
            FirebaseAnalytics.ConsentType.AD_PERSONALIZATION to FirebaseAnalytics.ConsentStatus.DENIED
        ))
        analytics.setAnalyticsCollectionEnabled(enabled)
    }

    fun setPromotionsEnabled(context: Context, enabled: Boolean) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        prefs(context).edit().putBoolean(marketingKey(uid), enabled)
            .putString("promotions_notice_version_$uid", NOTICE_VERSION)
            .putLong("promotions_changed_at_$uid", System.currentTimeMillis()).apply()
        if (enabled) PremiumReminderScheduler.scheduleInstantReminder(context)
        else PremiumReminderScheduler.cancelAllReminders(context)
    }

    fun clearAfterAccountDeletion(context: Context, deletedUid: String?) {
        deletedUid?.let { uid ->
            prefs(context).edit().remove(marketingKey(uid))
                .remove("promotions_notice_version_$uid").remove("promotions_changed_at_$uid").apply()
        }
        setAnalyticsEnabled(context, false)
        PremiumReminderScheduler.cancelAllReminders(context)
        context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE).edit().clear().apply()
    }
}
