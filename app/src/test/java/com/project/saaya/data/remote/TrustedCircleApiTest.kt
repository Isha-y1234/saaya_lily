package com.project.saaya.data.remote

import com.google.gson.JsonParser
import com.project.saaya.data.model.TrustedContact
import com.project.saaya.data.repository.FastApiTrustedContactJsonMapper
import com.project.saaya.data.repository.TrustedCircleRepository
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TrustedCircleApiTest {
    @Test
    fun retrofitUsesOwnerQueryAndExactPostFieldsAndBackendIdForDelete() = runBlocking {
        val requests = mutableListOf<Request>()
        val bodies = mutableListOf<String>()
        val id = "507f1f77bcf86cd799439011"
        val json = """{"contacts":[{"_id":"$id","ownerId":"test-user-001","name":"Mum","relation":"Family","phone":"+919876543210","initials":"M","createdAt":"2026-10-02T00:00:00Z"}]}"""
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            requests.add(request)
            val buffer = Buffer()
            request.body?.writeTo(buffer)
            bodies.add(buffer.readUtf8())
            val code = when (request.method) { "POST" -> 201; "DELETE" -> 204; else -> 200 }
            okhttp3.Response.Builder()
                .request(request).protocol(Protocol.HTTP_1_1).code(code).message("OK")
                .body((if (request.method == "GET") json else "").toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        val api = Retrofit.Builder().baseUrl("http://10.0.2.2:8000/")
            .client(client).addConverterFactory(GsonConverterFactory.create())
            .build().create(SaayaApiService::class.java)
        val repository = TrustedCircleRepository(api, FastApiTrustedContactJsonMapper, "test-user-001")
        val contact = repository.loadContacts().single()
        assertEquals(id, contact.id)
        assertEquals("Mum", contact.name)
        repository.addContact(contact)
        repository.deleteContact(contact.id)
        assertEquals("/contacts", requests[0].url.encodedPath)
        assertEquals("test-user-001", requests[0].url.queryParameter("ownerId"))
        val post = JsonParser.parseString(bodies[1]).asJsonObject
        assertEquals(setOf("ownerId", "name", "relation", "phone", "initials"), post.keySet())
        assertEquals("test-user-001", post["ownerId"].asString)
        assertFalse(post.has("_id"))
        assertEquals("/contacts/$id", requests[2].url.encodedPath)
        assertEquals("DELETE", requests[2].method)
    }

    @Test
    fun missingEnvelopeAndMissingBackendIdAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            FastApiTrustedContactJsonMapper.decodeContacts(JsonParser.parseString("{}"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            FastApiTrustedContactJsonMapper.decodeContacts(JsonParser.parseString(
                """{"contacts":[{"name":"Mum","relation":"Family","phone":"123","initials":"M"}]}"""
            ))
        }
        assertEquals(emptyList<TrustedContact>(), FastApiTrustedContactJsonMapper.decodeContacts(
            JsonParser.parseString("""{"contacts":[]} """)
        ))
    }
}
