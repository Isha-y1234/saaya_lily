package com.project.saaya.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.saaya.ui.components.HomeTab
import com.project.saaya.ui.components.SaayaBottomNavigationBar
import com.project.saaya.ui.components.SaayaTopBar
import com.project.saaya.ui.components.SmallSosButton
import com.project.saaya.ui.theme.SaayaBlack
import com.project.saaya.ui.theme.SaayaWhite

@Composable
fun ActivityScreen(
    onHomeClick: () -> Unit,
    onJourneyClick: () -> Unit,
    onNetworkClick: () -> Unit,
    onProfileClick: () -> Unit,
    onTrustedCircleClick: () -> Unit,
    onChatClick: () -> Unit
) {
    Scaffold(
        containerColor = SaayaWhite,
        bottomBar = {
            SaayaBottomNavigationBar(
                selectedTab = HomeTab.Activity,
                onTabSelected = { tab ->
                    when (tab) {
                        HomeTab.Home -> onHomeClick()
                        HomeTab.Journey -> onJourneyClick()
                        HomeTab.Network -> onNetworkClick()
                        HomeTab.Activity -> Unit
                        HomeTab.Profile -> onProfileClick()
                    }
                }
            )
        },
        floatingActionButton = {
            SmallSosButton(onClick = { /* SOS trigger */ })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            SaayaTopBar(
                onTrustedCircleClick = onTrustedCircleClick,
                onChatClick = onChatClick
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "ACTIVITY (LOGS)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = SaayaBlack
            )

            Spacer(Modifier.height(20.dp))

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("Activity Screen Placeholder")
            }
        }
    }
}
