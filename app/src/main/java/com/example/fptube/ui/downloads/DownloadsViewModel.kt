package br.com.fpagency.fptube.ui.downloads

import android.app.Application
import android.os.Environment
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.fpagency.fptube.core.FormatUtils
import br.com.fpagency.fptube.core.StorageUtils
import br.com.fpagency.fptube.data.DownloadEntity
import br.com.fpagency.fptube.data.DownloadRepository
import br.com.fpagency.fptube.data.DownloadStatus
import br.com.fpagency.fptube.download.DownloadManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

enum class FilterType {
    ALL, MUSIC, VIDEO, IMAGE
}

enum class StatusFilter {
    ALL, ACTIVE, COMPLETED, PAUSED, FAILED
}

enum class MediaTypeFilter {
    ALL, VIDEO, AUDIO, IMAGE
}

enum class DownloadSortOrder {
    DATE_DESC,
    DATE_ASC,
    NAME_ASC,
    SIZE_DESC,
    DURATION_DESC,
    PLATFORM_ASC,
    MEDIA_TYPE
}

data class DownloadSummary(
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val queuedCount: Int = 0,
    val completedCount: Int = 0,
    val pausedCount: Int = 0,
    val failedCount: Int = 0,
    val averageActiveProgress: Float = 0f,
    val aggregateActiveSpeedLabel: String? = null
)

object DownloadsQueryProcessor {
    fun filterAndSort(
        downloads: List<DownloadEntity>,
        status: StatusFilter,
        media: MediaTypeFilter,
        platform: String,
        query: String,
        sortOrder: DownloadSortOrder
    ): List<DownloadEntity> {
        val filtered = downloads.filter { download ->
            val matchesStatus = when (status) {
                StatusFilter.ALL -> true
                StatusFilter.ACTIVE -> download.status == DownloadStatus.DOWNLOADING || download.status == DownloadStatus.QUEUED
                StatusFilter.COMPLETED -> download.status == DownloadStatus.COMPLETED
                StatusFilter.PAUSED -> download.status == DownloadStatus.PAUSED
                StatusFilter.FAILED -> download.status == DownloadStatus.FAILED || download.status == DownloadStatus.CANCELLED
            }

            val matchesMedia = when (media) {
                MediaTypeFilter.ALL -> true
                MediaTypeFilter.VIDEO -> download.downloadType == "video" || download.downloadType == null
                MediaTypeFilter.AUDIO -> download.downloadType == "audio"
                MediaTypeFilter.IMAGE -> download.downloadType == "image"
            }

            val matchesPlatform = if (platform == "ALL") {
                true
            } else {
                download.platform.equals(platform, ignoreCase = true)
            }

            val matchesQuery = query.isBlank() ||
                download.title.contains(query, ignoreCase = true) ||
                (download.channel?.contains(query, ignoreCase = true) == true) ||
                (download.platform?.contains(query, ignoreCase = true) == true)

            matchesStatus && matchesMedia && matchesPlatform && matchesQuery
        }

        return when (sortOrder) {
            DownloadSortOrder.DATE_DESC -> filtered.sortedByDescending { it.timestamp }
            DownloadSortOrder.DATE_ASC -> filtered.sortedBy { it.timestamp }
            DownloadSortOrder.NAME_ASC -> filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
            DownloadSortOrder.SIZE_DESC -> filtered.sortedByDescending { maxOf(it.totalSize, it.downloadedSize) }
            DownloadSortOrder.DURATION_DESC -> filtered.sortedByDescending { FormatUtils.parseDurationToSeconds(it.duration) }
            DownloadSortOrder.PLATFORM_ASC -> filtered.sortedBy { (it.platform ?: "zzz").lowercase(Locale.ROOT) }
            DownloadSortOrder.MEDIA_TYPE -> filtered.sortedBy { (it.downloadType ?: "video").lowercase(Locale.ROOT) }
        }
    }

    fun parseSpeedToBytesPerSec(speed: String?): Double {
        if (speed.isNullOrBlank()) return 0.0
        val clean = speed.trim().lowercase(Locale.US)
        val value = Regex("""(\d+(?:\.\d+)?)""").find(clean)?.groupValues?.get(1)?.toDoubleOrNull() ?: return 0.0
        return when {
            clean.contains("gb/s") || clean.contains("gib/s") -> value * 1024.0 * 1024.0 * 1024.0
            clean.contains("mb/s") || clean.contains("mib/s") -> value * 1024.0 * 1024.0
            clean.contains("kb/s") || clean.contains("kib/s") -> value * 1024.0
            else -> value
        }
    }

    fun formatAggregateSpeed(bytesPerSec: Double): String? {
        if (bytesPerSec <= 1.0) return null
        val kb = bytesPerSec / 1024.0
        return if (kb >= 1024.0) {
            String.format(Locale.US, "%.1f MB/s", kb / 1024.0)
        } else {
            String.format(Locale.US, "%.0f KB/s", kb)
        }
    }
}

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    application: Application,
    private val repository: DownloadRepository,
    private val downloadManager: DownloadManager
) : AndroidViewModel(application) {

    private val _statusFilter = MutableStateFlow(StatusFilter.ALL)
    val statusFilter: StateFlow<StatusFilter> = _statusFilter.asStateFlow()

    private val _mediaTypeFilter = MutableStateFlow(MediaTypeFilter.ALL)
    val mediaTypeFilter: StateFlow<MediaTypeFilter> = _mediaTypeFilter.asStateFlow()

    private val _platformFilter = MutableStateFlow("ALL")
    val platformFilter: StateFlow<String> = _platformFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(DownloadSortOrder.DATE_DESC)
    val sortOrder: StateFlow<DownloadSortOrder> = _sortOrder.asStateFlow()

    private val _isGridView = MutableStateFlow(false)
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _availableStorageText = MutableStateFlow("")
    val availableStorageText: StateFlow<String> = _availableStorageText.asStateFlow()

    val filterType: StateFlow<FilterType> = _mediaTypeFilter.map { media ->
        when (media) {
            MediaTypeFilter.ALL -> FilterType.ALL
            MediaTypeFilter.VIDEO -> FilterType.VIDEO
            MediaTypeFilter.AUDIO -> FilterType.MUSIC
            MediaTypeFilter.IMAGE -> FilterType.IMAGE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FilterType.ALL)

    val summary: StateFlow<DownloadSummary> = repository.allDownloads
        .map { list ->
            val downloading = list.filter { it.status == DownloadStatus.DOWNLOADING }
            val avgProgress = if (downloading.isNotEmpty()) {
                downloading.map { it.progress.coerceIn(0, 100) }.average().toFloat() / 100f
            } else 0f
            val totalSpeedBytes = downloading.sumOf { DownloadsQueryProcessor.parseSpeedToBytesPerSec(it.speed) }
            DownloadSummary(
                totalCount = list.size,
                activeCount = downloading.size,
                queuedCount = list.count { it.status == DownloadStatus.QUEUED },
                completedCount = list.count { it.status == DownloadStatus.COMPLETED },
                pausedCount = list.count { it.status == DownloadStatus.PAUSED },
                failedCount = list.count { it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELLED },
                averageActiveProgress = avgProgress,
                aggregateActiveSpeedLabel = DownloadsQueryProcessor.formatAggregateSpeed(totalSpeedBytes)
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DownloadSummary())

    val availablePlatforms: StateFlow<List<String>> = repository.allDownloads
        .map { list ->
            list.mapNotNull { it.platform }.filter { it.isNotBlank() }.distinct().sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = combine(
        repository.allDownloads,
        _statusFilter,
        _mediaTypeFilter,
        _platformFilter,
        _searchQuery,
        _sortOrder
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val list = args[0] as List<DownloadEntity>
        val status = args[1] as StatusFilter
        val media = args[2] as MediaTypeFilter
        val platform = args[3] as String
        val query = args[4] as String
        val sort = args[5] as DownloadSortOrder
        DownloadsQueryProcessor.filterAndSort(list, status, media, platform, query, sort)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshStorageIndicator()
    }

    fun refreshStorageIndicator() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val stat = StatFs(Environment.getDataDirectory().path)
                val freeBytes = stat.blockSizeLong * stat.availableBlocksLong
                _availableStorageText.value = FormatUtils.formatSize(freeBytes)
            }
        }
    }

    fun setStatusFilter(status: StatusFilter) {
        _statusFilter.value = status
    }

    fun setMediaTypeFilter(media: MediaTypeFilter) {
        _mediaTypeFilter.value = media
    }

    fun setPlatformFilter(platform: String) {
        _platformFilter.value = platform
    }

    fun setSortOrder(order: DownloadSortOrder) {
        _sortOrder.value = order
    }

    fun toggleGridView() {
        _isGridView.value = !_isGridView.value
    }

    fun setFilter(filter: FilterType) {
        _mediaTypeFilter.value = when (filter) {
            FilterType.ALL -> MediaTypeFilter.ALL
            FilterType.MUSIC -> MediaTypeFilter.AUDIO
            FilterType.VIDEO -> MediaTypeFilter.VIDEO
            FilterType.IMAGE -> MediaTypeFilter.IMAGE
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSelectionMode() {
        _isSelectionMode.value = !_isSelectionMode.value
        if (!_isSelectionMode.value) {
            _selectedIds.value = emptySet()
        }
    }

    fun toggleSelection(id: Long) {
        _selectedIds.value = if (_selectedIds.value.contains(id)) {
            _selectedIds.value - id
        } else {
            _selectedIds.value + id
        }
    }

    fun selectAll() {
        _selectedIds.value = downloads.value.map { it.id }.toSet()
    }

    fun deselectAll() {
        _selectedIds.value = emptySet()
    }

    fun pauseSelected() {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = _selectedIds.value
            val list = repository.allDownloads.first().filter {
                it.id in ids && (it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED)
            }
            val activeIds = list.map { it.id }.toSet()
            list.forEach { download -> downloadManager.cancelDownload(download.id) }
            repository.updateStatusBatch(activeIds, DownloadStatus.PAUSED)
        }
    }

    fun resumeSelected() {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = _selectedIds.value
            val list = repository.allDownloads.first().filter {
                it.id in ids && (it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELLED)
            }
            val resumableIds = list.map { it.id }.toSet()
            repository.updateStatusBatch(resumableIds, DownloadStatus.QUEUED)
            list.forEach { download -> downloadManager.enqueueDownload(download.id) }
        }
    }

    fun deleteSelected() {
        viewModelScope.launch(Dispatchers.IO) {
            val idsToDelete = _selectedIds.value
            val downloadsToDelete = repository.allDownloads.first().filter { it.id in idsToDelete }
            downloadsToDelete.forEach { download ->
                downloadManager.cancelDownload(download.id)
                StorageUtils.deleteFile(getApplication(), download.filePath)
            }
            repository.deleteByIds(idsToDelete)
            _selectedIds.value = emptySet()
            _isSelectionMode.value = false
            refreshStorageIndicator()
        }
    }

    fun onAction(download: DownloadEntity, action: String) {
        viewModelScope.launch(Dispatchers.IO) {
            when (action) {
                "PAUSE" -> {
                    downloadManager.cancelDownload(download.id)
                    repository.updateStatus(download.id, DownloadStatus.PAUSED)
                }
                "CANCEL" -> {
                    downloadManager.cancelDownload(download.id)
                    repository.updateStatus(download.id, DownloadStatus.CANCELLED)
                }
                "RESUME", "RETRY" -> {
                    repository.updateStatus(download.id, DownloadStatus.QUEUED)
                    downloadManager.enqueueDownload(download.id)
                }
                "DELETE" -> {
                    downloadManager.cancelDownload(download.id)
                    StorageUtils.deleteFile(getApplication(), download.filePath)
                    repository.delete(download)
                    refreshStorageIndicator()
                }
            }
        }
    }

    fun updateTitle(download: DownloadEntity, newTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (newTitle.isNotBlank()) {
                val newPath = StorageUtils.renameFile(getApplication(), download.filePath, newTitle)
                repository.update(download.copy(title = newTitle, filePath = newPath ?: download.filePath))
            }
        }
    }
}
