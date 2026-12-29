package br.com.fpagency.fptube.ui.settings.compose

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.fpagency.fptube.core.FormatUtils
import br.com.fpagency.fptube.core.StorageAuditManager
import br.com.fpagency.fptube.data.SettingsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val settingsManager: SettingsManager
) : AndroidViewModel(application) {

    val simultaneousDownloads = settingsManager.simultaneousDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val speedLimit = settingsManager.speedLimit
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Ilimitado")

    val qualityMode = settingsManager.qualityMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Automático")

    val showProgressNotification = settingsManager.showProgressNotification
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val showCompletedNotification = settingsManager.showCompletedNotification
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val defaultDownloadType = settingsManager.defaultDownloadType
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Vídeo")

    val audioQuality = settingsManager.audioQuality
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "M4A rápido (128 kbps)")

    val downloadLocationUri = settingsManager.downloadLocationUri
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val themeMode = settingsManager.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Sistema")

    // FP Morphic Visual & Accessibility
    val morphicQualityMode = settingsManager.morphicQualityMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Auto")

    val morphicMotionIntensity = settingsManager.morphicMotionIntensity
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Padrão")

    val ambientLightingEnabled = settingsManager.ambientLightingEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val reduceMotionEnabled = settingsManager.reduceMotionEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val highContrastEnabled = settingsManager.highContrastEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hapticFeedbackEnabled = settingsManager.hapticFeedbackEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Morphic Player
    val defaultPlaybackSpeed = settingsManager.defaultPlaybackSpeed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f)

    val resumePlaybackEnabled = settingsManager.resumePlaybackEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val seekIntervalSeconds = settingsManager.seekIntervalSeconds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10)

    val autoMiniPlayerEnabled = settingsManager.autoMiniPlayerEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _appLanguage = MutableStateFlow(getCurrentLanguageCode())
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    init {
        viewModelScope.launch {
            settingsManager.appLanguage.collect { lang ->
                if (lang != "System" && lang.isNotEmpty()) {
                    _appLanguage.value = lang
                } else {
                    _appLanguage.value = getCurrentLanguageCode()
                }
            }
        }
    }

    private fun getCurrentLanguageCode(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return "System"
        return locales.toLanguageTags()
    }

    fun refreshLanguage() {
        viewModelScope.launch {
            val stored = settingsManager.appLanguage.first()
            if (stored != "System" && stored.isNotEmpty()) {
                _appLanguage.value = stored
            } else {
                _appLanguage.value = getCurrentLanguageCode()
            }
        }
    }

    fun updateSimultaneousDownloads(value: Int) {
        viewModelScope.launch { settingsManager.updateSimultaneousDownloads(value) }
    }

    fun updateSpeedLimit(value: String) {
        viewModelScope.launch { settingsManager.updateSpeedLimit(value) }
    }

    fun updateQualityMode(value: String) {
        viewModelScope.launch { settingsManager.updateQualityMode(value) }
    }

    fun updateShowProgressNotification(value: Boolean) {
        viewModelScope.launch { settingsManager.updateShowProgressNotification(value) }
    }

    fun updateShowCompletedNotification(value: Boolean) {
        viewModelScope.launch { settingsManager.updateShowCompletedNotification(value) }
    }

    fun updateDefaultDownloadType(value: String) {
        viewModelScope.launch { settingsManager.updateDefaultDownloadType(value) }
    }

    fun updateAudioQuality(value: String) {
        viewModelScope.launch { settingsManager.updateAudioQuality(value) }
    }

    fun updateDownloadLocationUri(value: String?) {
        viewModelScope.launch { settingsManager.updateDownloadLocationUri(value) }
    }

    fun updateThemeMode(value: String) {
        viewModelScope.launch { settingsManager.updateThemeMode(value) }
    }

    fun updateMorphicQualityMode(value: String) {
        viewModelScope.launch { settingsManager.updateMorphicQualityMode(value) }
    }

    fun updateMorphicMotionIntensity(value: String) {
        viewModelScope.launch { settingsManager.updateMorphicMotionIntensity(value) }
    }

    fun updateAmbientLightingEnabled(value: Boolean) {
        viewModelScope.launch { settingsManager.updateAmbientLightingEnabled(value) }
    }

    fun updateReduceMotionEnabled(value: Boolean) {
        viewModelScope.launch { settingsManager.updateReduceMotionEnabled(value) }
    }

    fun updateHighContrastEnabled(value: Boolean) {
        viewModelScope.launch { settingsManager.updateHighContrastEnabled(value) }
    }

    fun updateHapticFeedbackEnabled(value: Boolean) {
        viewModelScope.launch { settingsManager.updateHapticFeedbackEnabled(value) }
    }

    fun updateDefaultPlaybackSpeed(value: Float) {
        viewModelScope.launch { settingsManager.updateDefaultPlaybackSpeed(value) }
    }

    fun updateResumePlaybackEnabled(value: Boolean) {
        viewModelScope.launch { settingsManager.updateResumePlaybackEnabled(value) }
    }

    fun updateSeekIntervalSeconds(value: Int) {
        viewModelScope.launch { settingsManager.updateSeekIntervalSeconds(value) }
    }

    fun updateAutoMiniPlayerEnabled(value: Boolean) {
        viewModelScope.launch { settingsManager.updateAutoMiniPlayerEnabled(value) }
    }

    fun cleanTempCache(onCompleted: (String) -> Unit) {
        viewModelScope.launch {
            val freedBytes = withContext(Dispatchers.IO) {
                StorageAuditManager.performEmergencyCleanup(getApplication())
            }
            onCompleted(FormatUtils.formatSize(freedBytes).let {
                if (freedBytes <= 0L) "0 B" else it
            })
        }
    }

    fun updateLanguage(languageCode: String) {
        viewModelScope.launch {
            settingsManager.updateAppLanguage(languageCode)
            val appLocale: LocaleListCompat = if (languageCode == "System") {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(languageCode)
            }
            AppCompatDelegate.setApplicationLocales(appLocale)
            _appLanguage.value = languageCode
        }
    }
}
