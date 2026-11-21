package com.project.saaya.data.repository

import android.content.Context
import androidx.work.*
import com.project.saaya.data.auth.SessionManager
import com.project.saaya.data.local.AuthSessionStore
import com.project.saaya.data.local.EncryptedAuthSessionStore
import com.project.saaya.data.model.AuthSession
import com.project.saaya.data.remote.ActivityEvidenceApi
import com.project.saaya.data.remote.TrustedCircleDependencies
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

internal object ActivityUploadWork {
    fun ownerTag(owner: String) = "activity-upload:$owner"
    fun captureTag(id: String) = "activity-capture:$id"

    fun enqueue(context: Context, owner: String, id: String) {
        val request = OneTimeWorkRequestBuilder<ActivityUploadWorker>()
            .setInputData(workDataOf("owner" to owner, "capture" to id))
            .addTag(ownerTag(owner))
            .addTag(captureTag(id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("${ownerTag(owner)}:$id", ExistingWorkPolicy.KEEP, request)
    }

    suspend fun recover(context: Context, owner: String, api: ActivityEvidenceApi) {
        val repository = ActivityEvidenceRepository(context, owner, api)
        repository.pending().filter { it.queued }.forEach { enqueue(context, owner, it.capture.requestId) }
    }
}

class ActivityUploadWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val owner = inputData.getString("owner") ?: return@withContext Result.failure()
        val id = inputData.getString("capture") ?: return@withContext Result.failure()
        if (!owner.matches(Regex("[a-fA-F0-9]{24}")) || runCatching { UUID.fromString(id).toString() }.getOrNull() != id)
            return@withContext Result.failure()
        val store = EncryptedAuthSessionStore(applicationContext)
        val session = store.read()?.takeIf { it.user.id == owner && it.expiresAt > System.currentTimeMillis() / 1000 }
            ?: return@withContext Result.retry()
        // Snapshot the owner session. A stale worker must neither use nor invalidate a newer login.
        val sessions = SessionManager(object : AuthSessionStore {
            override fun read(): AuthSession? = session
            override fun write(session: AuthSession) = Unit
            override fun clear() = Unit
        }).apply { activate(session) }
        val api = TrustedCircleDependencies.createRetrofit(sessions).create(ActivityEvidenceApi::class.java)
        val repository = ActivityEvidenceRepository(applicationContext, owner, api)
        val capture = repository.queuedCapture(id) ?: return@withContext Result.success()
        try {
            repository.upload(capture) { }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: HttpException) {
            if (error.code() in setOf(400, 413, 422)) Result.failure() else Result.retry()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
