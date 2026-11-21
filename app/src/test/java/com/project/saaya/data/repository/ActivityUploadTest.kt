package com.project.saaya.data.repository

import com.project.saaya.data.remote.ActivityCapture
import com.project.saaya.data.remote.ActivityEvidenceApi
import com.project.saaya.data.remote.ActivityGrant
import com.project.saaya.data.remote.ActivityItem
import java.io.IOException
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ActivityUploadTest {
    private val capture = ActivityCapture("request", "photo", "2026-11-22T12:00:00Z", fileSize = 32)

    private fun item(capture: ActivityCapture, verified: Boolean) = ActivityItem("id", capture.requestId,
        capture.kind, capture.capturedAt, capture.details, null, null, capture.fileSize,
        if (capture.kind == "note") null else "image/jpeg", null,
        if (verified) "COMPLETE" else "PENDING", if (verified && capture.kind != "note") capture.capturedAt else null)

    private fun api(expected: ActivityCapture, alreadyComplete: Boolean = false,
                    complete: suspend () -> ActivityItem): ActivityEvidenceApi {
        val unused = Proxy.newProxyInstance(ActivityEvidenceApi::class.java.classLoader,
            arrayOf(ActivityEvidenceApi::class.java)) { _, _, _ -> error("Unexpected API operation") } as ActivityEvidenceApi
        return object : ActivityEvidenceApi by unused {
            override suspend fun reserve(capture: ActivityCapture): ActivityGrant {
                assertEquals(expected, capture)
                return ActivityGrant("id", alreadyComplete, "https://fixture.invalid", emptyMap(), item(capture, alreadyComplete))
            }
            override suspend fun complete(id: String): ActivityItem = complete()
        }
    }

    private fun absent() = HttpException(Response.error<Unit>(409, "".toResponseBody()))

    @Test fun failedPutRetainsOriginalAndRetryConfirmsBeforeCleanup() = runBlocking {
        var online = false
        var complete = false
        var deleted = false
        var puts = 0
        val api = api(capture) { if (!complete) throw absent() else item(capture, true) }
        suspend fun sync() = synchronizeActivityCapture(capture, api, put = {
            if (!online) throw IOException("offline")
            puts++
            complete = true
            assertFalse(deleted)
        }, confirmed = { deleted = true })
        assertTrue(runCatching { sync() }.exceptionOrNull() is IOException)
        assertFalse(deleted)
        online = true
        sync()
        assertTrue(deleted)
        assertEquals(1, puts)
    }

    @Test fun lostConfirmationRetriesWithoutUploadingAnotherVersion() = runBlocking {
        var written = false
        var lost = true
        val api = api(capture) {
            if (!written) throw absent()
            if (lost) throw IOException("response lost")
            item(capture, true)
        }
        var retained = true
        val sync: suspend () -> Unit = {
            synchronizeActivityCapture(capture, api, put = { check(!written); written = true }, confirmed = { retained = false })
        }
        assertTrue(runCatching { sync() }.exceptionOrNull() is IOException)
        assertTrue(retained)
        lost = false
        sync()
        assertFalse(retained)
    }

    @Test fun mediaWithoutConfirmedStateIsRetainedAndNotesSkipB2() = runBlocking {
        val unverified = api(capture) { item(capture, false) }
        val failure = runCatching { synchronizeActivityCapture(capture, unverified,
            put = { fail("Unexpected PUT") }, confirmed = { fail("Unconfirmed cleanup") }) }
        assertTrue(failure.isFailure)
        val note = capture.copy(kind = "note", details = "Only text", fileSize = 0)
        var synced = false
        synchronizeActivityCapture(note, api(note, alreadyComplete = true) { error("Unexpected complete call") },
            put = { fail("Notes must not use B2") }, confirmed = { synced = true })
        assertTrue(synced)
    }
}
