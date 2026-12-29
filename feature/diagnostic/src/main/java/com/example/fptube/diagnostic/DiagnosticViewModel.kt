package br.com.fpagency.fptube.diagnostic

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.fpagency.fptube.core.StorageAuditManager
import br.com.fpagency.fptube.core.ui.R
import br.com.fpagency.fptube.data.DownloadDao
import br.com.fpagency.fptube.data.LogDao
import br.com.fpagency.fptube.data.LogEntity
import br.com.fpagency.fptube.data.SettingsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class DiagnosticSnapshot(
    val ramUsage: String = "",
    val diskUsage: String = "",
    val storageDetails: List<StorageAuditManager.StorageNode> = emptyList()
)

@HiltViewModel
class DiagnosticViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val logDao: LogDao,
    private val downloadDao: DownloadDao,
    private val settingsManager: SettingsManager
) : ViewModel() {

    private val defaultCalculating = context.getString(R.string.calculating)

    /**
     * Lifecycle-aware telemetry stream: pauses polling automatically when no UI collector
     * is active (zero CPU/I/O drain in background).
     */
    private val metricsFlow: StateFlow<DiagnosticSnapshot> = flow {
        var tick = 0
        while (true) {
            emit(collectSnapshot(includeStorageAudit = (tick % 6 == 0)))
            tick++
            delay(5000L)
        }
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DiagnosticSnapshot(
                ramUsage = defaultCalculating,
                diskUsage = defaultCalculating
            )
        )

    val ramUsage: StateFlow<String> = flow {
        metricsFlow.collect { emit(it.ramUsage) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultCalculating)

    val diskUsage: StateFlow<String> = flow {
        metricsFlow.collect { emit(it.diskUsage) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultCalculating)

    val storageDetails: StateFlow<List<StorageAuditManager.StorageNode>> = flow {
        metricsFlow.collect { emit(it.storageDetails) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<LogEntity>> = logDao.getAllLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _totalDownloads = MutableStateFlow(0)
    val totalDownloads: StateFlow<Int> = _totalDownloads.asStateFlow()

    private val _completedDownloads = MutableStateFlow(0)
    val completedDownloads: StateFlow<Int> = _completedDownloads.asStateFlow()

    private val _failedDownloads = MutableStateFlow(0)
    val failedDownloads: StateFlow<Int> = _failedDownloads.asStateFlow()

    val logsEnabled = settingsManager.logsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val logFailures = settingsManager.logFailures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val logPerformance = settingsManager.logPerformance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    init {
        loadStats()
    }

    private fun loadStats() {
        viewModelScope.launch(Dispatchers.IO) {
            _totalDownloads.value = downloadDao.getTotalCount()
            _completedDownloads.value = downloadDao.getCompletedCount()
            _failedDownloads.value = downloadDao.getFailedCount()
        }
    }

    private fun collectSnapshot(includeStorageAudit: Boolean): DiagnosticSnapshot {
        return try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memoryInfo)

            val usedRam = (memoryInfo.totalMem - memoryInfo.availMem) / (1024 * 1024)
            val totalRam = memoryInfo.totalMem / (1024 * 1024)
            val ramStr = "$usedRam MB / $totalRam MB"

            val stat = StatFs(Environment.getDataDirectory().path)
            val bytesAvailable = stat.blockSizeLong * stat.availableBlocksLong
            val totalBytes = stat.blockSizeLong * stat.blockCountLong

            val availableGb = bytesAvailable / (1024 * 1024 * 1024)
            val totalGb = totalBytes / (1024 * 1024 * 1024)
            val diskStr = context.getString(R.string.disk_usage_format, availableGb.toString(), totalGb.toString())

            val nodes = if (includeStorageAudit) {
                StorageAuditManager.getStorageReport(context)
            } else {
                metricsFlow.value.storageDetails
            }
            DiagnosticSnapshot(ramStr, diskStr, nodes)
        } catch (_: Exception) {
            DiagnosticSnapshot(
                ramUsage = context.getString(R.string.error_unexpected),
                diskUsage = context.getString(R.string.error_unexpected)
            )
        }
    }

    fun performCleanup() {
        viewModelScope.launch(Dispatchers.IO) {
            StorageAuditManager.performEmergencyCleanup(context)
        }
    }

    fun clearLogs() {
        viewModelScope.launch { logDao.clearAll() }
    }

    fun setLogsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsManager.updateLogsEnabled(enabled) }
    }

    fun setLogFailures(enabled: Boolean) {
        viewModelScope.launch { settingsManager.updateLogFailures(enabled) }
    }

    fun setLogPerformance(enabled: Boolean) {
        viewModelScope.launch { settingsManager.updateLogPerformance(enabled) }
    }

    fun copyLogsToClipboard(onCopied: () -> Unit) {
        viewModelScope.launch {
            val allLogs = logs.value.joinToString("\n") { "[${it.level}] ${it.tag}: ${it.message}" }
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("FPtube Logs", allLogs))
            onCopied()
        }
    }

    fun exportReport(onSaved: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = collectSnapshot(includeStorageAudit = true)
            val report = StringBuilder()
            report.append("--- RELATÓRIO TÉCNICO FPtube ---\n")
            report.append("Dispositivo: ${Build.MODEL}\n")
            report.append("Android: ${Build.VERSION.RELEASE}\n")
            report.append("RAM: ${snap.ramUsage}\n")
            report.append("Disco: ${snap.diskUsage}\n\n")

            report.append("ESTRUTURA DE ARMAZENAMENTO:\n")
            snap.storageDetails.forEach { node ->
                report.append("${node.name}: ${StorageAuditManager.formatSize(node.size)} (${node.fileCount} arquivos)\n")
                node.children.take(10).forEach { child ->
                    report.append("  |- ${child.name}: ${StorageAuditManager.formatSize(child.size)}\n")
                }
            }
            report.append("\nLOGS:\n")
            logs.value.take(500).forEach {
                report.append("${it.level} | ${it.tag}: ${it.message}\n")
            }

            val file = File(context.getExternalFilesDir(null), "diagnostic_report.txt")
            file.writeText(report.toString())
            launch(Dispatchers.Main) { onSaved(file.absolutePath) }
        }
    }
}
