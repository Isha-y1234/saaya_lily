package com.project.saaya.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.project.saaya.ui.theme.SaayaEmergencyRed
import com.project.saaya.ui.theme.SaayaWhite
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
        if (foreground && wantsJoin) {
            model.join(incidentId, permissionsGranted())
        } else {
            model.leave()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Full screen video
        if (state.joined && room != null && video != null) {
            LiveSafetyVideo(room!!, video!!, modifier = Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (state.loading) {
                        CircularProgressIndicator(color = SaayaWhite)
                        Text("Connecting emergency call...", color = SaayaWhite, modifier = Modifier.padding(top = 16.dp))
                    } else if (state.ended) {
                        Text("Emergency call ended.", color = SaayaWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) {
                            Text("Back to Home", color = SaayaWhite)
                        }
                    } else if (state.error != null) {
                        Text(state.error!!, color = SaayaEmergencyRed, modifier = Modifier.padding(16.dp))
                        TextButton(onClick = { wantsJoin = true }) {
                            Text("Retry Connection", color = SaayaWhite)
                        }
                    }
                }
            }
        }

        // Overlay UI
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 48.dp, start = 24.dp, end = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = SaayaEmergencyRed,
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, null, tint = SaayaWhite, modifier = Modifier.size(16.dp))
                        Text(" LIVE SOS ", color = SaayaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                
                Text(connection, color = SaayaWhite.copy(alpha = 0.7f), fontSize = 12.sp)
            }

            Spacer(Modifier.weight(1f))

            // Bottom Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .padding(vertical = 32.dp, horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onChat,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = SaayaWhite.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, "Chat", tint = SaayaWhite)
                }

                IconButton(
                    onClick = {
                        if (state.role == "publisher") onEndIncident()
                        model.leave()
                        onBack()
                    },
                    modifier = Modifier.size(72.dp),
                    colors = IconButtonDefaults.iconButtonColors(containerColor = SaayaEmergencyRed)
                ) {
                    Icon(Icons.Default.CallEnd, "End Call", tint = SaayaWhite, modifier = Modifier.size(32.dp))
                }

                if (state.role == "publisher") {
                    IconButton(
                        onClick = onEvidence,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = SaayaWhite.copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.Default.Warning, "Evidence", tint = SaayaWhite)
                    }
                }
            }
        }
        
        // Permission check overlay
        if (!state.loading && !state.joined && !state.ended && state.role == "publisher" && !permissionsGranted()) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("Permissions Required", color = SaayaWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Saaya needs camera and microphone access for emergency calls.", 
                        color = SaayaWhite.copy(alpha = 0.8f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    TextButton(onClick = {
                        permissions.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                    }) {
                        Text("Grant Permissions", color = SaayaWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSafetyVideo(room: Room, track: VideoTrack, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val renderer = remember(room) { SurfaceViewRenderer(context).also { room.initVideoRenderer(it) } }
    DisposableEffect(track, renderer) {
        track.addRenderer(renderer)
        onDispose { track.removeRenderer(renderer) }
    }
    DisposableEffect(renderer) { onDispose { renderer.release() } }
    AndroidView(factory = { renderer }, modifier = modifier)
}
