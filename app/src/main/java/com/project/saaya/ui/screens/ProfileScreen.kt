package com.project.saaya.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.saaya.data.model.UserProfile
import com.project.saaya.ui.components.HomeTab
import com.project.saaya.ui.components.SaayaBottomNavigationBar
import com.project.saaya.ui.components.SaayaTopBar
import com.project.saaya.ui.components.SmallSosButton
import com.project.saaya.ui.components.SosContactSection
import com.project.saaya.ui.theme.SaayaBlack
import com.project.saaya.ui.theme.SaayaBorder
import com.project.saaya.ui.theme.SaayaEmergencyRed
import com.project.saaya.ui.theme.SaayaSuccessGreen
import com.project.saaya.ui.theme.SaayaSurface
import com.project.saaya.ui.theme.SaayaTextSecondary
import com.project.saaya.ui.theme.SaayaWhite

@Composable
fun ProfileScreen(
    profile: UserProfile,
    onHomeClick: () -> Unit,
    onJourneyClick: () -> Unit,
    onNetworkClick: () -> Unit,
    onActivityClick: () -> Unit,
    onTrustedCircleClick: () -> Unit,
    onChatClick: () -> Unit,
    onSaveSosContact: (String) -> Unit,
    onResetOnboarding: () -> Unit
) {
    var showResetDialog by rememberSaveable {
        mutableStateOf(false)
    }

    Scaffold(
        bottomBar = {
            SaayaBottomNavigationBar(
                selectedTab = HomeTab.Profile,
                onTabSelected = { tab ->
                    when (tab) {
                        HomeTab.Home -> onHomeClick()
                        HomeTab.Journey -> onJourneyClick()
                        HomeTab.Network -> onNetworkClick()
                        HomeTab.Activity -> onActivityClick()
                        HomeTab.Profile -> Unit
                    }
                }
            )
        },
        floatingActionButton = {
            SmallSosButton(
                onClick = { /* SOS trigger */ }
            )
        }
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(
                    top = 18.dp,
                    bottom = 20.dp
                )
        ) {
            SaayaTopBar(
                onTrustedCircleClick = onTrustedCircleClick,
                onChatClick = onChatClick
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "PROFILE",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = SaayaBlack
            )

            Spacer(Modifier.height(24.dp))

            ProfileHeader(profile)

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Personal details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SaayaWhite,
                border = BorderStroke(
                    width = 1.dp,
                    color = SaayaBorder
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    ProfileDetailRow(
                        icon = Icons.Outlined.Badge,
                        label = "Full name",
                        value = profile.fullName.ifBlank {
                            "Not provided"
                        }
                    )

                    ProfileDivider()

                    ProfileDetailRow(
                        icon = Icons.Outlined.PhoneAndroid,
                        label = "Phone number",
                        value = maskPhoneNumber(
                            profile.phoneNumber
                        )
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "Emergency contact",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(10.dp))

            SosContactSection(
                currentNumber = profile.sosContactNumber,
                onSave = onSaveSosContact
            )

            Spacer(Modifier.height(22.dp))

            Text(
                text = "Verification",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SaayaWhite,
                border = BorderStroke(
                    width = 1.dp,
                    color = SaayaBorder
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    ProfileDetailRow(
                        icon = Icons.Outlined.Badge,
                        label = "Aadhaar verification",
                        value = verificationText(
                            profile.aadhaarVerified
                        ),
                        valueColor = verificationColor(
                            profile.aadhaarVerified
                        )
                    )

                    ProfileDivider()

                    ProfileDetailRow(
                        icon = Icons.Outlined.PhoneAndroid,
                        label = "Phone verification",
                        value = verificationText(
                            profile.phoneVerified
                        ),
                        valueColor = verificationColor(
                            profile.phoneVerified
                        )
                    )

                    ProfileDivider()

                    ProfileDetailRow(
                        icon = Icons.Outlined.Groups,
                        label = "Community",
                        value = if (profile.identifiesAsWoman) {
                            "Women-only member"
                        } else {
                            "Not confirmed"
                        }
                    )

                    ProfileDivider()

                    ProfileDetailRow(
                        icon =
                        Icons.Outlined.VolunteerActivism,
                        label = "Volunteer status",
                        value =
                        if (profile.registerAsVolunteer) {
                            "Registered"
                        } else {
                            "Standard member"
                        }
                    )

                    ProfileDivider()

                    ProfileDetailRow(
                        icon = Icons.Outlined.PrivacyTip,
                        label = "Privacy consent",
                        value =
                        if (profile.privacyAccepted) {
                            "Accepted"
                        } else {
                            "Not accepted"
                        },
                        valueColor =
                        if (profile.privacyAccepted) {
                            SaayaSuccessGreen
                        } else {
                            SaayaEmergencyRed
                        }
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SaayaSurface
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        tint = SaayaBlack,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        text = "Your basic profile is stored locally on this device. Raw Aadhaar and OTP information are never saved.",
                        color = SaayaTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            OutlinedButton(
                onClick = {
                    showResetDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = SaayaEmergencyRed
                )
            ) {
                Text(
                    text = "Reset onboarding and sign out",
                    color = SaayaEmergencyRed,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = {
                showResetDialog = false
            },
            title = {
                Text("Reset your Saaya profile?")
            },
            text = {
                Text(
                    "Your locally stored name, phone number and onboarding preferences will be removed."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetOnboarding()
                    }
                ) {
                    Text(
                        text = "Reset",
                        color = SaayaEmergencyRed
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProfileHeader(
    profile: UserProfile
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(82.dp),
            shape = CircleShape,
            color = SaayaBlack
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profile.fullName
                        .trim()
                        .firstOrNull()
                        ?.uppercase()
                        ?: "S",
                    color = SaayaWhite,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = profile.fullName.ifBlank {
                "Saaya User"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement =
            Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = SaayaSuccessGreen,
                modifier = Modifier.size(17.dp)
            )

            Text(
                text = "Verified Saaya member",
                color = SaayaSuccessGreen,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ProfileDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = SaayaBlack
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = SaayaSurface
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SaayaBlack,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = label,
                color = SaayaTextSecondary,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = value,
                color = valueColor,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ProfileDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 14.dp),
        color = SaayaBorder
    )
}

private fun maskPhoneNumber(
    phoneNumber: String
): String {
    if (phoneNumber.length < 4) {
        return "Not provided"
    }

    return "+91 ••••••${phoneNumber.takeLast(4)}"
}

private fun verificationText(
    verified: Boolean
): String {
    return if (verified) {
        "Verified"
    } else {
        "Not verified"
    }
}

private fun verificationColor(
    verified: Boolean
): Color {
    return if (verified) {
        SaayaSuccessGreen
    } else {
        SaayaEmergencyRed
    }
}
