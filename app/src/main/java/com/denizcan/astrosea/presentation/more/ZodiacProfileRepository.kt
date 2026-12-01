package com.denizcan.astrosea.presentation.more

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

internal class ZodiacProfileRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    private val sync = Mutex()
    private var lastSaved: Pair<String, SavedZodiac>? = null

    suspend fun getOrCalculate(
        userId: String,
        details: ZodiacBirthDetails,
        readSaved: () -> SavedZodiac?
    ): ZodiacSigns? = sync.withLock {
        checkAccount(userId)
        readSaved()?.matching(details)?.let { return@withLock it }
        lastSaved?.takeIf { it.first == userId }?.second?.matching(details)?.let { return@withLock it }

        val place = ZodiacPlaceRepository.lookup(details.city, details.country)
        val signs = withContext(Dispatchers.Default) {
            ZodiacCalculator.calculate(details.moment, place)
        } ?: return@withLock null
        checkAccount(userId)

        val saved = SavedZodiac(details.key, signs)
        val profile = firestore.collection("users").document(userId)
        val committed = firestore.runTransaction { transaction ->
            checkAccount(userId)
            val snapshot = transaction.get(profile)
            // Another device can edit the profile or finish calculating while this lookup runs.
            if (ZodiacBirthDetails.fromFirestore(snapshot.data)?.key != details.key) {
                return@runTransaction null
            }
            val existing = SavedZodiac.fromFirestore(snapshot.get(SavedZodiac.FIELD))
            if (existing?.matching(details) != null) return@runTransaction existing

            transaction.update(profile, SavedZodiac.FIELD, saved.toFirestore())
            saved
        }.await()
        checkAccount(userId)
        if (committed == null) throw CancellationException("Birth details changed")
        lastSaved = userId to committed
        committed.signs
    }

    private fun checkAccount(userId: String) {
        if (auth.currentUser?.uid != userId) throw CancellationException("Account changed")
    }
}
