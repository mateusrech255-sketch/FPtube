package br.com.fpagency.fptube

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import br.com.fpagency.fptube.core.ui.theme.FPtubeTheme
import br.com.fpagency.fptube.data.SettingsManager
import br.com.fpagency.fptube.morphic.context.rememberSystemEnvironmentContext
import br.com.fpagency.fptube.ui.legal.LegalContent
import br.com.fpagency.fptube.ui.legal.LegalOnboardingScreen
import br.com.fpagency.fptube.ui.main.MainScreen
import br.com.fpagency.fptube.ui.morphic.player.MorphicPlaybackManager
import br.com.fpagency.fptube.ui.morphic.update.MorphicForceUpdateScreen
import br.com.fpagency.fptube.update.AppUpdateGateState
import br.com.fpagency.fptube.update.AppUpdateManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsManager: SettingsManager

    @Inject
    lateinit var playbackManager: MorphicPlaybackManager

    @Inject
    lateinit var appUpdateManager: AppUpdateManager

    private val initialRouteFlow = MutableStateFlow<String?>(null)

    companion object {
        val ALLOWED_START_ROUTES = setOf("search", "downloads", "settings")

        fun sanitizeInitialRoute(rawRoute: String?): String? {
            if (rawRoute.isNullOrBlank()) return null
            val candidate = rawRoute.trim().lowercase()
            return if (candidate in ALLOWED_START_ROUTES) candidate else null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (BuildConfig.DEBUG) android.util.Log.d("FPtube", "[MainActivity] ON_CREATE")
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        initialRouteFlow.value = sanitizeInitialRoute(intent?.getStringExtra("INITIAL_ROUTE"))

        lifecycleScope.launch {
            val storedLang = settingsManager.appLanguage.first()
            val currentLocales = AppCompatDelegate.getApplicationLocales()
            val currentTag = if (currentLocales.isEmpty) "System" else currentLocales.toLanguageTags()

            if (storedLang != "System" && storedLang.isNotEmpty() && currentTag != storedLang) {
                val appLocale = LocaleListCompat.forLanguageTags(storedLang)
                AppCompatDelegate.setApplicationLocales(appLocale)
            }
        }

        setContent {
            val themeMode by settingsManager.themeMode.collectAsStateWithLifecycle(initialValue = "Sistema")
            val highContrast by settingsManager.highContrastEnabled.collectAsStateWithLifecycle(initialValue = false)
            val morphicQuality by settingsManager.morphicQualityMode.collectAsStateWithLifecycle(initialValue = "Auto")
            val motionIntensity by settingsManager.morphicMotionIntensity.collectAsStateWithLifecycle(initialValue = "Padrão")
            val reduceMotion by settingsManager.reduceMotionEnabled.collectAsStateWithLifecycle(initialValue = false)
            val hapticsEnabled by settingsManager.hapticFeedbackEnabled.collectAsStateWithLifecycle(initialValue = true)
            val ambientEnabled by settingsManager.ambientLightingEnabled.collectAsStateWithLifecycle(initialValue = true)
            val seekIntervalSeconds by settingsManager.seekIntervalSeconds.collectAsStateWithLifecycle(initialValue = 10)
            val legalAcceptedVersion by settingsManager.legalAcceptedVersion.collectAsStateWithLifecycle(initialValue = null)
            val updateGateState by appUpdateManager.gateState.collectAsStateWithLifecycle()
            val pendingRoute by initialRouteFlow.collectAsStateWithLifecycle()
            val playbackSession by playbackManager.sessionState.collectAsStateWithLifecycle()

            LaunchedEffect(updateGateState) {
                if (updateGateState is AppUpdateGateState.UpdateRequired) {
                    playbackManager.stopAndClose()
                }
            }

            val envContext = rememberSystemEnvironmentContext(
                isPlaybackActive = playbackSession.isPlaying,
                ambientEnabled = ambientEnabled,
                hapticsEnabled = hapticsEnabled
            )
            val scope = rememberCoroutineScope()

            FPtubeTheme(
                themeMode = themeMode,
                highContrast = highContrast,
                qualityTierPreference = morphicQuality,
                motionIntensity = motionIntensity,
                reduceMotionOverride = reduceMotion,
                hapticsEnabled = hapticsEnabled,
                morphicContext = envContext
            ) {
                when (val gate = updateGateState) {
                    AppUpdateGateState.Initializing -> {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {}
                    }
                    is AppUpdateGateState.UpdateRequired -> {
                        MorphicForceUpdateScreen(
                            updateUrl = gate.updateUrl,
                            onExitApp = { finish() }
                        )
                    }
                    AppUpdateGateState.UpToDate -> {
                        when (legalAcceptedVersion) {
                            null -> {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.background
                                ) {}
                            }
                            in Int.MIN_VALUE until LegalContent.CURRENT_LEGAL_VERSION -> {
                                LegalOnboardingScreen(
                                    onAccept = {
                                        scope.launch {
                                            settingsManager.updateLegalAcceptedVersion(LegalContent.CURRENT_LEGAL_VERSION)
                                        }
                                    },
                                    onDecline = { finish() }
                                )
                            }
                            else -> {
                                MainScreen(
                                    playbackManager = playbackManager,
                                    seekIntervalSeconds = seekIntervalSeconds,
                                    requestedRoute = pendingRoute,
                                    onRouteRequestConsumed = { initialRouteFlow.value = null }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            val force = appUpdateManager.gateState.value is AppUpdateGateState.UpdateRequired
            appUpdateManager.checkForUpdate(force = force)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sanitizeInitialRoute(intent.getStringExtra("INITIAL_ROUTE"))?.let { route ->
            initialRouteFlow.value = route
        }
    }
}
