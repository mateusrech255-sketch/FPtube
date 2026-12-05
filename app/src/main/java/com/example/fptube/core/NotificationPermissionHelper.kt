package br.com.fpagency.fptube.core

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import br.com.fpagency.fptube.core.ui.R as UiR
import br.com.fpagency.fptube.data.SettingsManager
import kotlinx.coroutines.launch

/**
 * Solicita POST_NOTIFICATIONS apenas no momento do primeiro download (just-in-time),
 * explicando a finalidade e permitindo que o download continue normalmente mesmo se negado.
 */
@Composable
fun rememberNotificationPermissionGate(
    settingsManager: SettingsManager
): (onProceed: () -> Unit) -> Unit {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val promptShown by settingsManager.notificationPromptShown.collectAsState(initial = false)

    var showRationaleDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        coroutineScope.launch {
            settingsManager.updateNotificationPromptShown(true)
        }
        val action = pendingAction
        pendingAction = null
        action?.invoke()
    }

    if (showRationaleDialog) {
        AlertDialog(
            onDismissRequest = {
                showRationaleDialog = false
                coroutineScope.launch {
                    settingsManager.updateNotificationPromptShown(true)
                }
                val action = pendingAction
                pendingAction = null
                action?.invoke()
            },
            title = { Text(stringResource(UiR.string.notif_permission_title)) },
            text = { Text(stringResource(UiR.string.notif_permission_rationale)) },
            confirmButton = {
                Button(onClick = {
                    showRationaleDialog = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        val action = pendingAction
                        pendingAction = null
                        action?.invoke()
                    }
                }) {
                    Text(stringResource(UiR.string.notif_permission_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRationaleDialog = false
                    coroutineScope.launch {
                        settingsManager.updateNotificationPromptShown(true)
                    }
                    val action = pendingAction
                    pendingAction = null
                    action?.invoke()
                }) {
                    Text(stringResource(UiR.string.notif_permission_not_now))
                }
            }
        )
    }

    return { onProceed ->
        val needsPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !promptShown

        if (needsPrompt) {
            pendingAction = onProceed
            showRationaleDialog = true
        } else {
            onProceed()
        }
    }
}
