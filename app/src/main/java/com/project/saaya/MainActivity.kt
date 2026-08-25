package com.project.saaya

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.project.saaya.navigation.SaayaNavHost
import com.project.saaya.ui.theme.SaayaTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            SaayaTheme {
                SaayaNavHost()
            }
        }
    }
}
