package com.project.saaya.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.project.saaya.ui.sos.rememberSosCallAction
import com.project.saaya.ui.theme.SaayaBlack
import com.project.saaya.ui.theme.SaayaBorder
import com.project.saaya.ui.theme.SaayaEmergencyRed
import com.project.saaya.ui.theme.SaayaSuccessGreen
import com.project.saaya.ui.theme.SaayaSurface
import com.project.saaya.ui.theme.SaayaTextSecondary
import com.project.saaya.ui.theme.SaayaWhite

private val WarningOrange = Color(0xFFFF8A00)

@Composable
fun HomeScreen(
    userProfile: UserProfile,
    onSaveSosContact: (String) -> Unit,
    onResetOnboarding: () -> Unit
) {
    var selectedTab by rememberSaveable {
        mutableStateOf(HomeTab.Home)
    }

    var showCallConfirmation by rememberSaveable {
        mutableStateOf(false)
    }

    var sosError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val callSosContact = rememberSosCallAction(
        phoneNumber = userProfile.sosContactNumber,
        onError = { message ->
            sosError = message
        }
    )

    Scaffold(
        containerColor = SaayaWhite,
        bottomBar = {
            SaayaBottomNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (userProfile.sosContactNumber.isBlank()) {
                        sosError = "Add an SOS contact from your Profile first."
                    } else {
                        showCallConfirmation = true
                    }
                },
                icon = {
                    Text(
                        text = "SOS",
                        color = SaayaEmergencyRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                },
                text = {
                    Text(
                        text = "NEED HELP?",
                        color = SaayaBlack,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                },
                containerColor = SaayaWhite,
                contentColor = SaayaBlack,
                shape = RoundedCornerShape(28.dp),
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 7.dp
                )
            )
        },
        floatingActionButtonPosition = FabPosition.End
    ) { innerPadding ->

        when (selectedTab) {
            HomeTab.Home -> {
                HomeDashboard(
                    userName = userProfile.fullName.ifBlank { "Saaya User" },
                    contentPadding = innerPadding
                )
            }

            HomeTab.Profile -> {
                ProfileScreen(
                    profile = userProfile,
                    contentPadding = innerPadding,
                    onSaveSosContact = onSaveSosContact,
                    onResetOnboarding = onResetOnboarding
                )
            }

            else -> {
                PlaceholderTabScreen(
                    tab = selectedTab,
                    contentPadding = innerPadding
                )
            }
        }
    }

    if (showCallConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showCallConfirmation = false
            },
            title = {
                Text("Call your SOS contact?")
            },
            text = {
                Text(
                    text = "Saaya will call ${maskSosNumber(userProfile.sosContactNumber)} immediately."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCallConfirmation = false
                        callSosContact()
                    }
                ) {
                    Text(
                        text = "Call now",
                        color = SaayaEmergencyRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCallConfirmation = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    sosError?.let { errorMessage ->
        AlertDialog(
            onDismissRequest = {
                sosError = null
            },
            title = {
                Text("SOS calling unavailable")
            },
            text = {
                Text(errorMessage)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        sosError = null
                        selectedTab = HomeTab.Profile
                    }
                ) {
                    Text("Open Profile")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        sosError = null
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}

private fun maskSosNumber(
    phoneNumber: String
): String {
    if (phoneNumber.length <= 4) {
        return phoneNumber
    }

    return "••••••${phoneNumber.takeLast(4)}"
}

@Composable
private fun HomeDashboard(
    userName: String,
    contentPadding: PaddingValues
) {
    var destination by rememberSaveable {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaayaWhite)
            .padding(contentPadding)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(
                top = 10.dp,
                bottom = 100.dp
            )
    ) {
        HomeHeader(
            userName = userName
        )

        Spacer(Modifier.height(18.dp))

        JourneyCard(
            destination = destination,
            onDestinationChange = {
                destination = it
            },
            onStartJourney = {
                // Navigate to the journey tracking screen here.
            }
        )

        Spacer(Modifier.height(16.dp))

        SafetyActionsGrid()

        Spacer(Modifier.height(16.dp))

        StatusSummaryRow()

        Spacer(Modifier.height(14.dp))

        AdvisoryCard()
    }
}

@Composable
private fun HomeHeader(
    userName: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = "Saaya safety",
            tint = SaayaBlack,
            modifier = Modifier.size(24.dp)
        )

        Text(
            text = "Saaya",
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Icon(
            imageVector = Icons.Outlined.SignalCellularAlt,
            contentDescription = "Network status",
            tint = SaayaBlack,
            modifier = Modifier.size(23.dp)
        )
    }

    Spacer(Modifier.height(18.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "Good evening,",
                color = SaayaTextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = userName,
                color = SaayaBlack,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Surface(
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = SaayaBlack
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Profile",
                    tint = SaayaWhite,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.LocationOn,
            contentDescription = null,
            tint = SaayaSuccessGreen,
            modifier = Modifier.size(16.dp)
        )

        Spacer(Modifier.width(5.dp))

        Text(
            text = "DOWNTOWN METRO CORE",
            color = SaayaTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }

    Spacer(Modifier.height(10.dp))

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = SaayaWhite,
        border = BorderStroke(
            width = 1.dp,
            color = SaayaSuccessGreen
        )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 11.dp,
                vertical = 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = SaayaSuccessGreen,
                modifier = Modifier.size(14.dp)
            )

            Spacer(Modifier.width(6.dp))

            Text(
                text = "SAFETY SERVICES ACTIVE",
                color = SaayaSuccessGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun JourneyCard(
    destination: String,
    onDestinationChange: (String) -> Unit,
    onStartJourney: () -> Unit
) {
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
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = "Where to?",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = destination,
                onValueChange = onDestinationChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Enter destination...")
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SaayaSurface,
                    unfocusedContainerColor = SaayaSurface,
                    focusedBorderColor = SaayaBlack,
                    unfocusedBorderColor = SaayaBorder
                )
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onStartJourney,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SaayaBlack,
                    contentColor = SaayaWhite
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.DirectionsWalk,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    text = "Start a Journey",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun SafetyActionsGrid() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SafetyActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.Block,
            iconColor = SaayaEmergencyRed,
            title = "Isolation Mode"
        )

        SafetyActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.DirectionsCar,
            iconColor = SaayaBlack,
            title = "Scan Vehicle"
        )
    }

    Spacer(Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SafetyActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.Groups,
            iconColor = SaayaSuccessGreen,
            title = "Trusted Circle"
        )

        SafetyActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.SupportAgent,
            iconColor = SaayaBlack,
            title = "Helplines"
        )
    }
}

@Composable
private fun SafetyActionCard(
    modifier: Modifier,
    icon: ImageVector,
    iconColor: Color,
    title: String
) {
    Surface(
        modifier = modifier.height(104.dp),
        shape = RoundedCornerShape(13.dp),
        color = SaayaWhite,
        border = BorderStroke(
            width = 1.dp,
            color = SaayaBorder
        ),
        onClick = {
            // Handle the selected safety action here.
        }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )

            Spacer(Modifier.height(9.dp))

            Text(
                text = title,
                color = SaayaBlack,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StatusSummaryRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatusSummaryCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.Groups,
            iconColor = SaayaSuccessGreen,
            value = "4",
            label = "REACHABLE"
        )

        StatusSummaryCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.HealthAndSafety,
            iconColor = SaayaBlack,
            value = "Nearby",
            label = "ASSISTANCE"
        )
    }
}

@Composable
private fun StatusSummaryCard(
    modifier: Modifier,
    icon: ImageVector,
    iconColor: Color,
    value: String,
    label: String
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SaayaSurface
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
                color = SaayaWhite,
                border = BorderStroke(
                    width = 1.dp,
                    color = SaayaBorder
                )
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.width(9.dp))

            Column {
                Text(
                    text = value,
                    color = SaayaBlack,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = label,
                    color = SaayaTextSecondary,
                    fontSize = 8.sp
                )
            }
        }
    }
}

@Composable
private fun AdvisoryCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SaayaSurface
    ) {
        Row {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(92.dp)
                    .background(WarningOrange)
            )

            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = WarningOrange,
                    modifier = Modifier.size(19.dp)
                )

                Spacer(Modifier.width(10.dp))

                Column {
                    Text(
                        text = "System Advisory",
                        color = SaayaTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = "Routine server maintenance is scheduled for 02:00 AM local time. Core safety features will remain active.",
                        color = SaayaTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceholderTabScreen(
    tab: HomeTab,
    contentPadding: PaddingValues
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SaayaWhite)
            .padding(contentPadding)
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${tab.label} screen coming next",
            color = SaayaTextSecondary,
            style = MaterialTheme.typography.titleMedium
        )
    }
}
