package com.project.saaya.data.remote

import retrofit2.http.*

data class EvidenceUpload(val requestId: String, val mediaType: String, val fileSize: Long, val capturedAt: String)
data class EvidenceItem(val id: String, val incidentId: String, val ownerId: String, val mediaType: String,
                        val fileSize: Long, val uploadedAt: String?, val capturedAt: String?)
data class EvidenceAuthorization(val evidenceId: String, val complete: Boolean, val uploadUrl: String?,
                                 val headers: Map<String, String>?, val evidence: EvidenceItem?) {
    override fun toString() = "EvidenceAuthorization(evidenceId=$evidenceId, complete=$complete)"
}
data class EvidencePage(val evidence: List<EvidenceItem>, val canUpload: Boolean, val nextBefore: String?)
data class EvidenceDownload(val downloadUrl: String) {
    override fun toString() = "EvidenceDownload(redacted)"
}

interface EvidenceApiService {
    @POST("incidents/{id}/evidence/uploads")
    suspend fun authorize(@Path("id") id: String, @Body body: EvidenceUpload): EvidenceAuthorization
    @POST("incidents/{id}/evidence/{evidence}/complete")
    suspend fun complete(@Path("id") id: String, @Path("evidence") evidence: String): EvidenceItem
    @GET("incidents/{id}/evidence")
    suspend fun list(@Path("id") id: String, @Query("before") before: String? = null): EvidencePage
    @POST("incidents/{id}/evidence/{evidence}/download")
    suspend fun download(@Path("id") id: String, @Path("evidence") evidence: String): EvidenceDownload
}
