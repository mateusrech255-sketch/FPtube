package br.com.fpagency.fptube.morphic.context

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

enum class MorphicWindowSizeClass {
    COMPACT,   // < 600dp width (phones portrait)
    MEDIUM,    // 600..839dp width (foldables, small tablets, phones landscape)
    EXPANDED;  // >= 840dp width (tablets, desktop)

    val isExpandedLayout: Boolean
        get() = this != COMPACT

    companion object {
        fun fromWidthDp(widthDp: Int): MorphicWindowSizeClass = when {
            widthDp < 600 -> COMPACT
            widthDp < 840 -> MEDIUM
            else -> EXPANDED
        }
    }
}

/**
 * Deterministic environmental and app state snapshot driving FP Morphic adaptations.
 * No AI/NPU is used for deterministic rule evaluation.
 */
@Immutable
data class MorphicContextState(
    val currentRoute: String = "search",
    val windowSizeClass: MorphicWindowSizeClass = MorphicWindowSizeClass.COMPACT,
    val isLandscape: Boolean = false,
    val activeDownloadsCount: Int = 0,
    val queuedDownloadsCount: Int = 0,
    val isPlaybackActive: Boolean = false,
    val isVideoFullscreen: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val thermalLevel: Int = 0,
    val isLowRamDevice: Boolean = false,
    val systemReduceMotion: Boolean = false,
    val ambientEnabled: Boolean = true,
    val ambientColor: Color? = null,
    val hapticsEnabled: Boolean = true
)

/**
 * Lightweight system environment observer. Register once at the root of the app
 * (never inside list items) so thermal/power-save/low-RAM signals stay fresh with near-zero cost.
 */
@Composable
fun rememberSystemEnvironmentContext(
    currentRoute: String = "search",
    activeDownloadsCount: Int = 0,
    queuedDownloadsCount: Int = 0,
    isPlaybackActive: Boolean = false,
    isVideoFullscreen: Boolean = false,
    ambientEnabled: Boolean = true,
    ambientColor: Color? = null,
    hapticsEnabled: Boolean = true
): MorphicContextState {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val windowSizeClass = MorphicWindowSizeClass.fromWidthDp(configuration.screenWidthDp)
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val appContext = remember(context) { context.applicationContext }
    val powerManager = remember(appContext) {
        appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    val isLowRamDevice = remember(appContext) {
        (appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice ?: false
    }
    val systemReduceMotion = remember(appContext) {
        runCatching {
            Settings.Global.getFloat(
                appContext.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    var isPowerSaveMode by remember(powerManager) {
        mutableStateOf(powerManager?.isPowerSaveMode ?: false)
    }
    var thermalLevel by remember(powerManager) {
        mutableIntStateOf(powerManager?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE)
    }

    DisposableEffect(appContext, powerManager) {
        val powerSaveReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                    isPowerSaveMode = powerManager?.isPowerSaveMode ?: false
                }
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(powerSaveReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            appContext.registerReceiver(powerSaveReceiver, filter)
        }

        val thermalListener = PowerManager.OnThermalStatusChangedListener { status ->
            thermalLevel = status
        }
        runCatching {
            powerManager?.addThermalStatusListener(thermalListener)
        }

        onDispose {
            runCatching { appContext.unregisterReceiver(powerSaveReceiver) }
            runCatching { powerManager?.removeThermalStatusListener(thermalListener) }
        }
    }

    return remember(
        currentRoute,
        windowSizeClass,
        isLandscape,
        activeDownloadsCount,
        queuedDownloadsCount,
        isPlaybackActive,
        isVideoFullscreen,
        isPowerSaveMode,
        thermalLevel,
        isLowRamDevice,
        systemReduceMotion,
        ambientEnabled,
        ambientColor,
        hapticsEnabled
    ) {
        MorphicContextState(
            currentRoute = currentRoute,
            windowSizeClass = windowSizeClass,
            isLandscape = isLandscape,
            activeDownloadsCount = activeDownloadsCount,
            queuedDownloadsCount = queuedDownloadsCount,
            isPlaybackActive = isPlaybackActive,
            isVideoFullscreen = isVideoFullscreen,
            isPowerSaveMode = isPowerSaveMode,
            thermalLevel = thermalLevel,
            isLowRamDevice = isLowRamDevice,
            systemReduceMotion = systemReduceMotion,
            ambientEnabled = ambientEnabled,
            ambientColor = ambientColor,
            hapticsEnabled = hapticsEnabled
        )
    }
}
