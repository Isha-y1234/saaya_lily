package com.project.saaya.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.saaya.ui.theme.SaayaBlack
import com.project.saaya.ui.theme.SaayaTextSecondary
import com.project.saaya.ui.theme.SaayaWhite

enum class HomeTab(
    val label: String
) {
    Home("Home"),
    Isolation("Isolation"),
    InstantGroup("Group"),
    TrustedCircle("Circle"),
    Profile("Profile")
}

@Composable
fun SaayaBottomNavigationBar(
    selectedTab: HomeTab,
    onTabSelected: (HomeTab) -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .navigationBarsPadding()
            .height(80.dp),
        containerColor = SaayaWhite,
        tonalElevation = 8.dp
    ) {
        HomeTab.entries.forEach { tab ->

            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = {
                    onTabSelected(tab)
                },
                icon = {
                    Icon(
                        imageVector = getTabIcon(tab),
                        contentDescription = tab.label,
                        modifier = Modifier.size(21.dp)
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        fontSize = 10.sp
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = SaayaBlack,
                    selectedTextColor = SaayaBlack,
                    indicatorColor = SaayaWhite,
                    unselectedIconColor = SaayaTextSecondary,
                    unselectedTextColor = SaayaTextSecondary
                )
            )
        }
    }
}

private fun getTabIcon(
    tab: HomeTab
): ImageVector {
    return when (tab) {
        HomeTab.Home -> Icons.Filled.Home
        HomeTab.Isolation -> Icons.Outlined.HealthAndSafety
        HomeTab.InstantGroup -> Icons.Outlined.Groups
        HomeTab.TrustedCircle -> Icons.Outlined.Person
        HomeTab.Profile -> Icons.Outlined.PersonOutline
    }
}
