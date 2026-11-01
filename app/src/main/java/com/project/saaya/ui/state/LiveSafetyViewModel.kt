package com.project.saaya.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.saaya.data.repository.LiveSafetyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

interface SafetyMedia {
    suspend fun connect(url: String, token: String, publish: Boolean)
    fun disconnect()
    fun release()
}

data class LiveSafetyState(val loading: Boolean = false, val joined: Boolean = false,
    val role: String? = null, val ended: Boolean = false, val error: String? = null)

class LiveSafetyViewModel(private val repository: LiveSafetyRepository, val media: SafetyMedia) : ViewModel() {
    private val state = MutableStateFlow(LiveSafetyState())
    val uiState: StateFlow<LiveSafetyState> = state.asStateFlow()
    private var connection: Job? = null

    fun join(incidentId: String, publishingPermission: Boolean) {
        if (state.value.loading || state.value.joined) return
        connection?.cancel()
        state.value = LiveSafetyState(loading = true)
        connection = viewModelScope.launch {
            try {
                val status = repository.status(incidentId)
                if (!status.active) { state.value = LiveSafetyState(ended = true); return@launch }
                state.value = state.value.copy(role = status.role)
                if (status.role == "publisher" && !publishingPermission) {
                    state.value = state.value.copy(loading = false,
                        error = "Allow camera and microphone to share live safety video.")
                    return@launch
                }
                val credential = repository.join(incidentId)
                require(credential.role == status.role)
                media.connect(credential.url, credential.token, credential.role == "publisher")
                state.value = LiveSafetyState(joined = true, role = status.role)
                // Fail closed if authorization, incident state or the backend becomes unavailable.
                // LiveKit itself handles transient media reconnection while this session is valid.
                while (true) {
                    delay(5000)
                    val current = repository.status(incidentId)
                    if (!current.active) {
                        media.disconnect()
                        state.value = LiveSafetyState(role = status.role, ended = true)
                        return@launch
                    }
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) {
                media.disconnect()
                state.value = state.value.copy(loading = false, joined = false,
                    error = if (failure is HttpException && failure.code() in listOf(401, 403, 404, 409))
                        "This live session has ended or is no longer shared with your account."
                    else "Live safety is unavailable. Check your connection and retry. SOS and calling remain available.")
            }
        }
    }

    fun leave() {
        connection?.cancel()
        connection = null
        media.disconnect()
        state.value = state.value.copy(loading = false, joined = false)
    }

    override fun onCleared() { leave(); media.release() }
}
