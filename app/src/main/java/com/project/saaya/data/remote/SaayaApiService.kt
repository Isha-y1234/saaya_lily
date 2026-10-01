package com.project.saaya.data.remote

import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Trusted Circle endpoints; mutation response bodies are ignored before reloading. */
interface SaayaApiService {
    @GET("contacts")
    suspend fun getContacts(@Query("ownerId") ownerId: String): Response<JsonElement>

    // Ignore the mutation response body; reload contacts after a successful write.
    @POST("contacts")
    suspend fun addContact(@Body payload: JsonElement): Response<Unit>

    @DELETE("contacts/{id}")
    suspend fun deleteContact(@Path("id") id: String): Response<Unit>
}
