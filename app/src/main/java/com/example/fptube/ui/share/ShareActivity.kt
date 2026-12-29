package br.com.fpagency.fptube.ui.share

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import br.com.fpagency.fptube.core.ui.theme.FPtubeTheme
import br.com.fpagency.fptube.data.SettingsManager
import br.com.fpagency.fptube.engine.NetworkSecurityUtils
import br.com.fpagency.fptube.ui.legal.LegalContent
import br.com.fpagency.fptube.ui.legal.LegalOnboardingScreen
import br.com.fpagency.fptube.ui.morphic.update.MorphicForceUpdateScreen
import br.com.fpagency.fptube.update.AppUpdateGateState
import br.com.fpagency.fptube.update.AppUpdateManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.regex.Pattern
import javax.inject.Inject

@AndroidEntryPoint
class ShareActivity : ComponentActivity() {

    @Inject
    lateinit var settingsManager: SettingsManager

    @Inject
    lateinit var appUpdateManager: AppUpdateManager

    private val sharedUrlFlow = MutableStateFlow<String?>(null)

    companion object {
        private const val MAX_SHARED_TEXT_LENGTH = 4096
        private val URL_PATTERN = Pattern.compile("https?://[^\\s]+", Pattern.CASE_INSENSITIVE)

        fun extractAndValidateUrl(intent: Intent?): String? {
            if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return null
            val rawText = intent.getStringExtra(Intent.EXTRA_TEXT)?.take(MAX_SHARED_TEXT_LENGTH) ?: return null
            val matcher = URL_PATTERN.matcher(rawText)
            if (!matcher.find()) return null
            val candidate = matcher.group() ?: return null
            return if (NetworkSecurityUtils.isSafeExternalUrl(candidate, requireHttps = false, resolveDns = false)) {
                candidate
            } else {
                null
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedUrlFlow.value = extractAndValidateUrl(intent)

        setContent {
            val themeMode by settingsManager.themeMode.collectAsStateWithLifecycle(initialValue = "Sistema")
            val highContrast by settingsManager.highContrastEnabled.collectAsStateWithLifecycle(initialValue = false)
            val legalAcceptedVersion by settingsManager.legalAcceptedVersion.collectAsStateWithLifecycle(initialValue = null)
            val updateGateState by appUpdateManager.gateState.collectAsStateWithLifecycle()
            val sharedUrl by sharedUrlFlow.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()

            FPtubeTheme(
                themeMode = themeMode,
                highContrast = highContrast,
                configureSystemBars = false
            ) {
                when (val gate = updateGateState) {
                    AppUpdateGateState.Initializing -> {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = Color.Transparent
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
                                    color = Color.Transparent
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
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    color = Color.Transparent
                                ) {
                                    ShareScreen(
                                        sharedUrl = sharedUrl,
                                        onDismiss = { finish() }
                                    )
                                }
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
        sharedUrlFlow.value = extractAndValidateUrl(intent)
    }
}
