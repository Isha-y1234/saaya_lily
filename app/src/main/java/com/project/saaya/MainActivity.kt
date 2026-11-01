package com.project.saaya

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import com.project.saaya.data.local.UserPreferencesRepository
import com.project.saaya.navigation.SaayaNavHost
import com.project.saaya.ui.theme.SaayaTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.saaya.ui.state.AuthViewModel
import com.project.saaya.notifications.SosNotificationPayload

class MainActivity : ComponentActivity() {
    private val pendingSos = mutableStateOf<SosNotificationPayload?>(null)

    private fun parseSos(intent: Intent?): SosNotificationPayload? = runCatching { SosNotificationPayload.parse(
        listOf("type", "incidentId", "recipientId", "title", "body").mapNotNull { name ->
            intent?.getStringExtra(name)?.let { name to it }
        }.toMap()
    ) }.getOrNull()

    private fun clearSosIntent() {
        pendingSos.value = null
        listOf("type", "incidentId", "recipientId", "title", "body").forEach { intent?.removeExtra(it) }
        intent?.data = null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingSos.value = parseSos(intent)
    }

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)
        pendingSos.value = if (savedInstanceState?.getString("sosIncidentId") != null) {
            SosNotificationPayload.parse(mapOf("type" to "SOS",
                "incidentId" to savedInstanceState.getString("sosIncidentId").orEmpty(),
                "recipientId" to savedInstanceState.getString("sosRecipientId").orEmpty()))
        } else parseSos(intent)

        enableEdgeToEdge()

        setContent {
            SaayaTheme {
                val repository = remember {
                    UserPreferencesRepository(
                        applicationContext
                    )
                }

                SaayaNavHost(
                    repository = repository,
                    authViewModel = viewModel(factory = AuthViewModel.Factory(applicationContext, repository)),
                    pendingSosAlert = pendingSos.value,
                    onSosAlertHandled = ::clearSosIntent
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        pendingSos.value?.let {
            outState.putString("sosIncidentId", it.incidentId)
            outState.putString("sosRecipientId", it.recipientId)
        }
        super.onSaveInstanceState(outState)
    }
}
