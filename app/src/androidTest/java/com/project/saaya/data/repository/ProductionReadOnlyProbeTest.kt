package com.project.saaya.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.JsonParser
import com.project.saaya.data.auth.SessionManager
import com.project.saaya.data.local.EncryptedAuthSessionStore
import com.project.saaya.data.local.UserPreferencesRepository
import com.project.saaya.data.remote.TrustedCircleDependencies
import kotlinx.coroutines.flow.first
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Opt-in read-only device diagnosis: no sign-in, profile writes, SOS or notification calls. */
@RunWith(AndroidJUnit4::class)
class ProductionReadOnlyProbeTest {
    @Test fun inspectInstalledDestinationProfileAndAuthenticatedSettings() = kotlinx.coroutines.runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("saayaReadOnlyProbe") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = EncryptedAuthSessionStore(context)
        val session = store.read()
        // Leave current unset: explicit auth uses the existing genuine token; a probe 401 cannot clear it.
        val retrofit = TrustedCircleDependencies.createRetrofit(SessionManager(store))
        val profile = UserPreferencesRepository(context).userProfile.first()
        android.util.Log.i("SaayaProductionProbe", "origin=${retrofit.baseUrl()}; sessionPresent=${session != null}; sosContactConfigured=${!profile?.sosContactNumber.isNullOrBlank()}; onboardingComplete=${profile?.onboardingComplete}; ownerMatchesSession=${session != null && profile?.authenticatedUserId == session.user.id}")
        assertEquals("https://narikavach-backend.onrender.com/", retrofit.baseUrl().toString())
        requireNotNull(session) { "Normal production test-account sign-in is required" }
        for (path in listOf("users/me", "activity/evidence/analysis-config")) {
            val request = Request.Builder().url(requireNotNull(retrofit.baseUrl().resolve(path)))
                .header("Authorization", "Bearer ${session.token}").get().build()
            retrofit.callFactory().newCall(request).execute().use { response ->
                val data = if (path.endsWith("analysis-config") && response.isSuccessful)
                    JsonParser.parseString(response.body!!.string()).asJsonObject else null
                android.util.Log.i("SaayaProductionProbe", "GET /$path status=${response.code}; synthesisProvider=${data?.get("synthesisProvider")?.asString}; audioEnabled=${data?.get("audioEnabled")?.asBoolean}")
                assertEquals(200, response.code)
            }
        }
        Unit
    }
}
