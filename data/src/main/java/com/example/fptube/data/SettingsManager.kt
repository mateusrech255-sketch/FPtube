package br.com.fpagency.fptube.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager(context: Context) {
    private val dataStore = context.dataStore

    companion object {
        val SIMULTANEOUS_DOWNLOADS = intPreferencesKey("simultaneous_downloads")
        val SPEED_LIMIT = stringPreferencesKey("speed_limit")
        val QUALITY_MODE = stringPreferencesKey("quality_mode")
        val SHOW_PROGRESS_NOTIFICATION = booleanPreferencesKey("show_progress_notification")
        val SHOW_COMPLETED_NOTIFICATION = booleanPreferencesKey("show_completed_notification")
        val DEFAULT_DOWNLOAD_TYPE = stringPreferencesKey("default_download_type")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val DOWNLOAD_LOCATION_URI = stringPreferencesKey("download_location_uri")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LOGS_ENABLED = booleanPreferencesKey("logs_enabled")
        val LOG_LEVEL = stringPreferencesKey("log_level")
        val LOG_FAILURES = booleanPreferencesKey("log_failures")
        val LOG_PERFORMANCE = booleanPreferencesKey("log_performance")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LEGAL_ACCEPTED_VERSION = intPreferencesKey("legal_accepted_version")
        val NOTIFICATION_PROMPT_SHOWN = booleanPreferencesKey("notification_prompt_shown")

        // FP Morphic Preferences
        val MORPHIC_QUALITY_MODE = stringPreferencesKey("morphic_quality_mode")
        val MORPHIC_MOTION_INTENSITY = stringPreferencesKey("morphic_motion_intensity")
        val AMBIENT_LIGHTING_ENABLED = booleanPreferencesKey("ambient_lighting_enabled")
        val REDUCE_MOTION_ENABLED = booleanPreferencesKey("reduce_motion_enabled")
        val HIGH_CONTRAST_ENABLED = booleanPreferencesKey("high_contrast_enabled")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")

        // Morphic Player Preferences
        val DEFAULT_PLAYBACK_SPEED = floatPreferencesKey("default_playback_speed")
        val RESUME_PLAYBACK_ENABLED = booleanPreferencesKey("resume_playback_enabled")
        val SEEK_INTERVAL_SECONDS = intPreferencesKey("seek_interval_seconds")
        val AUTO_MINIPLAYER_ENABLED = booleanPreferencesKey("auto_miniplayer_enabled")
        val PLAYBACK_POSITIONS_JSON = stringPreferencesKey("playback_positions_json")

        // Mandatory Update Persistence
        val REQUIRED_UPDATE_VERSION = stringPreferencesKey("required_update_version")
        val REQUIRED_UPDATE_URL = stringPreferencesKey("required_update_url")
    }

    val simultaneousDownloads: Flow<Int> = dataStore.data.map { preferences ->
        preferences[SIMULTANEOUS_DOWNLOADS] ?: 5
    }

    val speedLimit: Flow<String> = dataStore.data.map { preferences ->
        preferences[SPEED_LIMIT] ?: "Ilimitado"
    }

    val qualityMode: Flow<String> = dataStore.data.map { preferences ->
        preferences[QUALITY_MODE] ?: "Automático"
    }

    val showProgressNotification: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[SHOW_PROGRESS_NOTIFICATION] ?: true
    }

    val showCompletedNotification: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[SHOW_COMPLETED_NOTIFICATION] ?: true
    }

    val defaultDownloadType: Flow<String> = dataStore.data.map { preferences ->
        preferences[DEFAULT_DOWNLOAD_TYPE] ?: "Vídeo"
    }

    val audioQuality: Flow<String> = dataStore.data.map { preferences ->
        preferences[AUDIO_QUALITY] ?: "M4A rápido (128 kbps)"
    }

    val downloadLocationUri: Flow<String?> = dataStore.data.map { preferences ->
        preferences[DOWNLOAD_LOCATION_URI]
    }

    val themeMode: Flow<String> = dataStore.data.map { preferences ->
        preferences[THEME_MODE] ?: "Sistema"
    }

    val logsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[LOGS_ENABLED] ?: true
    }

    val logLevel: Flow<String> = dataStore.data.map { preferences ->
        preferences[LOG_LEVEL] ?: "INFO"
    }

    val logFailures: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[LOG_FAILURES] ?: true
    }

    val logPerformance: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[LOG_PERFORMANCE] ?: true
    }

    val appLanguage: Flow<String> = dataStore.data.map { preferences ->
        preferences[APP_LANGUAGE] ?: "System"
    }

    val legalAcceptedVersion: Flow<Int> = dataStore.data.map { preferences ->
        preferences[LEGAL_ACCEPTED_VERSION] ?: 0
    }

    val notificationPromptShown: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[NOTIFICATION_PROMPT_SHOWN] ?: false
    }

    val morphicQualityMode: Flow<String> = dataStore.data.map { preferences ->
        preferences[MORPHIC_QUALITY_MODE] ?: "Auto"
    }

    val morphicMotionIntensity: Flow<String> = dataStore.data.map { preferences ->
        preferences[MORPHIC_MOTION_INTENSITY] ?: "Padrão"
    }

    val ambientLightingEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[AMBIENT_LIGHTING_ENABLED] ?: true
    }

    val reduceMotionEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[REDUCE_MOTION_ENABLED] ?: false
    }

    val highContrastEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[HIGH_CONTRAST_ENABLED] ?: false
    }

    val hapticFeedbackEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[HAPTIC_FEEDBACK_ENABLED] ?: true
    }

    val defaultPlaybackSpeed: Flow<Float> = dataStore.data.map { preferences ->
        preferences[DEFAULT_PLAYBACK_SPEED] ?: 1.0f
    }

    val resumePlaybackEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[RESUME_PLAYBACK_ENABLED] ?: true
    }

    val seekIntervalSeconds: Flow<Int> = dataStore.data.map { preferences ->
        preferences[SEEK_INTERVAL_SECONDS] ?: 10
    }

    val autoMiniPlayerEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[AUTO_MINIPLAYER_ENABLED] ?: true
    }

    val playbackPositionsJson: Flow<String> = dataStore.data.map { preferences ->
        preferences[PLAYBACK_POSITIONS_JSON] ?: "{}"
    }

    val requiredUpdateInfo: Flow<Pair<String, String>> = dataStore.data.map { preferences ->
        val version = preferences[REQUIRED_UPDATE_VERSION] ?: ""
        val url = preferences[REQUIRED_UPDATE_URL] ?: "https://fpagency.com.br/fptube"
        version to url
    }

    suspend fun updateLegalAcceptedVersion(version: Int) {
        dataStore.edit { preferences -> preferences[LEGAL_ACCEPTED_VERSION] = version }
    }

    suspend fun updateNotificationPromptShown(value: Boolean) {
        dataStore.edit { preferences -> preferences[NOTIFICATION_PROMPT_SHOWN] = value }
    }

    suspend fun updateSimultaneousDownloads(value: Int) {
        dataStore.edit { preferences -> preferences[SIMULTANEOUS_DOWNLOADS] = value.coerceIn(1, 50) }
    }

    suspend fun updateSpeedLimit(value: String) {
        dataStore.edit { preferences -> preferences[SPEED_LIMIT] = value }
    }

    suspend fun updateQualityMode(value: String) {
        dataStore.edit { preferences -> preferences[QUALITY_MODE] = value }
    }

    suspend fun updateShowProgressNotification(value: Boolean) {
        dataStore.edit { preferences -> preferences[SHOW_PROGRESS_NOTIFICATION] = value }
    }

    suspend fun updateShowCompletedNotification(value: Boolean) {
        dataStore.edit { preferences -> preferences[SHOW_COMPLETED_NOTIFICATION] = value }
    }

    suspend fun updateDefaultDownloadType(value: String) {
        dataStore.edit { preferences -> preferences[DEFAULT_DOWNLOAD_TYPE] = value }
    }

    suspend fun updateAudioQuality(value: String) {
        dataStore.edit { preferences -> preferences[AUDIO_QUALITY] = value }
    }

    suspend fun updateDownloadLocationUri(value: String?) {
        dataStore.edit { preferences ->
            if (value == null) {
                preferences.remove(DOWNLOAD_LOCATION_URI)
            } else {
                preferences[DOWNLOAD_LOCATION_URI] = value
            }
        }
    }

    suspend fun updateThemeMode(value: String) {
        dataStore.edit { preferences -> preferences[THEME_MODE] = value }
    }

    suspend fun updateLogsEnabled(value: Boolean) {
        dataStore.edit { preferences -> preferences[LOGS_ENABLED] = value }
    }

    suspend fun updateLogLevel(value: String) {
        dataStore.edit { preferences -> preferences[LOG_LEVEL] = value }
    }

    suspend fun updateLogFailures(value: Boolean) {
        dataStore.edit { preferences -> preferences[LOG_FAILURES] = value }
    }

    suspend fun updateLogPerformance(value: Boolean) {
        dataStore.edit { preferences -> preferences[LOG_PERFORMANCE] = value }
    }

    suspend fun updateAppLanguage(value: String) {
        dataStore.edit { preferences -> preferences[APP_LANGUAGE] = value }
    }

    suspend fun updateMorphicQualityMode(value: String) {
        dataStore.edit { preferences -> preferences[MORPHIC_QUALITY_MODE] = value }
    }

    suspend fun updateMorphicMotionIntensity(value: String) {
        dataStore.edit { preferences -> preferences[MORPHIC_MOTION_INTENSITY] = value }
    }

    suspend fun updateAmbientLightingEnabled(value: Boolean) {
        dataStore.edit { preferences -> preferences[AMBIENT_LIGHTING_ENABLED] = value }
    }

    suspend fun updateReduceMotionEnabled(value: Boolean) {
        dataStore.edit { preferences -> preferences[REDUCE_MOTION_ENABLED] = value }
    }

    suspend fun updateHighContrastEnabled(value: Boolean) {
        dataStore.edit { preferences -> preferences[HIGH_CONTRAST_ENABLED] = value }
    }

    suspend fun updateHapticFeedbackEnabled(value: Boolean) {
        dataStore.edit { preferences -> preferences[HAPTIC_FEEDBACK_ENABLED] = value }
    }

    suspend fun updateDefaultPlaybackSpeed(value: Float) {
        dataStore.edit { preferences -> preferences[DEFAULT_PLAYBACK_SPEED] = value.coerceIn(0.5f, 2.0f) }
    }

    suspend fun updateResumePlaybackEnabled(value: Boolean) {
        dataStore.edit { preferences -> preferences[RESUME_PLAYBACK_ENABLED] = value }
    }

    suspend fun updateSeekIntervalSeconds(value: Int) {
        dataStore.edit { preferences -> preferences[SEEK_INTERVAL_SECONDS] = value.coerceIn(5, 30) }
    }

    suspend fun updateAutoMiniPlayerEnabled(value: Boolean) {
        dataStore.edit { preferences -> preferences[AUTO_MINIPLAYER_ENABLED] = value }
    }

    suspend fun updatePlaybackPositionsJson(value: String) {
        dataStore.edit { preferences -> preferences[PLAYBACK_POSITIONS_JSON] = value }
    }

    suspend fun updateRequiredUpdateInfo(version: String?, url: String?) {
        dataStore.edit { preferences ->
            if (version.isNullOrBlank()) {
                preferences.remove(REQUIRED_UPDATE_VERSION)
                preferences.remove(REQUIRED_UPDATE_URL)
            } else {
                preferences[REQUIRED_UPDATE_VERSION] = version.trim()
                if (!url.isNullOrBlank()) {
                    preferences[REQUIRED_UPDATE_URL] = url.trim()
                } else {
                    preferences.remove(REQUIRED_UPDATE_URL)
                }
            }
        }
    }
}
