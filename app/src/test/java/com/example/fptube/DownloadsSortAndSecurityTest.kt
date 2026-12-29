package br.com.fpagency.fptube

import br.com.fpagency.fptube.core.FormatUtils
import br.com.fpagency.fptube.data.DownloadEntity
import br.com.fpagency.fptube.data.DownloadStatus
import br.com.fpagency.fptube.ui.downloads.DownloadSortOrder
import br.com.fpagency.fptube.ui.downloads.DownloadsQueryProcessor
import br.com.fpagency.fptube.ui.downloads.MediaTypeFilter
import br.com.fpagency.fptube.ui.downloads.StatusFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadsSortAndSecurityTest {

    private val sample = listOf(
        DownloadEntity(
            id = 1, url = "https://example.com/1", title = "Zebra Video",
            platform = "VIMEO", downloadType = "video", totalSize = 500L,
            duration = "02:30", timestamp = 100L, status = DownloadStatus.COMPLETED
        ),
        DownloadEntity(
            id = 2, url = "https://example.com/2", title = "Alpha Audio",
            platform = "SOUNDCLOUD", downloadType = "audio", totalSize = 1500L,
            duration = "10:00", timestamp = 300L, status = DownloadStatus.DOWNLOADING
        ),
        DownloadEntity(
            id = 3, url = "https://example.com/3", title = "Middle Clip",
            platform = "INSTAGRAM", downloadType = "video", totalSize = 1000L,
            duration = "00:45", timestamp = 200L, status = DownloadStatus.FAILED
        )
    )

    @Test
    fun testSortOrdersAndCombinedFilters() {
        assertEquals(
            listOf(2L, 3L, 1L),
            DownloadsQueryProcessor.filterAndSort(sample, StatusFilter.ALL, MediaTypeFilter.ALL, "ALL", "", DownloadSortOrder.DATE_DESC).map { it.id }
        )
        assertEquals(
            listOf(1L, 3L, 2L),
            DownloadsQueryProcessor.filterAndSort(sample, StatusFilter.ALL, MediaTypeFilter.ALL, "ALL", "", DownloadSortOrder.DATE_ASC).map { it.id }
        )
        assertEquals(
            listOf(2L, 3L, 1L),
            DownloadsQueryProcessor.filterAndSort(sample, StatusFilter.ALL, MediaTypeFilter.ALL, "ALL", "", DownloadSortOrder.NAME_ASC).map { it.id }
        )
        assertEquals(
            listOf(2L, 3L, 1L),
            DownloadsQueryProcessor.filterAndSort(sample, StatusFilter.ALL, MediaTypeFilter.ALL, "ALL", "", DownloadSortOrder.SIZE_DESC).map { it.id }
        )
        assertEquals(
            listOf(2L, 1L, 3L),
            DownloadsQueryProcessor.filterAndSort(sample, StatusFilter.ALL, MediaTypeFilter.ALL, "ALL", "", DownloadSortOrder.DURATION_DESC).map { it.id }
        )
        assertEquals(
            listOf(3L, 2L, 1L),
            DownloadsQueryProcessor.filterAndSort(sample, StatusFilter.ALL, MediaTypeFilter.ALL, "ALL", "", DownloadSortOrder.PLATFORM_ASC).map { it.id }
        )
        assertEquals(
            listOf(2L),
            DownloadsQueryProcessor.filterAndSort(sample, StatusFilter.ACTIVE, MediaTypeFilter.AUDIO, "SOUNDCLOUD", "alpha", DownloadSortOrder.DATE_DESC).map { it.id }
        )
    }

    @Test
    fun testMainActivityRouteAllowlist() {
        assertEquals("downloads", MainActivity.sanitizeInitialRoute("downloads"))
        assertEquals("search", MainActivity.sanitizeInitialRoute("SEARCH"))
        assertEquals("settings", MainActivity.sanitizeInitialRoute(" settings "))
        assertNull(MainActivity.sanitizeInitialRoute("developer"))
        assertNull(MainActivity.sanitizeInitialRoute("evil://redirect"))
        assertNull(MainActivity.sanitizeInitialRoute(null))
    }

    @Test
    fun testFormatUtilsProgressPureMemoryNoDiskIo() {
        // Non-existent path must return empty string rather than touching filesystem
        assertEquals("", FormatUtils.formatSizeProgress(0L, 0L, 0, "/nonexistent/path/file.mp4"))
        assertEquals("512.00 KB / 1.00 MB", FormatUtils.formatSizeProgress(512L * 1024, 1024L * 1024, 50))
        assertEquals("02:05", FormatUtils.formatDurationSeconds(125))
        assertEquals("1:01:05", FormatUtils.formatDurationSeconds(3665))
        assertEquals(3665, FormatUtils.parseDurationToSeconds("1:01:05"))
        assertEquals("1.5 MB/s", DownloadsQueryProcessor.formatAggregateSpeed(1.5 * 1024 * 1024))
    }
}
