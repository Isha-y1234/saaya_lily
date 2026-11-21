package com.project.saaya.data.repository

import android.content.Context
import androidx.core.util.AtomicFile
import com.google.gson.Gson
import com.project.saaya.data.remote.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import java.security.MessageDigest

internal fun activityExtension(kind: String): String = when (kind) {
    "photo" -> "jpg"
    "video" -> "mp4"
    "audio" -> "wav"
    else -> error("Unsupported media")
}

internal class ActivityEvidenceRepository(context: Context, owner: String, val api: ActivityEvidenceApi) {
    private val local = File(context.noBackupFilesDir, "activity/$owner").apply { mkdirs() }
    private val cache = File(context.cacheDir, "activity-view/$owner").apply { mkdirs() }
    private val gson = Gson()
    private val transfer = EvidenceTransfer()

    fun media(id: String, kind: String) = File(local, "$id.${activityExtension(kind)}")
    private fun journal(id: String) = AtomicFile(File(local, "$id.json"))
    private fun attempt(id: String) = File(local, "$id.upload")
    fun canEdit(id: String) = !attempt(id).exists()

    suspend fun pending(): List<ActivityCapture> = withContext(Dispatchers.IO) {
        local.listFiles().orEmpty().filter { it.extension == "json" }.mapNotNull { file ->
            runCatching { gson.fromJson(journal(file.nameWithoutExtension).readFully().decodeToString(), ActivityCapture::class.java) }.getOrNull()
        }.sortedByDescending { it.capturedAt }
    }

    suspend fun save(capture: ActivityCapture) = withContext(Dispatchers.IO) {
        val target = journal(capture.requestId)
        val stream = target.startWrite()
        try {
            stream.write(gson.toJson(capture).encodeToByteArray())
            target.finishWrite(stream)
        } catch (error: Exception) {
            target.failWrite(stream)
            throw error
        }
    }

    suspend fun discard(capture: ActivityCapture) = withContext(Dispatchers.IO) {
        journal(capture.requestId).delete()
        attempt(capture.requestId).delete()
        if (capture.kind != "note") media(capture.requestId, capture.kind).delete()
    }

    suspend fun upload(capture: ActivityCapture, progress: (Float) -> Unit): ActivityItem {
        withContext(Dispatchers.IO) {
            val marker = attempt(capture.requestId)
            check(marker.exists() || marker.createNewFile())
        }
        val grant = api.reserve(capture)
        val saved = if (grant.complete) grant.item else {
            val existing = try {
                api.complete(grant.evidenceId)
            } catch (error: HttpException) {
                if (error.code() != 409) throw error
                null
            }
            existing ?: run {
                val file = media(capture.requestId, capture.kind)
                val mime = requireNotNull(grant.item.mediaType)
                withContext(Dispatchers.IO) {
                    check(file.length() == capture.fileSize)
                    transfer.put(requireNotNull(grant.uploadUrl), requireNotNull(grant.headers), file, mime, progress)
                }
                api.complete(grant.evidenceId)
            }
        }
        check(saved.id == grant.evidenceId && saved.requestId == capture.requestId &&
            saved.kind == capture.kind && saved.fileSize == capture.fileSize)
        discard(capture)
        return saved
    }

    suspend fun preview(item: ActivityItem): File = withContext(Dispatchers.IO) {
        val grant = api.download(item.id)
        val target = File(cache, "${item.id}.${activityExtension(item.kind)}")
        if (!target.exists() || target.length() != item.fileSize) {
            transfer.download(grant.downloadUrl, target, item.fileSize)
            check(target.length() == item.fileSize)
        }
        target
    }

    suspend fun clearPreview(item: ActivityItem) = withContext(Dispatchers.IO) {
        if (item.kind != "note") File(cache, "${item.id}.${activityExtension(item.kind)}").delete()
    }

    suspend fun prepare(item: ActivityItem): List<String> {
        if (item.kind == "note") return emptyList()
        val audio = api.config().audioEnabled
        if (item.kind == "audio" && !audio) error("Audio transcription is awaiting Cloudflare WAV verification.")
        val original = preview(item)
        val directory = withContext(Dispatchers.IO) {
            File(cache, "derived-${item.id}").apply { mkdirs() }
        }
        try {
            val assets = withContext(Dispatchers.IO) {
                if (item.kind == "audio") listOf(DerivedAsset(original, "audio", 0))
                else AnalysisPreprocessor().prepare(original, directory, 3, audio)
            }
            return assets.map { asset ->
                val hash = withContext(Dispatchers.IO) {
                    MessageDigest.getInstance("SHA-256").digest(asset.file.readBytes()).joinToString("") { "%02x".format(it) }
                }
                val grant = api.asset(item.id, ActivityAsset(asset.kind, asset.file.length(), asset.offsetMs, hash))
                if (!grant.complete) {
                    withContext(Dispatchers.IO) {
                        transfer.put(requireNotNull(grant.uploadUrl), requireNotNull(grant.headers), asset.file,
                            if (asset.kind == "frame") "image/jpeg" else "audio/wav") { }
                    }
                    api.completeAsset(item.id, grant.assetId)
                }
                grant.assetId
            }
        } finally {
            withContext(Dispatchers.IO + kotlinx.coroutines.NonCancellable) { directory.deleteRecursively() }
        }
    }
}
