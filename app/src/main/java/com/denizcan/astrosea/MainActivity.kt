package com.denizcan.astrosea

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.flow.first
import com.denizcan.astrosea.billing.BillingState
import com.denizcan.astrosea.billing.MembershipRepository
import com.denizcan.astrosea.billing.PremiumPromptPolicy
import com.denizcan.astrosea.billing.PremiumPromptStore
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.denizcan.astrosea.auth.GoogleAuthUiClient
import com.denizcan.astrosea.navigation.Screen
import com.denizcan.astrosea.presentation.auth.AuthScreen
import com.denizcan.astrosea.presentation.auth.EmailValidationScreen
import com.denizcan.astrosea.presentation.home.HomeScreen
import com.denizcan.astrosea.presentation.onboarding.OnboardingScreen
import com.google.firebase.auth.FirebaseAuth
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.material3.CircularProgressIndicator
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.lifecycleScope
import com.denizcan.astrosea.presentation.profile.ProfileViewModel
import com.denizcan.astrosea.presentation.horoscope.HoroscopeScreen
import com.denizcan.astrosea.presentation.tarot.meanings.TarotMeaningsScreen
import com.denizcan.astrosea.presentation.motivation.MotivationScreen
import com.denizcan.astrosea.presentation.profile.ProfileScreen
import com.denizcan.astrosea.presentation.relationship.RelationshipReadingsScreen
import com.denizcan.astrosea.presentation.general.GeneralReadingsScreen
import com.denizcan.astrosea.presentation.career.CareerReadingScreen
import com.denizcan.astrosea.presentation.more.MoreScreen
import android.graphics.Color
import androidx.core.view.WindowCompat
import com.denizcan.astrosea.presentation.birthChart.BirthChartScreen
import com.denizcan.astrosea.presentation.tarot.meanings.TarotMeaningsViewModel
import com.denizcan.astrosea.presentation.tarot.meanings.TarotMeaningsViewModelFactory
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import com.denizcan.astrosea.util.JsonLoader
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import com.denizcan.astrosea.presentation.tarot.meanings.TarotDetailScreen
import androidx.navigation.navArgument
import com.denizcan.astrosea.presentation.general.GeneralReadingDetailScreen
import com.denizcan.astrosea.navigation.SmartNavigationHelper
import com.denizcan.astrosea.navigation.AppNavigator
import com.denizcan.astrosea.presentation.notifications.NotificationsScreen
import com.denizcan.astrosea.notifications.DailyNotificationScheduler
import com.denizcan.astrosea.notifications.PremiumReminderScheduler
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.denizcan.astrosea.presentation.profileCompletion.ProfileCompletionScreen1
import com.denizcan.astrosea.presentation.profileCompletion.ProfileCompletionScreen2
import com.denizcan.astrosea.presentation.profileCompletion.ProfileCompletionScreen3
import com.denizcan.astrosea.presentation.profileCompletion.ProfileCompletionViewModel
import com.denizcan.astrosea.presentation.profileCompletion.ProfileCompletionStatus
import com.denizcan.astrosea.presentation.auth.TransitionScreen
import com.denizcan.astrosea.presentation.introduction.IntroductionPopupScreen
import com.denizcan.astrosea.presentation.components.KvkkDialog
import com.denizcan.astrosea.billing.BillingConfig
import com.denizcan.astrosea.billing.BillingManager
import com.adapty.Adapty


class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.denizcan.astrosea.util.LanguageManager.wrap(newBase))
    }
    private val googleAuthUiClient by lazy {
        GoogleAuthUiClient(
            context = applicationContext,
            oneTapClient = Identity.getSignInClient(applicationContext)
        )
    }

    private lateinit var authStateListener: FirebaseAuth.AuthStateListener

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash Screen'i kur (super.onCreate'den ÖNCE olmalı)
        installSplashScreen()
        
        super.onCreate(savedInstanceState)
        
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))

        lifecycleScope.launch {
            lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            com.denizcan.astrosea.ads.AdConsentManager.gatherConsent(this@MainActivity)
        }

        // Sistem çubuklarını şeffaf yap
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        
        // Bildirimden gelen navigasyonu kontrol et
        val navigateTo = intent.getStringExtra("navigate_to")
        if (navigateTo == "notifications") {
            // Bildirimden geldiğinde bildirimler sayfasına yönlendir
            android.util.Log.d("MainActivity", "Navigating to notifications from notification")
        }
        
        // Bildirim izinlerini kontrol et ve iste
        val notificationManager = com.denizcan.astrosea.presentation.notifications.NotificationManager(this)
        if (!notificationManager.checkNotificationPermission()) {
            notificationManager.requestNotificationPermission(this)
        }

        // Auth state listener oluşturalım
        authStateListener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            // Kullanıcı değiştiğinde uygulama durumunu güncelle
            if (user != null) {
                // Log işlemi ekleyelim - hata ayıklama için
                Log.d("Auth", "User signed in")
                
                // Kullanıcının profil tercihine göre günlük bildirim alarmlarını kur.
                if (DailyNotificationScheduler.areDailyNotificationsEnabled(this)) {
                    DailyNotificationScheduler.scheduleDailyNotification(this)
                    Log.d("Auth", "Günlük bildirim alarmları kuruldu")
                } else {
                    Log.d("Auth", "Kullanıcı günlük bildirimleri kapatmış")
                }
                
                // Premium durumunu kontrol et ve hatırlatmaları yönet
                checkPremiumAndScheduleReminders(user.uid)
            } else {
                Log.d("Auth", "User logged out")
                
                // Kullanıcı çıkış yaptığında tüm alarmları iptal et
                DailyNotificationScheduler.cancelDailyNotification(this)
                PremiumReminderScheduler.cancelAllReminders(this)
                Log.d("Auth", "Tüm bildirim alarmları iptal edildi")
            }
        }

        setContent {
            val context = LocalContext.current
            val navController = rememberNavController()
            var startDestination by remember { mutableStateOf<String?>(null) }
            var startupAttempt by remember { mutableIntStateOf(0) }
            var startupFailed by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            var googleSignInInProgress by remember { mutableStateOf(false) }
            var pendingPremiumPromptUid by rememberSaveable { mutableStateOf<String?>(null) }
            val premiumPromptStore = remember { PremiumPromptStore(context) }
            var lastAnalyticsEntryId by rememberSaveable { mutableStateOf<String?>(null) }
            LaunchedEffect(navController) {
                navController.currentBackStackEntryFlow.collect { entry ->
                    if (lastAnalyticsEntryId != entry.id) {
                        lastAnalyticsEntryId = entry.id
                        com.denizcan.astrosea.util.AppAnalytics.featureName(entry.destination.route)?.let { feature ->
                            com.denizcan.astrosea.util.AppAnalytics.log(context, "feature_opened", "feature_name" to feature)
                        }
                    }
                }
            }

            fun showGoogleSignInError() {
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.auth_google_sign_in_failed),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
            
            // KVKK Dialog state
            var showKvkkDialog by remember { mutableStateOf(false) }
            var pendingNavDestination by remember { mutableStateOf<String?>(null) }
            var pendingUserId by remember { mutableStateOf<String?>(null) }

            val googleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
                onResult = { result ->
                    if (result.resultCode == RESULT_OK && result.data != null) {
                        scope.launch {
                            try {
                                val completed = withTimeoutOrNull(20_000) {
                                    val signInResult = googleAuthUiClient.signInWithIntent(result.data!!)
                                    val user = signInResult.data
                                    if (user == null) {
                                        Log.e("GoogleSignIn", "Sign-in failed: ${signInResult.errorMessage}")
                                        return@withTimeoutOrNull false
                                    }
                                    Log.d("GoogleSignIn", "Checking profile after sign-in")
                                    val completionStatus = ProfileCompletionViewModel().checkProfileCompletion()
                                    val destination = when (completionStatus) {
                                        ProfileCompletionStatus.COMPLETE -> Screen.Home.route
                                        ProfileCompletionStatus.INCOMPLETE_NAME -> Screen.ProfileCompletion1.route
                                        ProfileCompletionStatus.INCOMPLETE_BIRTH -> Screen.ProfileCompletion2.route
                                        ProfileCompletionStatus.INCOMPLETE_LOCATION -> Screen.ProfileCompletion3.route
                                        else -> return@withTimeoutOrNull false
                                    }
                                    Log.d("GoogleSignIn", "Profile checked; consent required: ${!signInResult.kvkkAccepted}")
                                    if (!signInResult.kvkkAccepted) {
                                        pendingNavDestination = destination
                                        pendingUserId = user.userId
                                        showKvkkDialog = true
                                    } else {
                                        navController.navigate(destination) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                    true
                                }
                                if (completed != true) {
                                    Log.w("GoogleSignIn", "Sign-in or profile check failed/timed out")
                                    showGoogleSignInError()
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.e("GoogleSignIn", "Sign-in processing failed", e)
                                showGoogleSignInError()
                            } finally {
                                googleSignInInProgress = false
                            }
                        }
                    } else {
                        googleSignInInProgress = false
                        val errorStatus = googleAuthUiClient.getSignInErrorStatus(result.data)
                        Log.d("GoogleSignIn", "Account picker closed; result=${result.resultCode}, status=$errorStatus")
                        // Cancellation must not open a second sign-in window.
                        if (result.resultCode == RESULT_OK ||
                            (errorStatus != null && errorStatus != 12501)) {
                            showGoogleSignInError()
                        }
                    }
                }
            )

            // Onboarding ve oturum kontrolü
            LaunchedEffect(startupAttempt) {
                startupFailed = false
                try {
                val destination = withTimeoutOrNull(12_000) {
                val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                val hasSeenOnboarding = prefs.getBoolean("has_seen_onboarding", false)
                val user = FirebaseAuth.getInstance().currentUser
                
                // Her kullanıcı için introduction kontrolü - FIRESTORE'DAN (tüm cihazlarda senkron)
                val hasSeenIntroduction = user?.uid?.let { userId ->
                    try {
                        val userDoc = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                            .collection("users")
                            .document(userId)
                            .get()
                            .await()
                        userDoc.getBoolean("hasSeenIntroduction") ?: false
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "Error checking hasSeenIntroduction", e)
                        false
                    }
                } ?: false

                when {
                    !hasSeenOnboarding -> Screen.Onboarding.route
                    user == null -> Screen.Auth.route
                    user != null && !user.isEmailVerified -> Screen.Auth.route
                    user != null && user.isEmailVerified -> {
                        // Kullanıcı giriş yapmış ve email doğrulanmış, profil tamamlığını kontrol et
                        val profileVM = ProfileCompletionViewModel()
                        val completionStatus = profileVM.checkProfileCompletion()
                        
                        when (completionStatus) {
                            ProfileCompletionStatus.COMPLETE -> {
                                // Profil tamamlanmış, introduction popup kontrolü yap (Firestore'dan)
                                if (!hasSeenIntroduction) {
                                    Screen.IntroductionPopup.route
                                } else {
                                    Screen.Home.route
                                }
                            }
                            ProfileCompletionStatus.INCOMPLETE_NAME, 
                            ProfileCompletionStatus.INCOMPLETE_BIRTH, 
                            ProfileCompletionStatus.INCOMPLETE_LOCATION -> {
                                // Profil tamamlanmamış, kullanıcıyı çıkış yaptır
                                FirebaseAuth.getInstance().signOut()
                                Screen.Auth.route
                            }
                            else -> Screen.Home.route
                        }
                    }
                    else -> Screen.Auth.route
                }
                }
                startDestination = destination
                startupFailed = destination == null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("MainActivity", "Startup failed", e)
                    startupFailed = true
                }
            }

            if (startDestination == null) {
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF1A0A2E)),
                    contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (startupFailed) {
                            Text(stringResource(R.string.startup_retry_message), color = androidx.compose.ui.graphics.Color.White)
                            Button(onClick = { startupAttempt++ }) { Text(stringResource(R.string.startup_retry_button)) }
                        } else {
                            CircularProgressIndicator(color = androidx.compose.ui.graphics.Color(0xFFFFD700))
                        }
                    }
                }
            } else {
                val context = LocalContext.current
                val activity = context as ComponentActivity
                val sharedProfileViewModel: ProfileViewModel = viewModel(activity)
                val smartNavigation = SmartNavigationHelper(context, navController)
                val appNavigator = remember(navController, scope) {
                    AppNavigator(navController, scope)
                }
                
                NavHost(
                    navController = navController,
                    startDestination = startDestination!!
                ) {
                    composable(Screen.Onboarding.route) {
                        OnboardingScreen(
                            onFinishOnboarding = {
                                context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                                    .edit()
                                    .putBoolean("has_seen_onboarding", true)
                                    .apply()
                                val user = FirebaseAuth.getInstance().currentUser
                                if (user != null) {
                                    navController.navigate(Screen.Home.route) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                } else {
                                    navController.navigate(Screen.Auth.route) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        )
                    }
                    composable(Screen.Auth.route) {
                        AuthScreen(
                            googleSignInInProgress = googleSignInInProgress,
                            onNavigateToHome = {
                                // Başarılı giriş sonrası profil tamamlama kontrolü
                                scope.launch {
                                    val profileVM = ProfileCompletionViewModel()
                                    val completionStatus = profileVM.checkProfileCompletion()
                                    
                                    val destination = when (completionStatus) {
                                        ProfileCompletionStatus.COMPLETE -> Screen.Home.route
                                        ProfileCompletionStatus.INCOMPLETE_NAME -> Screen.ProfileCompletion1.route
                                        ProfileCompletionStatus.INCOMPLETE_BIRTH -> Screen.ProfileCompletion2.route
                                        ProfileCompletionStatus.INCOMPLETE_LOCATION -> Screen.ProfileCompletion3.route
                                        else -> Screen.Home.route
                                    }
                                    
                                    navController.navigate(destination) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            },
                            onGoogleSignIn = {
                                if (!googleSignInInProgress && !showKvkkDialog) {
                                    googleSignInInProgress = true
                                    scope.launch {
                                        try {
                                            Log.d("GoogleAuth", "UI: opening account picker")
                                            val signInIntent = withTimeoutOrNull(10_000) {
                                                googleAuthUiClient.prepareAccountPicker()
                                            }
                                            if (signInIntent != null) {
                                                googleLauncher.launch(signInIntent)
                                            } else {
                                                googleSignInInProgress = false
                                                showGoogleSignInError()
                                            }
                                        } catch (e: CancellationException) {
                                            googleSignInInProgress = false
                                            throw e
                                        } catch (e: Exception) {
                                            googleSignInInProgress = false
                                            Log.e("GoogleSignIn", "Could not open account picker", e)
                                            showGoogleSignInError()
                                        }
                                    }
                                }
                            }
                        )
                    }
                    
                    composable(Screen.EmailValidation.route) {
                        EmailValidationScreen(
                            onEmailVerified = {
                                // Email doğrulandıktan sonra profil tamamlama kontrolü
                                scope.launch {
                                    val profileVM = ProfileCompletionViewModel()
                                    val completionStatus = profileVM.checkProfileCompletion()
                                    
                                    val destination = when (completionStatus) {
                                        ProfileCompletionStatus.COMPLETE -> Screen.Home.route
                                        ProfileCompletionStatus.INCOMPLETE_NAME -> Screen.ProfileCompletion1.route
                                        ProfileCompletionStatus.INCOMPLETE_BIRTH -> Screen.ProfileCompletion2.route
                                        ProfileCompletionStatus.INCOMPLETE_LOCATION -> Screen.ProfileCompletion3.route
                                        else -> Screen.Home.route
                                    }
                                    
                                    navController.navigate(destination) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            },
                            onBackClick = {
                                navController.navigate(Screen.Auth.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onNavigateToTransition = {
                                navController.navigate(Screen.TransitionToAuth.route) {
                                    popUpTo(Screen.EmailValidation.route) { inclusive = true }
                                }
                            }
                        )
                    }
                    
                    // Geçiş Ekranı
                    composable(Screen.TransitionToAuth.route) {
                        TransitionScreen(
                            message = stringResource(R.string.auth_check_email_redirect),
                            onTransitionComplete = {
                                navController.navigate(Screen.Auth.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }
                    
                    // Profil Tamamlama Ekranları
                    composable(Screen.ProfileCompletion1.route) {
                        val profileVM: ProfileCompletionViewModel = viewModel()
                        ProfileCompletionScreen1(
                            viewModel = profileVM,
                            onNavigateToNext = {
                                navController.navigate(Screen.ProfileCompletion2.route) {
                                    popUpTo(Screen.ProfileCompletion1.route) { inclusive = true }
                                }
                            }
                        )
                    }
                    
                    composable(Screen.ProfileCompletion2.route) {
                        val profileVM: ProfileCompletionViewModel = viewModel()
                        ProfileCompletionScreen2(
                            viewModel = profileVM,
                            onNavigateToNext = {
                                navController.navigate(Screen.ProfileCompletion3.route) {
                                    popUpTo(Screen.ProfileCompletion2.route) { inclusive = true }
                                }
                            },
                            onNavigateBack = {
                                navController.navigate(Screen.ProfileCompletion1.route) {
                                    popUpTo(Screen.ProfileCompletion2.route) { inclusive = true }
                                }
                            }
                        )
                    }
                    
                    composable(Screen.ProfileCompletion3.route) {
                        val profileVM: ProfileCompletionViewModel = viewModel()
                        ProfileCompletionScreen3(
                            viewModel = profileVM,
                            onNavigateToHome = {
                                // Profil tamamlandıktan sonra introduction popup kontrolü yap (Firestore'dan)
                                scope.launch {
                                    val userId = FirebaseAuth.getInstance().currentUser?.uid
                                    val hasSeenIntroduction = userId?.let { uid ->
                                        try {
                                            val userDoc = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                                .collection("users")
                                                .document(uid)
                                                .get()
                                                .await()
                                            sharedProfileViewModel.calculateZodiacAfterOnboarding(uid, userDoc.data)
                                            userDoc.getBoolean("hasSeenIntroduction") ?: false
                                        } catch (e: Exception) {
                                            android.util.Log.e("MainActivity", "Error checking hasSeenIntroduction", e)
                                            false
                                        }
                                    } ?: false
                                    
                                    if (!hasSeenIntroduction) {
                                        navController.navigate(Screen.IntroductionPopup.route) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    } else {
                                        navController.navigate(Screen.Home.route) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                }
                            },
                            onNavigateBack = {
                                navController.navigate(Screen.ProfileCompletion2.route) {
                                    popUpTo(Screen.ProfileCompletion3.route) { inclusive = true }
                                }
                            }
                        )
                    }
                    
                    composable(Screen.IntroductionPopup.route) {
                        // Introduction popup görüldüğünde Firestore'a kaydet (tüm cihazlarda senkron)
                        fun markIntroductionAsSeen() {
                            val userId = FirebaseAuth.getInstance().currentUser?.uid
                            userId?.let { uid ->
                                scope.launch {
                                    try {
                                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                            .collection("users")
                                            .document(uid)
                                            .update("hasSeenIntroduction", true)
                                            .await()
                                        android.util.Log.d("MainActivity", "Introduction status saved")
                                    } catch (e: Exception) {
                                        android.util.Log.e("MainActivity", "Error setting hasSeenIntroduction", e)
                                    }
                                }
                            }
                        }
                        
                        IntroductionPopupScreen(
                            onDismiss = {
                                markIntroductionAsSeen()
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onNavigateToTarotMeanings = {
                                markIntroductionAsSeen()
                                navController.navigate(Screen.TarotMeanings.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onNavigateToHoroscope = {
                                markIntroductionAsSeen()
                                navController.navigate(Screen.Horoscope.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onNavigateToBirthChart = {
                                markIntroductionAsSeen()
                                navController.navigate(Screen.BirthChart.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onNavigateToPremium = {
                                markIntroductionAsSeen()
                                navController.navigate(Screen.Premium.route)
                            }
                        )
                    }
                    
                    composable(Screen.Home.route) { homeEntry ->
                        val homeLifecycle by homeEntry.lifecycle.currentStateFlow.collectAsState()
                        LaunchedEffect(pendingPremiumPromptUid, homeLifecycle) {
                            val uid = pendingPremiumPromptUid ?: return@LaunchedEffect
                            if (homeLifecycle != Lifecycle.State.RESUMED) return@LaunchedEffect
                            try {
                                if (FirebaseAuth.getInstance().currentUser?.uid != uid ||
                                    !PremiumPromptPolicy.cooldownPassed(premiumPromptStore.history(uid), System.currentTimeMillis())) {
                                    return@LaunchedEffect
                                }
                                val ready = withTimeoutOrNull(10_000) {
                                    val membership = MembershipRepository.refresh()
                                    if (!membership.verified || membership.uid != uid || membership.hasAccess) {
                                        return@withTimeoutOrNull false
                                    }
                                    val billing = BillingManager.getInstance(context)
                                    if (billing.billingState.value !is BillingState.ProductsLoaded) billing.startConnection()
                                    val catalog = billing.billingState.first {
                                        it is BillingState.ProductsLoaded || it is BillingState.Error
                                    }
                                    val hasPrices = catalog is BillingState.ProductsLoaded &&
                                        catalog.products.isNotEmpty() &&
                                        catalog.products.all { it.price.isNotBlank() && it.adaptyProduct != null }
                                    PremiumPromptPolicy.canShow(uid, MembershipRepository.state.value, hasPrices,
                                        premiumPromptStore.history(uid), System.currentTimeMillis())
                                } == true
                                if (ready && FirebaseAuth.getInstance().currentUser?.uid == uid &&
                                    homeEntry.lifecycle.currentState == Lifecycle.State.RESUMED &&
                                    navController.currentDestination?.route == Screen.Home.route) {
                                    premiumPromptStore.recordShown(uid)
                                    homeEntry.savedStateHandle["premium_prompt_automatic"] = true
                                    navController.navigate(Screen.Premium.route) { launchSingleTop = true }
                                }
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                // A marketing prompt must never interrupt normal use on failure.
                                Log.d("PremiumPrompt", "Automatic prompt skipped")
                            } finally {
                                if (pendingPremiumPromptUid == uid) pendingPremiumPromptUid = null
                            }
                        }
                        HomeScreen(
                            viewModel = sharedProfileViewModel,
                            onNavigateToProfile = {
                                appNavigator.navigate(Screen.Profile.route)
                            },
                            onNavigateToHoroscope = {
                                appNavigator.navigate(Screen.Horoscope.route)
                            },
                            onNavigateToTarotMeanings = {
                                appNavigator.navigate(Screen.TarotMeanings.route)
                            },
                            onNavigateToBirthChart = {
                                appNavigator.navigate(Screen.BirthChart.route)
                            },
                            onNavigateToMotivation = {
                                appNavigator.navigate(Screen.Motivation.route)
                            },
                            onNavigateToYesNo = {
                                appNavigator.run {
                                    smartNavigation.navigateToReading("EVET – HAYIR AÇILIMI")
                                }
                            },
                            onNavigateToRelationshipReadings = {
                                appNavigator.navigate("relationship_readings")
                            },
                            onNavigateToCareerReading = {
                                appNavigator.navigate("career_reading")
                            },
                            onNavigateToMore = {
                                appNavigator.navigate("more")
                            },
                            onNavigateToGeneralReadings = {
                                appNavigator.navigate("general_readings")
                            },
                            onNavigateToCardDetail = { cardId ->
                                appNavigator.navigate("tarot_detail/$cardId")
                            },
                            onNavigateToDailyReadingInfo = {
                                appNavigator.run {
                                    smartNavigation.navigateToReading("GÜNLÜK AÇILIM")
                                }
                            },
                            onNavigateToNotifications = {
                                appNavigator.navigate(Screen.Notifications.route)
                            },
                            onSignOut = {
                                FirebaseAuth.getInstance().signOut()
                                navController.navigate(Screen.Auth.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }
                    composable(Screen.Horoscope.route) {
                        HoroscopeScreen(
                            onNavigateBack = { appNavigator.popBack() }
                        )
                    }
                    composable(Screen.BirthChart.route) {
                        BirthChartScreen(
                            onNavigateBack = { appNavigator.popBack() }
                        )
                    }
                    composable(Screen.Motivation.route) {
                        MotivationScreen(
                            onNavigateBack = { appNavigator.popBack() }
                        )
                    }
                    composable(Screen.Profile.route) {
                        ProfileScreen(
                            viewModel = sharedProfileViewModel,
                            onNavigateBack = { appNavigator.popBack() },
                            onNavigateToPremium = { appNavigator.navigate(Screen.Premium.route) },
                            onAccountDeleted = {
                                navController.navigate(Screen.Auth.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }
                    composable(route = Screen.TarotMeanings.route) {
                        val context = LocalContext.current
                        val viewModel: TarotMeaningsViewModel = viewModel(
                            factory = TarotMeaningsViewModelFactory(JsonLoader(context))
                        )
                        TarotMeaningsScreen(
                            onNavigateBack = { appNavigator.popBack() },
                            viewModel = viewModel,
                            navController = navController
                        )
                    }
                    composable("tarot_detail/{cardId}") { backStackEntry ->
                        val cardId = backStackEntry.arguments?.getString("cardId")
                        if (cardId != null) {
                            val context = LocalContext.current
                            val viewModel: TarotMeaningsViewModel = viewModel(
                                factory = TarotMeaningsViewModelFactory(JsonLoader(context))
                            )
                            val card = viewModel.cards.find { it.id == cardId }
                            val cardsLoading by viewModel.isLoading.collectAsState()
                            if (cardsLoading) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            } else if (card != null) {
                                TarotDetailScreen(
                                    onNavigateBack = { appNavigator.popBack() },
                                    card = card
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(androidx.compose.ui.graphics.Color(0xFF1A0A2E)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            stringResource(R.string.card_not_found_error),
                                            color = androidx.compose.ui.graphics.Color.White
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(onClick = { appNavigator.popBack() }) {
                                            Text(stringResource(R.string.btn_back))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    composable("relationship_readings") {
                        RelationshipReadingsScreen(
                            onNavigateToHome = { appNavigator.popBackToHome() },
                            onNavigateToGeneralReadings = {
                                appNavigator.navigate("general_readings")
                            },
                            onNavigateToCareerReadings = {
                                appNavigator.navigate("career_reading")
                            },
                            onNavigateToReadingDetail = { readingType ->
                                appNavigator.run {
                                    smartNavigation.navigateToReading(readingType)
                                }
                            }
                        )
                    }
                    composable("career_reading") {
                        CareerReadingScreen(
                            onNavigateToHome = { appNavigator.popBackToHome() },
                            onNavigateToGeneralReadings = {
                                appNavigator.navigate("general_readings")
                            },
                            onNavigateToRelationshipReadings = {
                                appNavigator.navigate("relationship_readings")
                            },
                            onNavigateToReadingDetail = { readingType ->
                                appNavigator.run {
                                    smartNavigation.navigateToReading(readingType)
                                }
                            }
                        )
                    }
                    composable("more") {
                        MoreScreen(
                            profileViewModel = sharedProfileViewModel,
                            onNavigateBack = { appNavigator.popBack() },
                            onNavigateToPremium = { appNavigator.navigate(Screen.Premium.route) }
                        )
                    }
                    composable(Screen.GeneralReadings.route) {
                        GeneralReadingsScreen(
                            onNavigateToHome = { appNavigator.popBackToHome() },
                            onNavigateToRelationshipReadings = {
                                appNavigator.navigate("relationship_readings")
                            },
                            onNavigateToCareerReading = {
                                appNavigator.navigate("career_reading")
                            },
                            onNavigateToReadingDetail = { readingType ->
                                appNavigator.run {
                                    smartNavigation.navigateToReading(readingType)
                                }
                            }
                        )
                    }
                    composable(
                        route = Screen.GeneralReadingDetail.route,
                        arguments = listOf(
                            navArgument("readingType") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val readingType = backStackEntry.arguments?.getString("readingType") ?: ""
                        GeneralReadingDetailScreen(
                            readingType = readingType,
                            onReadingViewed = {
                                pendingPremiumPromptUid = FirebaseAuth.getInstance().currentUser?.uid
                            },
                            onNavigateBack = {
                                appNavigator.run {
                                    smartNavigation.navigateBackFromDetail(readingType)
                                }
                            },
                            onNavigateToCardDetail = { cardId ->
                                appNavigator.navigate("tarot_detail/$cardId")
                            },
                            onNavigateToPremium = {
                                appNavigator.navigate(Screen.Premium.route)
                            }
                        )
                    }
                    composable(Screen.Notifications.route) {
                        NotificationsScreen(
                            onNavigateBack = { appNavigator.popBack() }
                        )
                    }
                    
                    composable(Screen.Premium.route) {
                        val entrySource = rememberSaveable {
                            val previous = navController.previousBackStackEntry
                            if (previous?.savedStateHandle?.remove<Boolean>("premium_prompt_automatic") == true) {
                                "automatic_home"
                            } else {
                                com.denizcan.astrosea.util.AppAnalytics.premiumSource(previous?.destination?.route)
                            }
                        }
                        var openedLogged by rememberSaveable { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            FirebaseAuth.getInstance().currentUser?.uid?.let(premiumPromptStore::recordShown)
                            if (!openedLogged) {
                                com.denizcan.astrosea.util.AppAnalytics.log(context, "premium_opened", "entry_source" to entrySource)
                                openedLogged = true
                            }
                        }
                        com.denizcan.astrosea.presentation.premium.PremiumScreen(
                            entrySource = entrySource,
                            onNavigateBack = {
                                FirebaseAuth.getInstance().currentUser?.uid?.let(premiumPromptStore::recordDismissed)
                                appNavigator.popBack()
                            },
                            // Satın alma, kullanıcıyı ödeme akışını başlattığı ekrana döndürür.
                            // Böylece yorum talep eden kullanıcı açılım sayfasında kalır.
                            onPurchaseComplete = { appNavigator.popBack() }
                        )
                    }
                }
                
                // KVKK Dialog (Google Sign-In için)
                if (showKvkkDialog) {
                    KvkkDialog(
                        onDismiss = {
                            // Kullanıcı KVKK'yı kabul etmeden kapatırsa, çıkış yap
                            scope.launch {
                                googleAuthUiClient.signOut()
                                showKvkkDialog = false
                                pendingNavDestination = null
                                pendingUserId = null
                            }
                        },
                        onAccept = {
                            // KVKK kabul edildi, Firestore'a kaydet ve devam et
                            scope.launch {
                                pendingUserId?.let { userId ->
                                    googleAuthUiClient.saveKvkkConsent(userId)
                                }
                                showKvkkDialog = false
                                pendingNavDestination?.let { destination ->
                                    navController.navigate(destination) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                                pendingNavDestination = null
                                pendingUserId = null
                            }
                        },
                        showAcceptButton = true
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        FirebaseAuth.getInstance().addAuthStateListener(authStateListener)
    }

    override fun onStop() {
        super.onStop()
        FirebaseAuth.getInstance().removeAuthStateListener(authStateListener)
        
        // Uygulama kapandığında premium hatırlatmasını zamanla
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null && PremiumReminderScheduler.isFirstTimeUser(this)) {
            // İlk kez kullanıcı ise 30 dakika sonra premium hatırlatma
            scheduleInstantPremiumReminder(userId)
        }
    }
    
    /**
     * Premium durumunu kontrol eder ve hatırlatmaları zamanlar
     */
    private fun checkPremiumAndScheduleReminders(userId: String) {
        lifecycleScope.launch {
            runCatching { com.denizcan.astrosea.billing.MembershipRepository.refresh() }
                .onSuccess { membership ->
                    if (FirebaseAuth.getInstance().currentUser?.uid == userId && membership.hasAccess)
                        PremiumReminderScheduler.cancelAllReminders(this@MainActivity)
                }
        }
    }

    private fun scheduleInstantPremiumReminder(userId: String) {
        lifecycleScope.launch {
            runCatching { com.denizcan.astrosea.billing.MembershipRepository.refresh() }
                .onSuccess { membership ->
                    if (FirebaseAuth.getInstance().currentUser?.uid == userId && !membership.hasAccess)
                        PremiumReminderScheduler.scheduleInstantReminder(this@MainActivity)
                }
        }
    }

}
