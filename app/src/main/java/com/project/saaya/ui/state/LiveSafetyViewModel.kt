package com.project.saaya.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.saaya.data.repository.*
import com.project.saaya.notifications.SosNotifications
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

interface SafetyMedia {
    suspend fun connect(url: String, token: String, video: Boolean, audio: Boolean)
    fun disconnect()
    fun release()
}

data class LiveSafetyState(
    val loading: Boolean = false,
    val joined: Boolean = false,
    val role: String? = null,
    val ended: Boolean = false,
    val error: String? = null,
    val chatConnected: Boolean = false,
    val chatMessages: List<IncidentMessage> = emptyList(),
    val chatStatus: String = "Connecting to chat...",
    val chatError: String? = null,
    val chatReadOnly: Boolean = false,
    val isSending: Boolean = false,
    val hasOlderMessages: Boolean = true,
    val olderMessagesLoading: Boolean = false,
    val chatDraft: String = "",
    val chatDenied: Boolean = false
)

class LiveSafetyViewModel(
    private val applicationContext: Context,
    private val repository: LiveSafetyRepository,
    private val chatRepository: IncidentChatRepository,
    val media: SafetyMedia
) : ViewModel() {
    private val state = MutableStateFlow(LiveSafetyState())
    val uiState: StateFlow<LiveSafetyState> = state.asStateFlow()
    private var connection: Job? = null
    private var chatJob: Job? = null
    private var currentIncidentId: String? = null

    fun join(incidentId: String, publishingPermission: Boolean) {
        if (state.value.loading || (state.value.joined && currentIncidentId == incidentId)) return
        currentIncidentId = incidentId
        connection?.cancel()
        state.value = state.value.copy(loading = true, error = null, ended = false)
        connection = viewModelScope.launch {
            try {
                val status = try {
                    repository.status(incidentId)
                } catch (e: HttpException) {
                    if (e.code() in listOf(401, 403, 404, 409, 410)) {
                        handleSessionEnd(incidentId)
                        return@launch
                    }
                    throw e
                }

                if (!status.active) {
                    handleSessionEnd(incidentId)
                    return@launch
                }

                state.value = state.value.copy(role = status.role)
                if (!publishingPermission) {
                    state.value = state.value.copy(
                        loading = false,
                        error = "Allow camera and microphone to participate in the emergency SOS."
                    )
                    return@launch
                }
                val credential = repository.join(incidentId)
                require(credential.role == status.role)
                media.connect(
                    credential.url, credential.token,
                    video = credential.role == "publisher",
                    audio = true
                )
                state.value = state.value.copy(loading = false, joined = true, role = status.role)

                // Connect Chat
                connectChat(incidentId)

                while (true) {
                    delay(5000)
                    val current = try {
                        repository.status(incidentId)
                    } catch (e: HttpException) {
                        if (e.code() in listOf(401, 403, 404, 409, 410)) {
                            handleSessionEnd(incidentId)
                            return@launch
                        }
                        throw e
                    }

                    if (!current.active) {
                        handleSessionEnd(incidentId)
                        return@launch
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                media.disconnect()
                if (failure is HttpException && failure.code() in listOf(401, 403, 404, 409)) {
                    handleSessionEnd(incidentId)
                } else {
                    state.value = state.value.copy(
                        loading = false, joined = false,
                        error = "Live SOS is unavailable. Check your connection and retry."
                    )
                }
            }
        }
    }

    private fun handleSessionEnd(incidentId: String) {
        media.disconnect()
        chatJob?.cancel()
        SosNotifications.clear(applicationContext, incidentId)
        state.value = state.value.copy(ended = true, joined = false, loading = false, error = null, chatConnected = false)
    }

    private fun connectChat(id: String) {
        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            while (true) {
                try {
                    chatRepository.connect(id, state.value.chatMessages.lastOrNull()?.id).collect { frame ->
                        when (frame.type) {
                            "denied" -> {
                                state.value = state.value.copy(
                                    chatStatus = "Chat unavailable.",
                                    chatDenied = true,
                                    chatReadOnly = true,
                                    chatConnected = false
                                )
                                return@collect
                            }
                            "history", "messages" -> {
                                val newMessages = mergeChatMessages(state.value.chatMessages, frame.messages.orEmpty(), id)
                                state.value = state.value.copy(
                                    chatConnected = true,
                                    chatReadOnly = frame.readOnly,
                                    chatStatus = if (frame.readOnly) "Incident ended · Read-only" else "Connected",
                                    chatMessages = newMessages,
                                    hasOlderMessages = if (frame.type == "history") frame.messages.orEmpty().size == 100 else state.value.hasOlderMessages
                                )
                            }
                            "sent" -> {
                                state.value = state.value.copy(isSending = false, chatError = null, chatDraft = "")
                            }
                            "error" -> {
                                state.value = state.value.copy(isSending = false, chatError = frame.detail)
                                if (frame.readOnly) state.value = state.value.copy(chatReadOnly = true)
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    state.value = state.value.copy(chatConnected = false, chatStatus = "Reconnecting chat...")
                }
                if (state.value.chatDenied) break
                delay(3000)
            }
        }
    }

    fun setDraft(text: String) {
        if (text.length <= 2000) {
            state.value = state.value.copy(chatDraft = text)
        }
    }

    fun sendMessage() {
        val text = state.value.chatDraft
        if (text.isBlank() || !state.value.chatConnected) return
        state.value = state.value.copy(isSending = true)
        val success = chatRepository.send(text)
        if (!success) {
            state.value = state.value.copy(isSending = false, chatError = "Failed to send. Reconnecting...")
        }
    }

    fun loadOlderMessages(incidentId: String) {
        if (state.value.olderMessagesLoading || !state.value.hasOlderMessages || state.value.chatMessages.isEmpty()) return
        state.value = state.value.copy(olderMessagesLoading = true)
        viewModelScope.launch {
            try {
                val page = chatRepository.older(incidentId, state.value.chatMessages.first().id)
                val merged = mergeChatMessages(state.value.chatMessages, page.messages, incidentId)
                state.value = state.value.copy(
                    chatMessages = merged,
                    hasOlderMessages = page.nextBefore != null,
                    olderMessagesLoading = false
                )
            } catch (e: Exception) {
                state.value = state.value.copy(olderMessagesLoading = false, chatError = "Could not load older messages.")
            }
        }
    }

    fun leave() {
        connection?.cancel()
        chatJob?.cancel()
        connection = null
        chatJob = null
        media.disconnect()
        state.value = LiveSafetyState()
        currentIncidentId = null
    }

    override fun onCleared() {
        leave()
        media.release()
    }
}
