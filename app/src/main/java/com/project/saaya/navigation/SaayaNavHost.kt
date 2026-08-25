package com.project.saaya.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.project.saaya.data.local.UserPreferencesRepository
import com.project.saaya.data.model.UserProfile
import com.project.saaya.ui.screens.AadhaarVerificationScreen
import com.project.saaya.ui.screens.CommunityConfirmationScreen
import com.project.saaya.ui.screens.HomeScreen
import com.project.saaya.ui.screens.PhoneVerificationScreen
import com.project.saaya.ui.screens.SplashScreen
import com.project.saaya.ui.screens.WelcomeScreen
import com.project.saaya.ui.state.OnboardingState
import kotlinx.coroutines.launch

private object Routes {
    const val Welcome = "welcome"
    const val Aadhaar = "onboarding/aadhaar"
    const val Phone = "onboarding/phone"
    const val Community = "onboarding/community"
    const val Home = "home"
}

@Composable
fun SaayaNavHost(
    repository: UserPreferencesRepository
) {
    val storedProfile by repository.userProfile
        .collectAsState(initial = null)

    var splashFinished by rememberSaveable {
        mutableStateOf(false)
    }

    /*
     * Keep displaying the splash until:
     * 1. its minimum duration has completed, and
     * 2. local DataStore has loaded.
     */
    if (!splashFinished || storedProfile == null) {
        SplashScreen(
            onFinished = {
                splashFinished = true
            }
        )
        return
    }

    val currentProfile = storedProfile ?: return
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()

    val onboardingState = remember {
        OnboardingState()
    }

    val startDestination =
        if (currentProfile.onboardingComplete) {
            Routes.Home
        } else {
            Routes.Welcome
        }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.Welcome) {
            WelcomeScreen(
                onGetStarted = {
                    navController.navigate(Routes.Aadhaar)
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
                    navController.navigate(
                        Routes.Community
                    )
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
                    val completedProfile =
                        UserProfile(
                            fullName =
                                onboardingState.fullName
                                    .trim(),

                            phoneNumber =
                                onboardingState.phoneNumber,

                            /*
                             * Store only verification status,
                             * never the raw Aadhaar number.
                             */
                            aadhaarVerified =
                                onboardingState
                                    .aadhaarVerified,

                            phoneVerified =
                                onboardingState
                                    .phoneVerified,

                            identifiesAsWoman =
                                onboardingState
                                    .identifiesAsWoman,

                            registerAsVolunteer =
                                onboardingState
                                    .registerAsVolunteer,

                            privacyAccepted =
                                onboardingState
                                    .privacyAccepted,

                            onboardingComplete = true
                        )

                    coroutineScope.launch {
                        repository.saveUserProfile(
                            completedProfile
                        )

                        navController.navigate(
                            Routes.Home
                        ) {
                            popUpTo(Routes.Welcome) {
                                inclusive = true
                            }

                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(Routes.Home) {
            HomeScreen(
                userProfile = currentProfile,
                onSaveSosContact = { phoneNumber ->
                    coroutineScope.launch {
                        repository.updateSosContact(
                            phoneNumber
                        )
                    }
                },
                onResetOnboarding = {
                    coroutineScope.launch {
                        repository.clearUserData()

                        navController.navigate(
                            Routes.Welcome
                        ) {
                            popUpTo(Routes.Home) {
                                inclusive = true
                            }

                            launchSingleTop = true
                        }
                    }
                }
            )
        }
    }
}
