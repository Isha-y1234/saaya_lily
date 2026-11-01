package com.project.saaya.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.project.saaya.ui.state.NotificationSettingsViewModel

@Composable
fun NotificationSettingsScreen(viewModel: NotificationSettingsViewModel, onBack: () -> Unit,
                                onLiveSessions: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var recipientCode by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(viewModel) { viewModel.load() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("Back") }
        Text("Emergency notifications", style = MaterialTheme.typography.headlineSmall)
        TextButton(onClick = onLiveSessions) { Text("View live safety sessions") }
        Text("Allow notifications on this phone to receive SOS alerts.")
        TextButton(onClick = {
            val intent = if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            context.startActivity(intent)
        }) { Text("Notification permissions") }
        Text("Your recipient code", style = MaterialTheme.typography.titleMedium)
        Text("Share this code privately with a person who wants to send you SOS alerts.")
        SelectionContainer { Text(state.code.ifBlank { "Loading…" }) }
        Text("Link a Trusted Circle contact", style = MaterialTheme.typography.titleMedium)
        Text("Ask your contact for their recipient code. Linking it allows them to view incidents you notify them about.")
        OutlinedTextField(value = recipientCode, onValueChange = { recipientCode = it }, singleLine = true,
            label = { Text("Contact's recipient code") }, modifier = Modifier.fillMaxWidth())
        if (state.loading) CircularProgressIndicator()
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::load, enabled = !state.loading) { Text("Retry") }
        }
        if (!state.loading && state.contacts.isEmpty()) Text("Add a Trusted Circle contact first.")
        state.contacts.forEach { contact ->
            Text("${contact.name} · ${contact.phone}", style = MaterialTheme.typography.titleSmall)
            if (contact.id in state.linkedIds) {
                Text("Linked for SOS notifications")
                TextButton(onClick = { viewModel.unlink(contact.id) }, enabled = !state.loading) { Text("Remove notification link") }
            } else {
                TextButton(onClick = { viewModel.link(contact.id, recipientCode) },
                    enabled = !state.loading && recipientCode.trim().length == 32) { Text("Link using this code") }
            }
        }
    }
}
