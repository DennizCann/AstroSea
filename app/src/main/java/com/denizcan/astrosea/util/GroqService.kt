package com.denizcan.astrosea.util

import android.content.Context
import android.util.Log
import com.denizcan.astrosea.model.ReadingFormat
import com.denizcan.astrosea.model.TarotCard
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class GroqService(private val context: Context) {
    private val functions = FirebaseFunctions.getInstance("europe-west1")

    suspend fun generateTarotReading(
        readingType: String,
        drawnCards: List<TarotCard>,
        readingFormat: ReadingFormat
    ): String? {
        var requestStarted = false
        val spread = AppAnalytics.spreadId(readingType)
        return try {
            val request = tarotReadingRequest(
                readingFormat.id,
                if (LanguageManager.isTurkish(context)) "tr" else "en",
                drawnCards.map { it.id },
                readingFormat.cardCount
            )
            AppAnalytics.log(context, "reading_requested", "spread_id" to spread)
            requestStarted = true
            val result = functions.getHttpsCallable("generateTarotReading").call(request).await()
            val reading = ((result.getData() as? Map<*, *>)?.get("reading") as? String)?.takeIf { it.isNotBlank() }
            AppAnalytics.log(context, if (reading == null) "reading_failed" else "reading_succeeded", "spread_id" to spread)
            reading
        } catch (e: CancellationException) {
            if (requestStarted) AppAnalytics.log(context, "reading_cancelled", "spread_id" to spread)
            throw e
        } catch (e: Exception) {
            if (requestStarted) AppAnalytics.log(context, "reading_failed", "spread_id" to spread)
            Log.e("GroqService", "Tarot yorum isteği başarısız", e)
            null
        }
    }

    fun isAvailable(): Boolean = true
}
