package br.com.fpagency.fptube.engine

import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Global thread-safe token-bucket rate limiter shared across all active downloads.
 * Dynamically updates when the user changes the speed limit in Settings
 * (`64 kbps`..`100 Mbps` or `Ilimitado`).
 */
@Singleton
class BandwidthController @Inject constructor() {

    private val limitBytesPerSec = AtomicLong(0L)
    private val lock = Any()
    private var windowStartMs = System.currentTimeMillis()
    private var bytesInWindow = 0L

    fun getGlobalLimitBytesPerSec(): Long = limitBytesPerSec.get()

    fun updateGlobalLimitBytesPerSec(bytesPerSec: Long) {
        val safeValue = bytesPerSec.coerceAtLeast(0L)
        limitBytesPerSec.set(safeValue)
        synchronized(lock) {
            windowStartMs = System.currentTimeMillis()
            bytesInWindow = 0L
        }
    }

    fun updateGlobalLimitSetting(limitSetting: String?) {
        updateGlobalLimitBytesPerSec(SegmentedDownloader.parseSpeedLimitBytesPerSec(limitSetting))
    }

    /**
     * Suspends the calling coroutine when the aggregate download rate exceeds
     * the configured global limit (never blocks OS threads).
     */
    suspend fun acquire(bytes: Int) {
        val currentLimit = limitBytesPerSec.get()
        if (currentLimit <= 0L || bytes <= 0) return

        var waitMs = 0L
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val elapsed = now - windowStartMs
            if (elapsed >= 1000L) {
                windowStartMs = now
                bytesInWindow = 0L
            }
            bytesInWindow += bytes
            if (bytesInWindow > currentLimit) {
                val expectedMs = (bytesInWindow * 1000L) / currentLimit
                waitMs = (expectedMs - elapsed).coerceIn(10L, 1000L)
            }
        }
        if (waitMs > 0L) {
            delay(waitMs)
        }
    }
}
