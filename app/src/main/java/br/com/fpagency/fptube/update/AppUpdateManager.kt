package br.com.fpagency.fptube.update

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.SystemClock
import br.com.fpagency.fptube.BuildConfig
import br.com.fpagency.fptube.data.SettingsManager
import br.com.fpagency.fptube.engine.AppUpdateChecker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AppUpdateGateState {
    data object Initializing : AppUpdateGateState
    data object UpToDate : AppUpdateGateState
    data class UpdateRequired(
        val latestVersion: String,
        val updateUrl: String
    ) : AppUpdateGateState
}

/**
 * Coordenador global de verificação e bloqueio por atualização obrigatória do FPtube.
 *
 * - Persiste em DataStore qualquer versão mais recente já confirmada, impedindo bypass ao ficar offline.
 * - Libera o acesso automaticamente quando a versão instalada (`BuildConfig.VERSION_NAME`) alcança ou
 *   supera a versão exigida.
 * - Revalida quando a conectividade de rede é restabelecida e ao retornar ao primeiro plano (`onStart`).
 */
@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsManager: SettingsManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val checkMutex = Mutex()

    private val _gateState = MutableStateFlow<AppUpdateGateState>(AppUpdateGateState.Initializing)
    val gateState: StateFlow<AppUpdateGateState> = _gateState.asStateFlow()

    @Volatile
    private var lastUpToDateCheckRealtimeMs: Long = 0L

    @Volatile
    private var lastAttemptRealtimeMs: Long = 0L

    init {
        scope.launch {
            settingsManager.requiredUpdateInfo.collect { (persistedVersion, persistedUrl) ->
                if (persistedVersion.isNotBlank() &&
                    AppUpdateChecker.isRemoteVersionNewer(BuildConfig.VERSION_NAME, persistedVersion)
                ) {
                    _gateState.value = AppUpdateGateState.UpdateRequired(
                        latestVersion = persistedVersion,
                        updateUrl = AppUpdateChecker.sanitizeUpdateUrl(persistedUrl)
                    )
                } else {
                    if (persistedVersion.isNotBlank()) {
                        settingsManager.updateRequiredUpdateInfo(null, null)
                    }
                    _gateState.value = AppUpdateGateState.UpToDate
                }
            }
        }

        runCatching {
            val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
            connectivityManager?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch {
                        checkForUpdate(force = false)
                    }
                }
            })
        }
    }

    suspend fun checkForUpdate(force: Boolean = false) = withContext(Dispatchers.IO) {
        checkMutex.withLock {
            val now = SystemClock.elapsedRealtime()
            if (!force && lastUpToDateCheckRealtimeMs > 0L && (now - lastUpToDateCheckRealtimeMs) < UP_TO_DATE_COOLDOWN_MS) {
                return@withLock
            }
            if (force && lastAttemptRealtimeMs > 0L && (now - lastAttemptRealtimeMs) < FORCE_DEBOUNCE_MS) {
                return@withLock
            }
            lastAttemptRealtimeMs = now

            val remote = AppUpdateChecker.fetchLatestRemoteRelease(BuildConfig.VERSION_NAME)
                ?: return@withLock

            if (AppUpdateChecker.isRemoteVersionNewer(BuildConfig.VERSION_NAME, remote.version)) {
                _gateState.value = AppUpdateGateState.UpdateRequired(
                    latestVersion = remote.version,
                    updateUrl = remote.updateUrl
                )
                settingsManager.updateRequiredUpdateInfo(remote.version, remote.updateUrl)
            } else {
                lastUpToDateCheckRealtimeMs = SystemClock.elapsedRealtime()
                _gateState.value = AppUpdateGateState.UpToDate
                settingsManager.updateRequiredUpdateInfo(null, null)
            }
        }
    }

    companion object {
        private const val UP_TO_DATE_COOLDOWN_MS = 300_000L // 5 min
        private const val FORCE_DEBOUNCE_MS = 10_000L // 10 s
    }
}
