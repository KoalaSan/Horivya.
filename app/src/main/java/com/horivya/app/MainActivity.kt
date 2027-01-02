package com.horivya.app

import android.content.Intent
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.horivya.app.ui.navigation.HorivyaAppRoot
import com.horivya.app.ui.onboarding.OnboardingScreen
import com.horivya.app.ui.common.savedAppLanguage
import com.horivya.app.ui.theme.HorivyaTheme

class MainActivity : ComponentActivity() {
    private var pendingLink by mutableStateOf<Uri?>(null)

    override fun attachBaseContext(newBase: Context) {
        val language = savedAppLanguage(newBase)
        if (language.isBlank()) {
            super.attachBaseContext(newBase)
        } else {
            val configuration = Configuration(newBase.resources.configuration)
            configuration.setLocales(android.os.LocaleList.forLanguageTags(language))
            super.attachBaseContext(newBase.createConfigurationContext(configuration))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        splash.setOnExitAnimationListener { provider ->
            // Animate only Android's real cold-start splash exit; never hold an already ready app.
            if (android.os.Build.VERSION.SDK_INT >= 26 && !android.animation.ValueAnimator.areAnimatorsEnabled()) provider.remove()
            else provider.view.animate().alpha(0f).setDuration(180L).withEndAction { provider.remove() }.start()
        }
        if (savedInstanceState == null) pendingLink = intent?.data
        val settingsFlow = (application as HorivyaApp).container.settings.settings
        setContent {
            val settings by settingsFlow.collectAsState(initial = null)
            val s = settings ?: return@setContent // first frame waits for preferences: no theme flash
            HorivyaTheme(s.themeMode, s.dynamicColor, s.amoledBlack, s.accent, s.customHue, s.customSaturation, s.contrast, s.textSize, s.densityMode) {
                if (s.onboardingDone) {
                    HorivyaAppRoot(pendingDeepLink = pendingLink, onDeepLinkHandled = { pendingLink = null })
                } else {
                    OnboardingScreen(s, onFinished = { pendingLink = null })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { pendingLink = it }
    }
}
