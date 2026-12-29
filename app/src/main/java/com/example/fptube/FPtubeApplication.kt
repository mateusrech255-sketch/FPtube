package br.com.fpagency.fptube

import android.app.ActivityManager
import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import br.com.fpagency.fptube.core.AppLogger
import br.com.fpagency.fptube.data.DatabaseLogger
import br.com.fpagency.fptube.data.SettingsManager
import br.com.fpagency.fptube.engine.BandwidthController
import br.com.fpagency.fptube.engine.DownloadTransferCoordinator
import br.com.fpagency.fptube.engine.EngineDistributionPolicy
import br.com.fpagency.fptube.engine.EngineManager
import br.com.fpagency.fptube.engine.EnginePolicyHolder
import br.com.fpagency.fptube.engine.Platform
import br.com.fpagency.fptube.engine.PlatformDetector
import br.com.fpagency.fptube.engine.YoutubeDLConfig
import br.com.fpagency.fptube.update.AppUpdateManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import javax.inject.Inject

@HiltAndroidApp
class FPtubeApplication : Application(), Configuration.Provider, ImageLoaderFactory {

    @Inject
    lateinit var dbLogger: DatabaseLogger

    @Inject
    lateinit var engineManager: EngineManager

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var settingsManager: SettingsManager

    @Inject
    lateinit var transferCoordinator: DownloadTransferCoordinator

    @Inject
    lateinit var bandwidthController: BandwidthController

    @Inject
    lateinit var appUpdateManager: AppUpdateManager

    private val workExecutor by lazy { Executors.newFixedThreadPool(8) }

    override fun getWorkManagerConfiguration(): Configuration {
        return Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setExecutor(workExecutor)
            .build()
    }

    override fun newImageLoader(): ImageLoader {
        val isLowRam = (getSystemService(ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice ?: false
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (isLowRam) 0.10 else 0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(isLowRam)
            .crossfade(true)
            .build()
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        EnginePolicyHolder.configure(
            EngineDistributionPolicy(
                allowYouTube = BuildConfig.ALLOW_YOUTUBE,
                allowWatermarkRemoval = BuildConfig.ALLOW_WATERMARK_REMOVAL
            )
        )
        AppLogger.init(dbLogger)

        applicationScope.launch {
            launch {
                settingsManager.simultaneousDownloads.collectLatest { limit ->
                    transferCoordinator.updateMaxConcurrentDownloads(limit)
                }
            }
            launch {
                settingsManager.speedLimit.collectLatest { limitSetting ->
                    bandwidthController.updateGlobalLimitSetting(limitSetting)
                }
            }
            launch {
                appUpdateManager.checkForUpdate(force = false)
            }
            launch {
                br.com.fpagency.fptube.core.StorageAuditManager.performEmergencyCleanup(this@FPtubeApplication)
                // Pre-warm PlatformDetector & YoutubeDLConfig to eliminate first-tap latency
                PlatformDetector.detect("https://www.instagram.com/")
                YoutubeDLConfig.getUserAgent(Platform.INSTAGRAM)
                engineManager.initialize()
            }
        }
    }
}
