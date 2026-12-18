package com.pdfutil.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.pdfutil.android.data.local.TokenDataStore
import com.pdfutil.android.ui.navigation.AppNavigation
import com.pdfutil.android.ui.navigation.Screen
import com.pdfutil.android.ui.theme.PdfUtilityTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tokenDataStore: TokenDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PdfUtilityTheme {
                val isLoggedIn by tokenDataStore.isLoggedInFlow.collectAsState(initial = false)
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigation(
                        startDestination = if (isLoggedIn) Screen.Dashboard.route else Screen.Login.route
                    )
                }
            }
        }
    }
}
