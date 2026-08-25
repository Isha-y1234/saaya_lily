package com.project.saaya.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.project.saaya.ui.components.InformationCard
import com.project.saaya.ui.components.OnboardingScaffold
import com.project.saaya.ui.components.SaayaOutlinedTextField
import com.project.saaya.ui.components.SoftNote
import com.project.saaya.ui.state.OnboardingState
import com.project.saaya.ui.theme.SaayaBlack
import com.project.saaya.ui.theme.SaayaEmergencyRed
import com.project.saaya.ui.theme.SaayaSuccessGreen
import com.project.saaya.ui.theme.SaayaTextSecondary
import com.project.saaya.ui.theme.SaayaWhite

@Composable
fun AadhaarVerificationScreen(
    state: OnboardingState,
    onContinue: () -> Unit
) {
    var showError by rememberSaveable {
        mutableStateOf(false)
    }

    OnboardingScaffold(
        step = 1,
        title = "Verify your identity",
        subtitle = "A verified identity keeps Saaya's trusted safety network accountable.",
        primaryButtonText = "Continue to phone verification",
        primaryButtonEnabled = state.aadhaarVerified,
        onPrimaryButtonClick = onContinue
    ) {
        InformationCard(
            icon = Icons.Outlined.Badge,
            title = "Verify with Aadhaar",
            trailing = {
                Text(
                    text = if (state.aadhaarVerified) {
                        "Verified"
                    } else {
                        "Required"
                    },
                    color = if (state.aadhaarVerified) {
                        SaayaSuccessGreen
                    } else {
                        SaayaEmergencyRed
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        ) {
            Text(
                text = "Complete authorized KYC to confirm that you meet the safety criteria for this network.",
                style = MaterialTheme.typography.bodySmall,
                color = SaayaTextSecondary
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            SaayaOutlinedTextField(
                value = state.aadhaarNumber,
                onValueChange = { input ->
                    state.aadhaarNumber = input
                        .filter { character ->
                            character.isDigit()
                        }
                        .take(12)

                    state.aadhaarVerified = false
                    showError = false
                },
                label = "Aadhaar number",
                placeholder = "XXXX XXXX XXXX",
                isError = showError,
                supportingText = if (showError) {
                    "Enter a valid 12-digit Aadhaar number"
                } else {
                    "Used only to initiate authorized verification"
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null
                    )
                }
            )

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Button(
                onClick = {
                    if (state.aadhaarNumber.length == 12) {
                        /*
                         * UI prototype only.
                         * Replace this with the real authorized
                         * Aadhaar/KYC verification callback.
                         */
                        state.aadhaarVerified = true
                    } else {
                        showError = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SaayaBlack,
                    contentColor = SaayaWhite
                )
            ) {
                Text(
                    text = if (state.aadhaarVerified) {
                        "Aadhaar verified"
                    } else {
                        "Verify Aadhaar"
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        SoftNote(
            text = "Your raw Aadhaar number should never be stored or logged. Connect this screen only to an authorized verification provider."
        )
    }
}
