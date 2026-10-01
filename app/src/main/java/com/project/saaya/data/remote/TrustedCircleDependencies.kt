package com.project.saaya.data.remote

import com.project.saaya.data.repository.FastApiTrustedContactJsonMapper
import com.project.saaya.data.repository.TrustedCircleRepository
import com.project.saaya.ui.state.TrustedCircleViewModel
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Manual DI for the local emulator milestone. No authentication is implemented. */
object TrustedCircleDependencies {
    private const val EMULATOR_BASE_URL = "http://10.0.2.2:8000/"

    // TEMPORARY: replace this injected owner ID with the authenticated user ID later.
    private const val TEMPORARY_LOCAL_OWNER_ID = "test-user-001"

    private val repository by lazy {
        val api = Retrofit.Builder()
            .baseUrl(EMULATOR_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SaayaApiService::class.java)
        TrustedCircleRepository(api, FastApiTrustedContactJsonMapper, TEMPORARY_LOCAL_OWNER_ID)
    }

    val viewModelFactory by lazy { TrustedCircleViewModel.Factory(repository) }
}
