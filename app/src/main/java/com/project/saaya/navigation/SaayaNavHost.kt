package com.project.saaya.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.project.saaya.ui.screens.AadhaarVerificationScreen
import com.project.saaya.ui.screens.CommunityConfirmationScreen
import com.project.saaya.ui.screens.PhoneVerificationScreen
import com.project.saaya.ui.screens.RegistrationCompleteScreen
import com.project.saaya.ui.screens.SplashScreen
import com.project.saaya.ui.state.OnboardingState

private object Routes {
    const val Splash = "splash"
    const val Aadhaar = "onboarding/aadhaar"
    const val Phone = "onboarding/phone"
    const val Community = "onboarding/community"
    const val Complete = "onboarding/complete"
}

@Composable
fun SaayaNavHost() {

    val navController = rememberNavController()
    val onboardingState = remember {
        OnboardingState()
    }

    NavHost(
        navController = navController,
        startDestination = Routes.Splash
    ) {
        composable(Routes.Splash) {
            SplashScreen(
                onFinished = {
                    navController.navigate(Routes.Aadhaar) {
                        popUpTo(Routes.Splash) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(Routes.Aadhaar) {
            AadhaarVerificationScreen(
                state = onboardingState,
                onContinue = {
                    navController.navigate(Routes.Phone)
                }
            )
        }

        composable(Routes.Phone) {
            PhoneVerificationScreen(
                state = onboardingState,
                onBack = {
                    navController.popBackStack()
                },
                onContinue = {
                    navController.navigate(Routes.Community)
                }
            )
        }

        composable(Routes.Community) {
            CommunityConfirmationScreen(
                state = onboardingState,
                onBack = {
                    navController.popBackStack()
                },
                onComplete = {
                    navController.navigate(Routes.Complete) {
                        popUpTo(Routes.Aadhaar) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(Routes.Complete) {
            RegistrationCompleteScreen()
        }
    }
}
