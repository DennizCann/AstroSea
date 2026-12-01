package com.denizcan.astrosea.presentation.profile

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import androidx.lifecycle.viewModelScope
import com.denizcan.astrosea.billing.MembershipRepository
import com.denizcan.astrosea.billing.MembershipState
import com.denizcan.astrosea.presentation.more.SavedZodiac
import com.denizcan.astrosea.presentation.more.ZodiacBirthDetails
import com.denizcan.astrosea.presentation.more.ZodiacProfileRepository
import com.denizcan.astrosea.presentation.more.ZodiacSigns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale

class ProfileViewModel : ViewModel() {
    var profileState by mutableStateOf(ProfileState())
        private set

    private val auth = FirebaseAuth.getInstance()
    private val zodiacRepository = ZodiacProfileRepository(auth, FirebaseFirestore.getInstance())
    private var authStateListener: FirebaseAuth.AuthStateListener? = null
    private var profileListener: ListenerRegistration? = null

    init {
        viewModelScope.launch {
            MembershipRepository.state.collect { membership ->
                profileState = profileState.withMembershipFor(auth.currentUser?.uid, membership)
            }
        }
        authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                Log.d("ProfileViewModel", "Auth state changed: signed in")
                profileState = ProfileState(userId = user.uid)
                    .withMembershipFor(user.uid, MembershipRepository.state.value)
                refreshMembership()
                loadProfile(user.uid)
                startListeningToProfileChanges(user.uid)
            } else {
                Log.d("ProfileViewModel", "Auth state changed: User logged out")
                profileState = ProfileState()
                stopListeningToProfileChanges()
            }
        }
        
        auth.addAuthStateListener(authStateListener!!)
    }

    override fun onCleared() {
        super.onCleared()
        authStateListener?.let { auth.removeAuthStateListener(it) }
        stopListeningToProfileChanges()
    }

    private fun loadProfile(userId: String) {
        profileState = profileState.copy(isLoading = true)
        Log.d("ProfileViewModel", "Loading profile")
        
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (auth.currentUser?.uid != userId) return@addOnSuccessListener
                // Parse profile details.
                val rawData = document.data

                
                // Manuel parse - Timestamp ve String formatlarını destekle
                val profileData = parseProfileData(rawData)
                profileState = profileState.copy(
                    profileData = profileData,
                    isLoading = false
                )

            }
            .addOnFailureListener { e ->
                profileState = profileState.copy(
                    error = e.message,
                    isLoading = false
                )
                Log.e("ProfileViewModel", "Error loading profile", e)
            }
    }

    fun startEditing() {
        profileState = profileState.copy(isEditing = true)
    }

    fun stopEditing() {
        profileState = profileState.copy(isEditing = false)
    }

    fun onNameChange(newName: String) {
        profileState = profileState.copy(
            profileData = profileState.profileData.copy(name = newName)
        )
    }

    fun onSurnameChange(newSurname: String) {
        profileState = profileState.copy(
            profileData = profileState.profileData.copy(surname = newSurname)
        )
    }

    fun onBirthDateChange(newBirthDate: String) {
        profileState = profileState.copy(
            profileData = profileState.profileData.copy(birthDate = newBirthDate)
        )
    }

    fun onBirthTimeChange(newBirthTime: String) {
        profileState = profileState.copy(
            profileData = profileState.profileData.copy(birthTime = newBirthTime)
        )
    }

    fun onCountryChange(newCountry: String) {
        profileState = profileState.copy(
            profileData = profileState.profileData.copy(country = newCountry)
        )
    }

    fun onCityChange(newCity: String) {
        profileState = profileState.copy(
            profileData = profileState.profileData.copy(city = newCity)
        )
    }

    fun toggleEditing() {
        profileState = profileState.copy(isEditing = !profileState.isEditing)
    }

    fun saveProfile(
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        profileState = profileState.copy(isLoading = true)

        viewModelScope.launch {
            try {
                // SADECE profil bilgilerini güncelle, isPremium ve premium alanlarına DOKUNMA!
                val profileOnlyData = mapOf(
                    "name" to profileState.profileData.name,
                    "surname" to profileState.profileData.surname,
                    "birthDate" to profileState.profileData.birthDate,
                    "birthTime" to profileState.profileData.birthTime,
                    "country" to profileState.profileData.country,
                    "city" to profileState.profileData.city
                    // isPremium, premiumStartDate, premiumEndDate EKLEME!
                    // Günlük kart bilgileri de ayrı yönetilmeli
                )
                
                FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(userId)
                    .set(profileOnlyData, SetOptions.merge())
                    .await()
                loadProfile(userId)
                onSuccess()
            } catch (e: Exception) {
                profileState = profileState.copy(
                    error = e.localizedMessage,
                    isLoading = false
                )
                Log.e("ProfileViewModel", "Error saving profile", e)
                onError(e.localizedMessage ?: "Unknown error")
            }
        }
    }

    fun startListeningToProfileChanges(userId: String) {
        stopListeningToProfileChanges()
        
        profileListener = FirebaseFirestore.getInstance()
            .collection("users")
            .document(userId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.e("ProfileViewModel", "Error listening to profile changes", e)
                    return@addSnapshotListener
                }

                if (auth.currentUser?.uid != userId) return@addSnapshotListener
                if (snapshot != null && snapshot.exists()) {
                    // Raw data'yı logla (debug için)
                    val rawData = snapshot.data

                    
                    // Manuel parse - Timestamp ve String formatlarını destekle
                    val profileData = parseProfileData(rawData)
                    profileState = profileState.copy(
                        profileData = profileData,
                        isLoading = false
                    )

                }
            }
    }

    private fun stopListeningToProfileChanges() {
        profileListener?.remove()
        profileListener = null
    }
    
    /**
     * Firestore verisini manuel olarak parse eder
     * Timestamp ve String formatlarını destekler
     */
    private fun parseProfileData(data: Map<String, Any>?): ProfileData {
        if (data == null) return ProfileData()
        
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        
        // Timestamp veya String'i String'e çeviren yardımcı fonksiyon
        fun parseDate(value: Any?): String? {
            return when (value) {
                is Timestamp -> dateFormat.format(value.toDate())
                is String -> value
                else -> null
            }
        }
        
        return ProfileData(
            name = data["name"] as? String ?: "",
            surname = data["surname"] as? String ?: "",
            birthDate = data["birthDate"] as? String ?: "",
            birthTime = data["birthTime"] as? String ?: "",
            country = data["country"] as? String ?: "",
            city = data["city"] as? String ?: "",
            isPremium = profileState.membership.hasAccess,
            premiumStartDate = parseDate(data["premiumStartDate"]),
            premiumEndDate = parseDate(data["premiumEndDate"]),
            premiumProductId = data["premiumProductId"] as? String,
            card_0_id = data["card_0_id"] as? String,
            card_0_revealed = data["card_0_revealed"] as? Boolean,
            card_1_id = data["card_1_id"] as? String,
            card_1_revealed = data["card_1_revealed"] as? Boolean,
            card_2_id = data["card_2_id"] as? String,
            card_2_revealed = data["card_2_revealed"] as? Boolean,
            last_draw_date = data["last_draw_date"] as? String,
            zodiac = SavedZodiac.fromFirestore(data[SavedZodiac.FIELD])
        )
    }

    internal suspend fun zodiacFor(userId: String, details: ZodiacBirthDetails): ZodiacSigns? =
        zodiacRepository.getOrCalculate(userId, details) {
            profileState.profileData.zodiac.takeIf { profileState.userId == userId }
        }

    internal fun calculateZodiacAfterOnboarding(userId: String, profile: Map<String, Any>?) {
        val details = ZodiacBirthDetails.fromFirestore(profile) ?: return
        if (SavedZodiac.fromFirestore(profile?.get(SavedZodiac.FIELD))?.matching(details) != null) return

        viewModelScope.launch {
            try {
                zodiacFor(userId, details)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Log.w("ProfileViewModel", "Zodiac calculation or sync will retry on the More screen")
            }
        }
    }

    fun refreshMembership() {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                val membership = MembershipRepository.refresh()
                // StateFlow does not emit equal values. Reapply a successful refresh
                // even when the server returns the same cached membership.
                if (auth.currentUser?.uid == userId) {
                    profileState = profileState.withMembershipFor(userId, membership)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (auth.currentUser?.uid == userId) {
                    profileState = profileState.withMembershipFor(userId, MembershipRepository.state.value)
                }
                Log.w("ProfileViewModel", "Membership refresh could not be completed")
            }
        }
    }
    val isPremium: Boolean get() = profileState.membership.hasAccess
    fun checkPremiumStatus(): Boolean = isPremium
    suspend fun checkPremiumStatusFromFirestore(): Boolean =
        com.denizcan.astrosea.billing.MembershipRepository.refresh().hasAccess
}

data class ProfileState(
    val profileData: ProfileData = ProfileData(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isEditing: Boolean = false,
    val membership: com.denizcan.astrosea.billing.MembershipState = com.denizcan.astrosea.billing.MembershipState(),
    val userId: String? = null
)

/** Keep only the current account's server-verified membership when rebuilding profile UI. */
internal fun ProfileState.withMembershipFor(userId: String?, candidate: MembershipState): ProfileState {
    val current = candidate.takeIf { userId != null && it.uid == userId } ?: MembershipState(userId)
    return copy(membership = current, profileData = profileData.copy(isPremium = current.hasAccess))
}
