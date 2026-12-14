package com.autoquizdz.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.autoquizdz.app.ui.AutoQuizAppRoot
import com.autoquizdz.app.ui.theme.AutoQuizTheme
import com.autoquizdz.app.viewmodel.AutoQuizViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AutoQuizViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Keep native splash visible briefly until DataStore loads theme & onboarding flags
        splashScreen.setKeepOnScreenCondition {
            !viewModel.settingsState.value.isLoaded
        }

        // Request UMP privacy consent where required, then initialize Google Mobile Ads SDK
        (application as? AutoQuizApplication)?.adManager?.gatherConsentAndInitialize(this)

        setContent {
            val settings by viewModel.settingsState.collectAsState()
            AutoQuizTheme(
                themeMode = settings.themeMode,
                fontScaleMode = settings.fontScaleMode,
            ) {
                AutoQuizAppRoot(viewModel = viewModel)
            }
        }
    }
}
