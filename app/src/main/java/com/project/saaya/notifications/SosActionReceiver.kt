package com.project.saaya.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.project.saaya.data.local.EncryptedAuthSessionStore
import com.project.saaya.data.remote.NotificationApiService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import com.project.saaya.data.auth.SessionManager
import com.project.saaya.data.remote.TrustedCircleDependencies

class SosActionReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        const val ACTION_DISMISS = "com.project.saaya.ACTION_SOS_DISMISS"
        const val EXTRA_INCIDENT_ID = "incidentId"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val incidentId = intent.getStringExtra(EXTRA_INCIDENT_ID) ?: return
        
        when (intent.action) {
            ACTION_DISMISS -> {
                NotificationManagerCompat.from(context).cancel("saaya-sos:$incidentId", 1001)
                recordDismissal(context, incidentId)
            }
        }
    }

    private fun recordDismissal(context: Context, incidentId: String) {
        val store = EncryptedAuthSessionStore(context)
        val session = store.read() ?: return
        val pendingResult = goAsync()
        scope.launch {
            try {
                val sessions = SessionManager(store).apply { activate(session) }
                val api = TrustedCircleDependencies.createRetrofit(sessions).create(NotificationApiService::class.java)
                withTimeout(8000) { api.dismissAlert(incidentId) }
            } catch (_: Exception) {
                // Local notification dismissal still works when the backend is unreachable.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
