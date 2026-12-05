package br.com.fpagency.fptube

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import br.com.fpagency.fptube.core.ui.theme.FPtubeTheme
import br.com.fpagency.fptube.data.SettingsManager
import br.com.fpagency.fptube.ui.legal.LegalContent
import br.com.fpagency.fptube.ui.legal.LegalOnboardingScreen
import br.com.fpagency.fptube.ui.main.MainScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import br.com.fpagency.fptube.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsManager: SettingsManager

    private val sharedUrlFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        if (BuildConfig.DEBUG) android.util.Log.d("FPtube", "[MainActivity] ON_CREATE")
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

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
            val themeMode by settingsManager.themeMode.collectAsState(initial = "Sistema")
            val legalAcceptedVersion by settingsManager.legalAcceptedVersion.collectAsState(initial = null)
            val sharedUrl by sharedUrlFlow.collectAsState()
            val initialRoute = intent?.getStringExtra("INITIAL_ROUTE")
            val scope = rememberCoroutineScope()

            FPtubeTheme(themeMode = themeMode) {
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
                            initialSharedUrl = sharedUrl,
                            initialRoute = initialRoute
                        ) {
                            if (BuildConfig.DEBUG) android.util.Log.d("FPtube", "[MainActivity] URL_CONSUMED")
                            sharedUrlFlow.value = null
                        }
                    }
                }
            }
        }
    }

    // Removido handleIntent, pois o compartilhamento agora é gerenciado pela ShareActivity
}
