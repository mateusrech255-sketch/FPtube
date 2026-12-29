package br.com.fpagency.fptube.engine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.ArrayDeque
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates concurrent active downloads and enforces a global HTTP connection budget
 * so high concurrency settings (up to 50 simultaneous downloads) never spawn unbounded
 * sockets, threads, or file descriptors.
 */
@Singleton
class DownloadTransferCoordinator @Inject constructor() {

    companion object {
        const val MIN_CONCURRENT_DOWNLOADS = 1
        const val MAX_CONCURRENT_DOWNLOADS = 50
        const val MAX_GLOBAL_HTTP_CONNECTIONS = 24

        fun computeEffectiveConnectionsPerDownload(
            activeDownloads: Int,
            preferredMaxConnections: Int
        ): Int {
            val safeActive = activeDownloads.coerceAtLeast(1)
            val safePreferred = preferredMaxConnections.coerceAtLeast(1)
            return (MAX_GLOBAL_HTTP_CONNECTIONS / safeActive).coerceIn(1, safePreferred)
        }
    }

    private val mutex = Mutex()
    private val maxConcurrent = AtomicInteger(5)
    private var activeCount = 0
    private val activeDownloadIds = LinkedHashSet<Long>()
    private val waiters = ArrayDeque<Pair<Long, CompletableDeferred<Unit>>>()

    fun getMaxConcurrentDownloads(): Int = maxConcurrent.get()

    fun getActiveDownloadCount(): Int = synchronized(this) { activeCount }

    suspend fun updateMaxConcurrentDownloads(limit: Int) {
        val clamped = limit.coerceIn(MIN_CONCURRENT_DOWNLOADS, MAX_CONCURRENT_DOWNLOADS)
        maxConcurrent.set(clamped)
        drainWaiters()
    }

    /**
     * Suspends FIFO until a transfer slot is available, executes [block] with the
     * safe per-download segment connection cap, and always releases the slot cleanly.
     */
    suspend fun <T> withTransferSlot(
        downloadId: Long,
        preferredMaxConnections: Int = 6,
        block: suspend (effectiveMaxConnections: Int) -> T
    ): T {
        val waiter = acquireSlotOrWaiter(downloadId)
        if (waiter != null) {
            try {
                waiter.await()
            } catch (e: CancellationException) {
                removeWaiter(waiter)
                throw e
            }
        }

        val effectiveConnections = mutex.withLock {
            computeEffectiveConnectionsPerDownload(activeCount, preferredMaxConnections)
        }

        try {
            return block(effectiveConnections)
        } finally {
            releaseSlot(downloadId)
        }
    }

    private suspend fun acquireSlotOrWaiter(downloadId: Long): CompletableDeferred<Unit>? = mutex.withLock {
        if (activeCount < maxConcurrent.get()) {
            activeCount++
            activeDownloadIds.add(downloadId)
            return null
        }
        val deferred = CompletableDeferred<Unit>()
        waiters.addLast(downloadId to deferred)
        return deferred
    }

    private suspend fun removeWaiter(deferred: CompletableDeferred<Unit>) = mutex.withLock {
        val iterator = waiters.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().second === deferred) {
                iterator.remove()
                break
            }
        }
    }

    private suspend fun releaseSlot(downloadId: Long) {
        mutex.withLock {
            activeDownloadIds.remove(downloadId)
            activeCount = (activeCount - 1).coerceAtLeast(0)
            while (activeCount < maxConcurrent.get() && waiters.isNotEmpty()) {
                val (nextId, nextDeferred) = waiters.removeFirst()
                if (!nextDeferred.isCancelled && nextDeferred.complete(Unit)) {
                    activeCount++
                    activeDownloadIds.add(nextId)
                }
            }
        }
    }

    private suspend fun drainWaiters() = mutex.withLock {
        while (activeCount < maxConcurrent.get() && waiters.isNotEmpty()) {
            val (nextId, nextDeferred) = waiters.removeFirst()
            if (!nextDeferred.isCancelled && nextDeferred.complete(Unit)) {
                activeCount++
                activeDownloadIds.add(nextId)
            }
        }
    }
}
