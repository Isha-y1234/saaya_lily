package com.project.saaya.data.repository

import com.google.gson.Gson
import com.project.saaya.data.remote.ActivityAnalysis
import com.project.saaya.data.remote.ActivityCapture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalActivityJournalTest {
    private val gson = Gson()
    private val note = ActivityCapture("test-id", "note", "2026-11-22T12:00:00Z", "A local note", 12.0, 34.0)

    @Test fun earlierJournalRemainsVisibleWithoutSync() {
        val restored = decodeActivityJournal(gson.toJson(note), gson)
        assertTrue(restored.queued)
        assertEquals(note.details, restored.item().details)
        assertEquals(note.requestId, restored.item().id)
    }

    @Test fun savedMetadataAndAnalysisRetryStateReopenTogether() {
        val entry = ActivityEvidenceRepository.Entry(note, true,
            ActivityAnalysis("PAUSED", emptyList(), emptyList(), "Offline", null))
        val restored = decodeActivityJournal(gson.toJson(entry), gson)
        assertEquals(entry, restored)
        assertEquals("Offline", restored.item().analysis?.reason)
    }
}
