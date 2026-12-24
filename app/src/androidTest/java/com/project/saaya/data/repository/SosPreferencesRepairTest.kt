package com.project.saaya.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.project.saaya.data.local.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Uses a unique cache-backed test DataStore, never the user's profile, calls or network. */
@RunWith(AndroidJUnit4::class)
class SosPreferencesRepairTest {
    @Test fun savedCallingNumberSurvivesSameAccountBindingAndDoesNotCrossAccounts() = kotlinx.coroutines.runBlocking {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = java.io.File(target.cacheDir, "sos-preferences-test-${java.util.UUID.randomUUID()}").apply { mkdirs() }
        val isolated = object : android.content.ContextWrapper(target) {
            override fun getApplicationContext(): android.content.Context = this
            override fun getFilesDir(): java.io.File = directory
        }
        assertNotEquals(target.filesDir.canonicalPath, isolated.filesDir.canonicalPath)
        val repository = UserPreferencesRepository(isolated)
        repository.bindAuthenticatedUser("synthetic-owner", "Synthetic test")
        repository.updateSosContact("+12025550123")
        repository.bindAuthenticatedUser("synthetic-owner", "Synthetic test")
        assertEquals("+12025550123", repository.userProfile.first()!!.sosContactNumber)
        repository.bindAuthenticatedUser("different-synthetic-owner", "Other test")
        assertTrue(repository.userProfile.first()!!.sosContactNumber.isBlank())
        repository.clearUserData()
        Unit
    }
}
