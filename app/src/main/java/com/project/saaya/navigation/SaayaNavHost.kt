package com.project.saaya.navigation

import androidx.compose.foundation.layout.PaddingValues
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
import com.project.saaya.ui.screens.*
import com.project.saaya.ui.state.OnboardingState
import kotlinx.coroutines.launch

private object Routes {
    const val Welcome = "welcome"
    const val Aadhaar = "onboarding/aadhaar"
    const val Phone = "onboarding/phone"
    const val Community = "onboarding/community"

    const val Home = "home"
    const val Journey = "journey"
    const val Network = "network"
    const val Activity = "activity"
    const val Profile = "profile"

    const val Chat = "chat"
    const val TrustedCircle = "trusted_circle"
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
                    val completedProfile =
                        UserProfile(
                            fullName = onboardingState.fullName.trim(),
                            phoneNumber = onboardingState.phoneNumber,
                            aadhaarVerified = onboardingState.aadhaarVerified,
                            phoneVerified = onboardingState.phoneVerified,
                            identifiesAsWoman = onboardingState.identifiesAsWoman,
                            registerAsVolunteer = onboardingState.registerAsVolunteer,
                            privacyAccepted = onboardingState.privacyAccepted,
                            onboardingComplete = true
                        )

                    coroutineScope.launch {
                        repository.saveUserProfile(completedProfile)

                        navController.navigate(Routes.Home) {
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
                onJourneyClick = { navController.navigate(Routes.Journey) { launchSingleTop = true } },
                onNetworkClick = { navController.navigate(Routes.Network) { launchSingleTop = true } },
                onActivityClick = { navController.navigate(Routes.Activity) { launchSingleTop = true } },
                onProfileClick = { navController.navigate(Routes.Profile) { launchSingleTop = true } },
                onChatClick = { navController.navigate(Routes.Chat) },
                onTrustedCircleClick = { navController.navigate(Routes.TrustedCircle) },
                onSaveSosContact = { phoneNumber ->
                    coroutineScope.launch {
                        repository.updateSosContact(phoneNumber)
                    }
                },
                onResetOnboarding = {
                    coroutineScope.launch {
                        repository.clearUserData()
                        navController.navigate(Routes.Welcome) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(Routes.Journey) {
            JourneyScreen(
                userProfile = currentProfile,
                onHomeClick = { navController.navigate(Routes.Home) { launchSingleTop = true } },
                onNetworkClick = { navController.navigate(Routes.Network) { launchSingleTop = true } },
                onActivityClick = { navController.navigate(Routes.Activity) { launchSingleTop = true } },
                onProfileClick = { navController.navigate(Routes.Profile) { launchSingleTop = true } },
                onTrustedCircleClick = { navController.navigate(Routes.TrustedCircle) },
                onChatClick = { navController.navigate(Routes.Chat) }
            )
        }

        composable(Routes.Network) {
            NetworkScreen(
                userProfile = currentProfile,
                onHomeClick = { navController.navigate(Routes.Home) { launchSingleTop = true } },
                onJourneyClick = { navController.navigate(Routes.Journey) { launchSingleTop = true } },
                onActivityClick = { navController.navigate(Routes.Activity) { launchSingleTop = true } },
                onProfileClick = { navController.navigate(Routes.Profile) { launchSingleTop = true } },
                onTrustedCircleClick = { navController.navigate(Routes.TrustedCircle) },
                onChatClick = { navController.navigate(Routes.Chat) }
            )
        }

        composable(Routes.Activity) {
            ActivityScreen(
                userProfile = currentProfile,
                onHomeClick = { navController.navigate(Routes.Home) { launchSingleTop = true } },
                onJourneyClick = { navController.navigate(Routes.Journey) { launchSingleTop = true } },
                onNetworkClick = { navController.navigate(Routes.Network) { launchSingleTop = true } },
                onProfileClick = { navController.navigate(Routes.Profile) { launchSingleTop = true } },
                onTrustedCircleClick = { navController.navigate(Routes.TrustedCircle) },
                onChatClick = { navController.navigate(Routes.Chat) }
            )
        }

        composable(Routes.Profile) {
            ProfileScreen(
                profile = currentProfile,
                onHomeClick = { navController.navigate(Routes.Home) { launchSingleTop = true } },
                onJourneyClick = { navController.navigate(Routes.Journey) { launchSingleTop = true } },
                onNetworkClick = { navController.navigate(Routes.Network) { launchSingleTop = true } },
                onActivityClick = { navController.navigate(Routes.Activity) { launchSingleTop = true } },
                onTrustedCircleClick = { navController.navigate(Routes.TrustedCircle) },
                onChatClick = { navController.navigate(Routes.Chat) },
                onSaveSosContact = { phoneNumber ->
                    coroutineScope.launch {
                        repository.updateSosContact(phoneNumber)
                    }
                },
                onResetOnboarding = {
                    coroutineScope.launch {
                        repository.clearUserData()
                        navController.navigate(Routes.Welcome) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(Routes.Chat) {
            InstantGroupScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.TrustedCircle) {
            TrustedCircleScreen(onBack = { navController.popBackStack() })
        }
    }
}
