package com.project.saaya.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.saaya.data.repository.LiveSafetyRepository
import com.project.saaya.live.LiveKitMediaClient
import com.project.saaya.ui.state.LiveSafetyViewModel
import io.livekit.android.renderer.SurfaceViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack

@Composable
fun LiveSafetyScreen(incidentId: String, repository: LiveSafetyRepository, onBack: () -> Unit,
                     onEndIncident: () -> Unit, onChat: () -> Unit = {}, onEvidence: () -> Unit = {}) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val factory = remember(repository) {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == LiveSafetyViewModel::class.java)
                @Suppress("UNCHECKED_CAST")
                return LiveSafetyViewModel(repository, LiveKitMediaClient(context.applicationContext)) as T
            }
        }
    }
    val model: LiveSafetyViewModel = viewModel(key = "live:$incidentId", factory = factory)
    val state by model.uiState.collectAsState()
    val media = model.media as LiveKitMediaClient
    val room by media.room.collectAsState()
    val video by media.video.collectAsState()
    val connection by media.connection.collectAsState()
    var wantsJoin by rememberSaveable(incidentId) { mutableStateOf(true) }
    var foreground by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    var permissionVersion by remember { mutableStateOf(0) }
    fun permissionsGranted() = listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO).all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionVersion++
    }
    DisposableEffect(lifecycle, model) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) { foreground = true; permissionVersion++ }
            if (event == Lifecycle.Event.ON_STOP) { foreground = false; model.leave() }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); model.leave() }
    }
    LaunchedEffect(foreground, wantsJoin, permissionVersion, incidentId) {
        if (foreground && wantsJoin) model.join(incidentId, permissionsGranted()) else model.leave()
    }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = { model.leave(); onBack() }) { Text("Back") }
        Text("Live safety session")
        TextButton(onClick = onChat) { Text("Open incident chat") }
        TextButton(onClick = { wantsJoin = false; model.leave(); onEvidence() }) { Text("Emergency evidence") }
        Text("Incident: $incidentId")
        Text(if (state.role == "publisher") "Your camera and microphone are shared with linked Trusted Circle viewers."
             else "Read-only live view. Your camera and microphone are not shared.")
        Text("Sharing and playback pause when this screen leaves the foreground. Return to resume.")
        if (state.loading) CircularProgressIndicator()
        if (state.ended) Text("This SOS incident has ended.")
        if (state.joined) {
            Text(connection)
            if (room != null && video != null) LiveSafetyVideo(room!!, video!!)
            else Text(if (state.role == "publisher") "Starting camera…" else "Waiting for the sender to share camera video…")
            TextButton(onClick = { wantsJoin = false; model.leave() }) { Text("Leave live session") }
        }
        state.error?.let { Text(it) }
        if (!state.ended && !state.loading && !state.joined) {
            TextButton(onClick = {
                wantsJoin = true
                if (state.role == "publisher" && !permissionsGranted()) {
                    permissions.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                } else model.join(incidentId, permissionsGranted())
            }) { Text(if (state.role == "publisher" && !permissionsGranted()) "Allow camera and microphone" else "Join / Retry") }
            if (state.role == "publisher") TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")))
            }) { Text("App permissions") }
        }
        if (state.role == "publisher" && !state.ended) {
            TextButton(onClick = { model.leave(); onEndIncident(); onBack() }) { Text("End SOS") }
        }
    }
}

@Composable
private fun LiveSafetyVideo(room: Room, track: VideoTrack) {
    val context = LocalContext.current
    val renderer = remember(room) { SurfaceViewRenderer(context).also { room.initVideoRenderer(it) } }
    DisposableEffect(track, renderer) {
        track.addRenderer(renderer)
        onDispose { track.removeRenderer(renderer) }
    }
    DisposableEffect(renderer) { onDispose { renderer.release() } }
    AndroidView(factory = { renderer }, modifier = Modifier.fillMaxWidth().height(260.dp))
}
