package com.project.saaya.live

import android.content.Context
import com.project.saaya.ui.state.SafetyMedia
import io.livekit.android.ConnectOptions
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import io.livekit.android.util.LoggingLevel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LiveKitMediaClient(private val context: Context) : SafetyMedia {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var events: Job? = null
    private val currentRoom = MutableStateFlow<Room?>(null)
    val room = currentRoom.asStateFlow()
    private val currentVideo = MutableStateFlow<VideoTrack?>(null)
    val video = currentVideo.asStateFlow()
    private val connectionState = MutableStateFlow("Disconnected")
    val connection = connectionState.asStateFlow()

    override suspend fun connect(url: String, token: String, video: Boolean, audio: Boolean) {
        disconnect()
        LiveKit.loggingLevel = LoggingLevel.OFF
        LiveKit.enableWebRTCLogging = false
        val room = LiveKit.create(context.applicationContext)
        currentRoom.value = room
        connectionState.value = "Connecting"
        events = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            room.events.collect { event ->
                when (event) {
                    is RoomEvent.Reconnecting -> connectionState.value = "Reconnecting"
                    is RoomEvent.Reconnected -> connectionState.value = "Connected"
                    is RoomEvent.Disconnected -> connectionState.value = "Disconnected"
                    else -> Unit
                }
                
                // Track update logic:
                // If I am the publisher (sender), show my local video.
                // If I am the subscriber (recipient), show the remote video from the sender.
                val localVideo = room.localParticipant.trackPublications.values
                    .mapNotNull { it.track as? VideoTrack }.firstOrNull()
                val remoteVideo = room.remoteParticipants.values.flatMap { it.trackPublications.values }
                    .mapNotNull { it.track as? VideoTrack }.firstOrNull()
                
                currentVideo.value = localVideo ?: remoteVideo
            }
        }
        room.connect(url, token, options = ConnectOptions(autoSubscribe = true))
        
        if (audio) {
            check(room.localParticipant.setMicrophoneEnabled(true)) { "Microphone could not start" }
        }
        if (video) {
            check(room.localParticipant.setCameraEnabled(true)) { "Camera could not start" }
            currentVideo.value = room.localParticipant.trackPublications.values
                .mapNotNull { it.track as? VideoTrack }.firstOrNull()
        }
        connectionState.value = "Connected"
    }

    override fun disconnect() {
        events?.cancel()
        events = null
        currentVideo.value = null
        currentRoom.value?.let { it.disconnect(); it.release() }
        currentRoom.value = null
        connectionState.value = "Disconnected"
    }

    override fun release() { disconnect(); scope.cancel() }
}
