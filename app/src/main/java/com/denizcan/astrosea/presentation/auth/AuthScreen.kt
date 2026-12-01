package com.denizcan.astrosea.presentation.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.denizcan.astrosea.R

@Composable
fun AuthScreen(
    onNavigateToHome: () -> Unit,
    onGoogleSignIn: () -> Unit,
    googleSignInInProgress: Boolean = false
) {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current
    var showGoogleNotice by remember { mutableStateOf(false) }

    if (showGoogleNotice) {
        com.denizcan.astrosea.presentation.components.KvkkDialog(
            onDismiss = { showGoogleNotice = false },
            onAccept = {
                com.denizcan.astrosea.util.PrivacyPreferences.markNoticeRead(context)
                showGoogleNotice = false
                onGoogleSignIn()
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Arka plan görseli
        Image(
            painter = painterResource(id = R.drawable.anabackground),
            contentDescription = stringResource(R.string.auth_background_cd),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        NavHost(
            navController = navController,
            startDestination = "auth_options"
        ) {
            composable("auth_options") {
                AuthOptionsScreen(
                    onNavigateToSignUp = { navController.navigate("sign_up") },
                    onNavigateToSignIn = { navController.navigate("sign_in") },
                    onGoogleSignIn = {
                        if (com.denizcan.astrosea.util.PrivacyPreferences.noticeRead(context)) onGoogleSignIn()
                        else showGoogleNotice = true
                    },
                    googleSignInInProgress = googleSignInInProgress
                )
            }

            composable("sign_in") {
                SignInScreen(
                    onNavigateToSignUp = {
                        navController.navigate("sign_up") {
                            popUpTo("auth_options")
                        }
                    },
                    onSignInSuccess = onNavigateToHome,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable("sign_up") {
                SignUpScreen(
                    onNavigateToSignIn = {
                        navController.navigate("sign_in") {
                            popUpTo("auth_options")
                        }
                    },
                    onSignUpSuccess = {
                        navController.navigate("email_validation") {
                            popUpTo("sign_up") { inclusive = true }
                        }
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            composable("email_validation") {
                EmailValidationScreen(
                    onEmailVerified = onNavigateToHome,
                    onBackClick = { navController.popBackStack() },
                    onNavigateToTransition = {
                        navController.navigate("transition_to_auth") {
                            popUpTo("email_validation") { inclusive = true }
                        }
                    }
                )
            }
            
            composable("transition_to_auth") {
                TransitionScreen(
                    message = stringResource(R.string.auth_check_email_redirect),
                    onTransitionComplete = {
                        navController.navigate("sign_in") {
                            popUpTo("auth_options") { inclusive = false }
                        }
                    }
                )
            }
        }
    }
}
