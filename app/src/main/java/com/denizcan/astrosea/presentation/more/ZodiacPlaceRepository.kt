package com.denizcan.astrosea.presentation.more

import android.util.LruCache
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import java.time.ZoneId
import java.util.concurrent.TimeUnit

internal object ZodiacPlaceRepository {
    private val places = LruCache<Pair<String, String>, ZodiacPlace>(32)
    private val functions = FirebaseFunctions.getInstance("europe-west1")

    suspend fun lookup(city: String, country: String): ZodiacPlace {
        val key = city.trim() to country.trim()
        places.get(key)?.let { return it }

        val response = functions.getHttpsCallable("lookupZodiacPlace")
            .withTimeout(20, TimeUnit.SECONDS)
            .call(mapOf("city" to key.first, "country" to key.second))
            .await()
        val data = response.getData() as Map<*, *>
        val place = ZodiacPlace(
            latitude = (data["latitude"] as Number).toDouble(),
            longitude = (data["longitude"] as Number).toDouble(),
            zone = ZoneId.of(data["zone"] as String)
        )
        places.put(key, place)
        return place
    }
}
