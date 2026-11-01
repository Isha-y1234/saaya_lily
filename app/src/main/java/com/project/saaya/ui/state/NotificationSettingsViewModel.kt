package com.project.saaya.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.saaya.data.model.TrustedContact
import com.project.saaya.data.remote.NotificationApiService
import com.project.saaya.data.remote.NotificationLinkRequest
import com.project.saaya.data.repository.TrustedCircleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import retrofit2.Response

data class NotificationSettingsState(val loading: Boolean = false, val code: String = "",
    val contacts: List<TrustedContact> = emptyList(), val linkedIds: List<String> = emptyList(), val error: String? = null)

class NotificationSettingsViewModel(private val api: NotificationApiService,
                                    private val contacts: TrustedCircleRepository) : ViewModel() {
    private val state = MutableStateFlow(NotificationSettingsState())
    val uiState = state.asStateFlow()
    fun load() = perform {
        val code = api.getCode().bodyOrThrow().recipientCode
        // A contacts/list failure must not hide a successfully loaded recipient code.
        state.value = state.value.copy(code = code)
        val contacts = contacts.loadContacts()
        val links = api.getLinks().bodyOrThrow().contactIds
        state.value = state.value.copy(code = code, contacts = contacts, linkedIds = links)
    }
    fun link(contactId: String, code: String) = perform {
        api.link(NotificationLinkRequest(contactId, code.trim())).requireSuccess()
        state.value = state.value.copy(linkedIds = api.getLinks().bodyOrThrow().contactIds)
    }
    fun unlink(contactId: String) = perform {
        api.unlink(contactId).requireSuccess()
        state.value = state.value.copy(linkedIds = api.getLinks().bodyOrThrow().contactIds)
    }
    private fun perform(block: suspend () -> Unit) {
        if (state.value.loading) return
        state.value = state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try { block() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { state.value = state.value.copy(error = "Could not update notification links. Check the code and connection, then retry.") }
            finally { state.value = state.value.copy(loading = false) }
        }
    }
    private fun Response<*>.requireSuccess() { if (!isSuccessful) throw HttpException(this) }
    private fun <T> Response<T>.bodyOrThrow(): T { requireSuccess(); return body() ?: error("Missing response") }
    class Factory(private val api: NotificationApiService, private val contacts: TrustedCircleRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass == NotificationSettingsViewModel::class.java)
            @Suppress("UNCHECKED_CAST") return NotificationSettingsViewModel(api, contacts) as T
        }
    }
}
