package com.project.saaya

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.project.saaya.data.local.UserPreferencesRepository
import com.project.saaya.navigation.SaayaNavHost
import com.project.saaya.ui.theme.SaayaTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.project.saaya.ui.state.AuthViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            SaayaTheme {
                val repository = remember {
                    UserPreferencesRepository(
                        applicationContext
                    )
                }

                SaayaNavHost(
                    repository = repository,
                    authViewModel = viewModel(factory = AuthViewModel.Factory(applicationContext, repository))
                )
            }
        }
    }
}
