package com.project.saaya.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class ActivityCapture(
    val requestId: String,
    val kind: String,
    val capturedAt: String,
    val details: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val fileSize: Long = 0
)

data class ActivityItem(
    val id: String,
    val requestId: String,
    val kind: String,
    val capturedAt: String,
    val details: String,
    val latitude: Double?,
    val longitude: Double?,
    val fileSize: Long,
    val mediaType: String?,
    val analysis: ActivityAnalysis?,
    val state: String? = null,
    val uploadedAt: String? = null
)

data class ActivityAnalysis(
    val state: String,
    val assetIds: List<String>,
    val stages: List<ActivityStage>,
    val reason: String?,
    val report: ActivityReport?,
    val attempt: Int = 0
)

data class ActivityStage(
    val kind: String,
    val status: String,
    val reason: String?,
    val offsetMs: Long?,
    val sourceTimestamp: String?,
    val result: ActivityStageResult?
)
data class ActivityStageResult(
    val observations: List<String>?,
    val uncertainties: List<String>?,
    val text: String?,
    val words: List<ActivityWord>?,
    val timestampDisclosure: String?
)
data class ActivityWord(val word: String, val start: Double, val end: Double)
data class ActivityReport(
    val observations: List<String>,
    val interpretations: List<String>,
    val uncertainties: List<String>,
    val provider: String? = null
)

data class ActivityPage(val items: List<ActivityItem>, val nextBefore: String?)
data class ActivityGrant(
    val evidenceId: String,
    val complete: Boolean,
    val uploadUrl: String?,
    val headers: Map<String, String>?,
    val item: ActivityItem
) {
    override fun toString() = "ActivityGrant(complete=$complete)"
}

data class ActivityAsset(val kind: String, val fileSize: Long, val offsetMs: Long, val sha256: String, val consent: Boolean = true)
data class ActivityRun(val assetIds: List<String>, val consent: Boolean = true, val retry: Boolean = false)
data class ActivityConfig(val audioEnabled: Boolean)

interface ActivityEvidenceApi {
    @GET("activity/evidence")
    suspend fun list(@Query("before") before: String? = null): ActivityPage

    @POST("activity/evidence")
    suspend fun reserve(@Body capture: ActivityCapture): ActivityGrant

    @POST("activity/evidence/{id}/complete")
    suspend fun complete(@Path("id") id: String): ActivityItem

    @POST("activity/evidence/{id}/download")
    suspend fun download(@Path("id") id: String): EvidenceDownload

    @POST("activity/evidence/{id}/archive")
    suspend fun archive(@Path("id") id: String): Map<String, Boolean>

    @GET("activity/evidence/analysis-config")
    suspend fun config(): ActivityConfig

    @POST("activity/evidence/{id}/assets")
    suspend fun asset(@Path("id") id: String, @Body asset: ActivityAsset): AnalysisGrant

    @POST("activity/evidence/{id}/assets/{asset}/complete")
    suspend fun completeAsset(@Path("id") id: String, @Path("asset") asset: String): AnalysisGrant

    @POST("activity/evidence/{id}/analysis")
    suspend fun analyze(@Path("id") id: String, @Body run: ActivityRun): ActivityItem
}
