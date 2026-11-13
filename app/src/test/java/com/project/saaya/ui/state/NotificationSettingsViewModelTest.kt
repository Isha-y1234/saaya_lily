package com.project.saaya.ui.state

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.project.saaya.data.model.Incident
import com.project.saaya.data.remote.*
import com.project.saaya.data.repository.FastApiTrustedContactJsonMapper
import com.project.saaya.data.repository.TrustedCircleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val api = NotificationApi()
    private val contacts = ContactsApi()
    private lateinit var model: NotificationSettingsViewModel

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        model = NotificationSettingsViewModel(api,
            TrustedCircleRepository(contacts, FastApiTrustedContactJsonMapper, "signed-in-owner"))
    }
    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun loadsRecipientCodeAndOnlyOwnedContactsThenLinksAndUnlinks() = runTest(dispatcher) {
        model.load()
        advanceUntilIdle()
        assertEquals("signed-in-owner", contacts.requestedOwner)
        assertEquals("r".repeat(32), model.uiState.value.code)
        assertEquals("contact-id", model.uiState.value.contacts.single().id)
        model.link("contact-id", "  " + "r".repeat(32) + "  ")
        advanceUntilIdle()
        assertEquals(NotificationLinkRequest("contact-id", "r".repeat(32)), api.lastLink)
        assertEquals(listOf("contact-id"), model.uiState.value.linkedIds)
        model.unlink("contact-id")
        advanceUntilIdle()
        assertTrue(model.uiState.value.linkedIds.isEmpty())
        assertNull(model.uiState.value.error)
    }

    @Test fun recipientCodeRemainsVisibleWhenContactsFailAndRetryRecovers() = runTest(dispatcher) {
        contacts.fail = true
        model.load()
        advanceUntilIdle()
        assertEquals("r".repeat(32), model.uiState.value.code)
        assertNotNull(model.uiState.value.error)
        assertFalse(model.uiState.value.loading)
        contacts.fail = false
        model.load()
        advanceUntilIdle()
        assertEquals(1, model.uiState.value.contacts.size)
        assertNull(model.uiState.value.error)
    }

    @Test fun rejectedLinkDoesNotDisplaySuccessAndCanBeRetried() = runTest(dispatcher) {
        api.fail = true
        model.link("contact-id", "r".repeat(32))
        advanceUntilIdle()
        assertTrue(model.uiState.value.linkedIds.isEmpty())
        assertNotNull(model.uiState.value.error)
        api.fail = false
        model.link("contact-id", "r".repeat(32))
        advanceUntilIdle()
        assertEquals(listOf("contact-id"), model.uiState.value.linkedIds)
        assertNull(model.uiState.value.error)
    }

    private class NotificationApi : NotificationApiService {
        var linked = emptyList<String>()
        var fail = false
        var lastLink: NotificationLinkRequest? = null
        override suspend fun getCode() = Response.success(RecipientCodeResponse("r".repeat(32)))
        override suspend fun getLinks() = Response.success(NotificationLinksResponse(linked))
        override suspend fun link(body: NotificationLinkRequest): Response<Unit> {
            if (fail) return Response.error(400, "Invalid code".toResponseBody())
            lastLink = body
            linked = listOf(body.contactId)
            return Response.success(Unit)
        }
        override suspend fun unlink(contactId: String): Response<Unit> {
            linked = linked.filterNot { it == contactId }
            return Response.success<Unit>(204, null)
        }
        override suspend fun getAlert(incidentId: String): Response<Incident> = error("Not used")
    }
    private class ContactsApi : SaayaApiService {
        override suspend fun createInvitationContact(payload: JsonElement): Response<JsonElement> = error("Unused creation API")

        override suspend fun sendInvitation(contactId: String, body: ContactInvitationRequest): Response<ContactInvitationResponse> =
            error("Unused invitation API")
        override suspend fun getIncomingInvitations(): Response<IncomingInvitationsResponse> = error("Unused invitation API")
        override suspend fun acceptInvitation(contactId: String, body: ContactInvitationDecisionRequest): Response<ContactInvitationResponse> =
            error("Unused invitation API")
        override suspend fun rejectInvitation(contactId: String, body: ContactInvitationDecisionRequest): Response<ContactInvitationResponse> =
            error("Unused invitation API")

        var fail = false
        var requestedOwner: String? = null
        override suspend fun getContacts(ownerId: String): Response<JsonElement> {
            requestedOwner = ownerId
            if (fail) return Response.error(503, "Unavailable".toResponseBody())
            return Response.success(JsonParser.parseString(
                """{"contacts":[{"_id":"contact-id","name":"Friend","relation":"Friend","phone":"123","initials":"F"}]}"""))
        }
        override suspend fun addContact(payload: JsonElement): Response<Unit> = error("Not used")
        override suspend fun deleteContact(id: String): Response<Unit> = error("Not used")
    }
}
