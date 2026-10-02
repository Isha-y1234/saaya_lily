package com.project.saaya.ui.sos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import com.project.saaya.ui.state.IncidentViewModel

val LocalIncidentViewModel = staticCompositionLocalOf<IncidentViewModel?> { null }

/** One authenticated SOS host serves every existing SOS button and survives screen navigation. */
@Composable
fun IncidentSosHost(viewModel: IncidentViewModel, content: @Composable () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var callError by remember { mutableStateOf<String?>(null) }
    val call = rememberEmergencyCallAction(state.pendingCallNumber.orEmpty()) { callError = it }

    DisposableEffect(viewModel) {
        onDispose { viewModel.clearSessionState() }
    }
    LaunchedEffect(viewModel) { viewModel.refresh() }
    LaunchedEffect(state.pendingCallNumber) {
        if (state.pendingCallNumber != null) {
            // Consume before launching the call so recomposition cannot dial a second time.
            viewModel.consumeCall()
            call()
        }
    }

    CompositionLocalProvider(LocalIncidentViewModel provides viewModel) { content() }

    if (state.isLoading && !state.isRefreshing) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(if (state.isStartingSos) "Starting SOS…" else "Updating incidents…") },
            text = {
                Row(horizontalArrangement = Arrangement.Start) {
                    CircularProgressIndicator()
                    Spacer(Modifier.width(16.dp))
                    Text("Connecting to Saaya. Please wait.")
                }
            },
            confirmButton = {},
            dismissButton = if (state.isStartingSos && state.fallbackCallNumber != null) ({
                TextButton(onClick = {
                    // An emergency call remains available even during a slow/cold Render startup.
                    viewModel.callAnyway()
                }) { Text("Call contact now") }
            }) else null
        )
    }
    val error = callError ?: state.error
    if (error != null && !state.isLoading) {
        AlertDialog(
            onDismissRequest = { callError = null; viewModel.dismissError() },
            title = { Text("SOS") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { callError = null; viewModel.dismissError() }) { Text("OK") }
            },
            dismissButton = if (state.fallbackCallNumber != null) ({
                TextButton(onClick = { viewModel.callAnyway() }) { Text("Call contact anyway") }
            }) else null
        )
    }
}
