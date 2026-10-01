package com.project.saaya.ui.state

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.project.saaya.data.model.TrustedContact
import com.project.saaya.data.remote.SaayaApiService
import com.project.saaya.data.repository.FastApiTrustedContactJsonMapper
import com.project.saaya.data.repository.TrustedCircleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class TrustedCircleViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val api = FakeApi()
    private lateinit var viewModel: TrustedCircleViewModel

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        viewModel = TrustedCircleViewModel(
            TrustedCircleRepository(api, FastApiTrustedContactJsonMapper, "test-user-001")
        )
    }

    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun loadsAndRefreshesAfterAddAndDeleteWithSameOwner() = runTest(dispatcher) {
        viewModel.loadContacts()
        assertTrue(viewModel.uiState.value.isLoading)
        advanceUntilIdle()
        val contact = viewModel.uiState.value.contacts.single()
        var saved = false
        viewModel.addContact(contact) { saved = true }
        advanceUntilIdle()
        assertTrue(saved)
        viewModel.deleteContact(contact.id)
        advanceUntilIdle()
        assertEquals(listOf("GET:test-user-001", "POST:test-user-001", "GET:test-user-001", "DELETE:backend-id", "GET:test-user-001"), api.calls)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(null, viewModel.uiState.value.error)
    }

    @Test fun failedWritePreservesContactsAndDoesNotCloseDialogOrRefresh() = runTest(dispatcher) {
        viewModel.loadContacts()
        advanceUntilIdle()
        val previous = viewModel.uiState.value.contacts
        api.failWrite = true
        var saved = false
        viewModel.addContact(previous.single()) { saved = true }
        advanceUntilIdle()
        assertFalse(saved)
        assertEquals(previous, viewModel.uiState.value.contacts)
        assertEquals(2, api.calls.size)
        assertTrue(viewModel.uiState.value.error != null)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test fun completedWriteWithFailedRefreshReportsSyncErrorAndCanRefreshAgain() = runTest(dispatcher) {
        api.failLoad = true
        var saved = false
        viewModel.addContact(TrustedContact("Mum", "Family", "123", "M")) { saved = true }
        advanceUntilIdle()
        assertTrue(saved)
        assertTrue(viewModel.uiState.value.error!!.contains("Change completed"))
        assertFalse(viewModel.uiState.value.isLoading)
        api.failLoad = false
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.contacts.size)
        assertEquals(null, viewModel.uiState.value.error)
    }

    private class FakeApi : SaayaApiService {
        val calls = mutableListOf<String>()
        var failWrite = false
        var failLoad = false
        override suspend fun getContacts(ownerId: String): Response<JsonElement> {
            calls.add("GET:$ownerId")
            if (failLoad) return Response.error(503, "Unavailable".toResponseBody())
            return Response.success(JsonParser.parseString(
                """{"contacts":[{"_id":"backend-id","name":"Mum","relation":"Family","phone":"123","initials":"M"}]}"""
            ))
        }
        override suspend fun addContact(payload: JsonElement): Response<Unit> {
            calls.add("POST:${payload.asJsonObject["ownerId"].asString}")
            if (failWrite) return Response.error(422, "Invalid contact".toResponseBody())
            return Response.success(Unit)
        }
        override suspend fun deleteContact(id: String): Response<Unit> {
            calls.add("DELETE:$id")
            return Response.success<Unit>(204, null)
        }
    }
}
