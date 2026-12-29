package br.com.fpagency.fptube.engine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class DownloadTransferCoordinatorTest {

    @Test
    fun testGlobalConnectionCapPreventsExplosionAt50Simultaneous() {
        assertEquals(6, DownloadTransferCoordinator.computeEffectiveConnectionsPerDownload(activeDownloads = 1, preferredMaxConnections = 6))
        assertEquals(6, DownloadTransferCoordinator.computeEffectiveConnectionsPerDownload(activeDownloads = 4, preferredMaxConnections = 6))
        assertEquals(4, DownloadTransferCoordinator.computeEffectiveConnectionsPerDownload(activeDownloads = 6, preferredMaxConnections = 6))
        assertEquals(2, DownloadTransferCoordinator.computeEffectiveConnectionsPerDownload(activeDownloads = 12, preferredMaxConnections = 6))
        assertEquals(1, DownloadTransferCoordinator.computeEffectiveConnectionsPerDownload(activeDownloads = 24, preferredMaxConnections = 6))
        assertEquals(1, DownloadTransferCoordinator.computeEffectiveConnectionsPerDownload(activeDownloads = 50, preferredMaxConnections = 6))
    }

    @Test
    fun testCoordinatorEnforcesConcurrencyLimitAndFifoOrdering() = runBlocking {
        val coordinator = DownloadTransferCoordinator()
        coordinator.updateMaxConcurrentDownloads(2)

        val currentActive = AtomicInteger(0)
        val peakActive = AtomicInteger(0)
        val gate = CompletableDeferred<Unit>()
        val startedOrder = mutableListOf<Long>()

        val jobs = (1L..4L).map { id ->
            async {
                coordinator.withTransferSlot(downloadId = id, preferredMaxConnections = 6) { _ ->
                    synchronized(startedOrder) { startedOrder.add(id) }
                    val nowActive = currentActive.incrementAndGet()
                    peakActive.updateAndGet { maxOf(it, nowActive) }
                    gate.await()
                    currentActive.decrementAndGet()
                }
            }
        }

        delay(120)
        assertEquals(2, currentActive.get())
        assertTrue(peakActive.get() <= 2)

        gate.complete(Unit)
        jobs.forEach { it.await() }

        assertEquals(0, coordinator.getActiveDownloadCount())
        assertEquals(2, peakActive.get())
        assertEquals(listOf(1L, 2L, 3L, 4L), startedOrder)
    }

    @Test
    fun testBandwidthControllerParsesAndUpdatesLimits() {
        val controller = BandwidthController()
        assertEquals(0L, controller.getGlobalLimitBytesPerSec())

        controller.updateGlobalLimitSetting("64 kbps")
        assertEquals(8_000L, controller.getGlobalLimitBytesPerSec())

        controller.updateGlobalLimitSetting("100 Mbps")
        assertEquals(12_500_000L, controller.getGlobalLimitBytesPerSec())

        controller.updateGlobalLimitSetting("Ilimitado")
        assertEquals(0L, controller.getGlobalLimitBytesPerSec())
    }
}
