package com.project.saaya.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.saaya.data.model.TrustedContact
import com.project.saaya.data.repository.TrustedCircleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TrustedCircleUiState(
    val isLoading: Boolean = false,
    val contacts: List<TrustedContact> = emptyList(),
    val error: String? = null
)

/** Screen loads explicitly; the injected repository supplies the same owner for every request. */
class TrustedCircleViewModel(
    private val repository: TrustedCircleRepository
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(TrustedCircleUiState())
    val uiState: StateFlow<TrustedCircleUiState> = mutableUiState.asStateFlow()

    fun loadContacts() = refresh()

    fun refresh() = performOperation("Could not load contacts") {
        repository.loadContacts()
    }

    fun addContact(contact: TrustedContact, onSaved: () -> Unit = {}) = performOperation("Could not add contact") {
        repository.addContact(contact)
        onSaved()
        reloadAfterWrite()
    }

    fun deleteContact(id: String, onDeleted: () -> Unit = {}) = performOperation("Could not delete contact") {
        repository.deleteContact(id)
        onDeleted()
        reloadAfterWrite()
    }

    private suspend fun reloadAfterWrite(): List<TrustedContact> = try {
        repository.loadContacts()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        // Distinguish a completed mutation from a failed refresh to avoid duplicate retries.
        throw IllegalStateException("Change completed, but refresh failed. Refresh contacts to sync.", failure)
    }

    private fun performOperation(
        fallbackError: String,
        operation: suspend () -> List<TrustedContact>
    ) {
        // Serialize UI operations so a stale load cannot overwrite a later mutation.
        if (mutableUiState.value.isLoading) return
        mutableUiState.value = mutableUiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val contacts = operation()
                mutableUiState.value = mutableUiState.value.copy(contacts = contacts.toList())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableUiState.value = mutableUiState.value.copy(
                    error = failure.message ?: fallbackError
                )
            } finally {
                mutableUiState.value = mutableUiState.value.copy(isLoading = false)
            }
        }
    }

    /** Manual DI entry point for future screen integration. */
    class Factory(private val repository: TrustedCircleRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass == TrustedCircleViewModel::class.java) { "Unsupported ViewModel" }
            @Suppress("UNCHECKED_CAST")
            return TrustedCircleViewModel(repository) as T
        }
    }
}
