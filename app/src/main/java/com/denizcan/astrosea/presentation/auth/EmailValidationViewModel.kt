package com.denizcan.astrosea.presentation.auth

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denizcan.astrosea.util.LanguageManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.delay
import java.util.Locale

class EmailValidationViewModel : ViewModel() {
    
    var isEmailSent by mutableStateOf(false)
        private set
    
    var isLoading by mutableStateOf(false)
        private set
    
    var errorMessage by mutableStateOf<String?>(null)
        private set
    
    var isEmailVerified by mutableStateOf(false)
        private set
    
    var currentUser by mutableStateOf<FirebaseUser?>(null)
        private set
    
    // The account already exists; credentials never enter navigation or this ViewModel.
    private val tempEmail: String get() = FirebaseAuth.getInstance().currentUser?.email.orEmpty()
    
    fun sendVerificationEmail() {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            
            try {
                // Kayıt sırasında oluşturulan hesabın doğrulamasını gönder
                val auth = FirebaseAuth.getInstance()
                
                // Cihaz diline göre e-posta dilini ayarla
                setFirebaseLanguage(auth)
                
                currentUser = requireNotNull(auth.currentUser) { "No signed-in account" }
                // Registration acknowledged the notice before creating this account.
                // A failed profile write can be retried without creating the Auth account again.
                FirebaseFirestore.getInstance().collection("users").document(currentUser!!.uid).set(
                    mapOf(
                        "email" to tempEmail,
                        "created_at" to com.google.firebase.Timestamp(java.util.Date(
                            currentUser?.metadata?.creationTimestamp ?: System.currentTimeMillis()
                        )),
                        "auth_type" to "email",
                        "kvkk_accepted" to true,
                        "kvkk_accepted_at" to FieldValue.serverTimestamp(),
                        "privacy_notice_version" to com.denizcan.astrosea.util.PrivacyPreferences.NOTICE_VERSION
                    ), SetOptions.merge()
                ).await()
                
                // Firebase'in kendi email verification sistemini kullan
                currentUser?.sendEmailVerification()?.await()
                isEmailSent = true
                
                Log.d("EmailValidation", "Verification email sent")
                
            } catch (e: Exception) {
                errorMessage = when {
                    e.message?.contains("email") == true -> {
                        if (LanguageManager.isAppTurkish()) "Bu e-posta adresi zaten kullanımda"
                        else "This email address is already in use"
                    }
                    else -> {
                        if (LanguageManager.isAppTurkish()) "Doğrulama emaili gönderilemedi: ${e.message}"
                        else "Could not send verification email: ${e.message}"
                    }
                }
                Log.e("EmailValidation", "Error sending verification email", e)
            } finally {
                isLoading = false
            }
        }
    }
    
    fun checkEmailVerification(onVerified: () -> Unit) {
        viewModelScope.launch {
            try {
                // Kullanıcı bilgilerini yenile
                currentUser?.reload()?.await()
                val user = FirebaseAuth.getInstance().currentUser
                
                if (user?.isEmailVerified == true) {
                    // Email doğrulandı, Firestore'da kullanıcı belgesi oluştur veya güncelle
                    val userId = user.uid
                    val userDoc = FirebaseFirestore.getInstance().collection("users").document(userId)
                    
                    // Önce mevcut belgeyi kontrol et
                    val existingDoc = userDoc.get().await()
                    
                    if (existingDoc.exists()) {
                        // Mevcut kullanıcı - sadece email_verified güncelle, isPremium'a DOKUNMA!
                        val updateData = mutableMapOf<String, Any>(
                            "email_verified" to true
                        )
                        userDoc.update(updateData).await()
                        Log.d("EmailValidation", "Email verification status updated")
                    } else {
                        // Yeni kullanıcı - tüm alanları oluştur
                        userDoc.set(
                            mapOf(
                                "email" to tempEmail,
                                "created_at" to FieldValue.serverTimestamp(),
                                "auth_type" to "email",
                                "email_verified" to true,
                                "isPremium" to false,  // Yeni kullanıcı standart üye olarak başlar
                                "name" to "",
                                "surname" to "",
                                "birthDate" to "",
                                "birthTime" to "",
                                "country" to "",
                                "city" to "",
                                "kvkk_accepted" to false
                            )
                        ).await()
                        Log.d("EmailValidation", "User profile created")
                    }
                    
                    isEmailVerified = true
                    onVerified()
                    
                    Log.d("EmailValidation", "Email verified")
                } else {
                    Log.d("EmailValidation", "Email not verified yet")
                }
            } catch (e: Exception) {
                errorMessage = if (LanguageManager.isAppTurkish()) {
                    "Doğrulama kontrolü başarısız: ${e.message}"
                } else {
                    "Verification check failed: ${e.message}"
                }
                Log.e("EmailValidation", "Error checking email verification", e)
            }
        }
    }
    
    fun resendVerificationEmail() {
        sendVerificationEmail()
    }

    fun startPeriodicVerificationCheck(onVerified: () -> Unit) {
        viewModelScope.launch {
            while (!isEmailVerified) {
                delay(3000) // 3 saniyede bir kontrol et
                checkEmailVerification(onVerified)
            }
        }
    }
    
    fun clearError() {
        errorMessage = null
    }
    
    // Test amaçlı manuel doğrulama fonksiyonu (geliştirme aşamasında)
    fun manuallyVerifyEmail(onVerified: () -> Unit) {
        viewModelScope.launch {
            try {
                // Firebase'de email'i manuel olarak doğrula (sadece test için)
                // Gerçek uygulamada bu fonksiyon kaldırılmalı
                Log.d("EmailValidation", "Manual verification check triggered")
                
                // Test amaçlı olarak doğrulama kontrolü yap
                checkEmailVerification(onVerified)
                
            } catch (e: Exception) {
                errorMessage = if (LanguageManager.isAppTurkish()) {
                    "Manuel doğrulama başarısız: ${e.message}"
                } else {
                    "Manual verification failed: ${e.message}"
                }
                Log.e("EmailValidation", "Error manually verifying email", e)
            }
        }
    }
    
    /**
     * Cihaz diline göre Firebase e-posta dilini ayarlar.
     * Desteklenen diller: Türkçe (tr), İngilizce (en)
     * Diğer diller için varsayılan olarak İngilizce kullanılır.
     */
    private fun setFirebaseLanguage(auth: FirebaseAuth) {
        val deviceLanguage = Locale.getDefault().language
        
        // Sadece Türkçe ve İngilizce destekleniyor
        val languageCode = when (deviceLanguage) {
            "tr" -> "tr"  // Türkçe
            else -> "en"  // Diğer tüm diller için İngilizce
        }
        
        auth.setLanguageCode(languageCode)
        Log.d("EmailValidation", "Firebase language set to: $languageCode (device: $deviceLanguage)")
    }
}
