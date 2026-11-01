package com.project.saaya.data.remote

import com.project.saaya.data.model.Incident
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class RecipientCodeResponse(val recipientCode: String)
data class NotificationLinksResponse(val contactIds: List<String>)
data class NotificationLinkRequest(val contactId: String, val recipientCode: String)

interface NotificationApiService {
    @GET("notification-links/code") suspend fun getCode(): Response<RecipientCodeResponse>
    @GET("notification-links") suspend fun getLinks(): Response<NotificationLinksResponse>
    @POST("notification-links") suspend fun link(@Body body: NotificationLinkRequest): Response<Unit>
    @DELETE("notification-links/{contactId}") suspend fun unlink(@Path("contactId") contactId: String): Response<Unit>
    @GET("incident-alerts/{id}") suspend fun getAlert(@Path("id") incidentId: String): Response<Incident>
}
