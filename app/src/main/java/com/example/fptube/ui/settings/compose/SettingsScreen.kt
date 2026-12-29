package br.com.fpagency.fptube.ui.settings.compose

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.fpagency.fptube.BuildConfig
import br.com.fpagency.fptube.core.ui.R
import br.com.fpagency.fptube.morphic.components.MorphicBadge
import br.com.fpagency.fptube.morphic.components.MorphicChip
import br.com.fpagency.fptube.morphic.components.MorphicCompactButton
import br.com.fpagency.fptube.morphic.components.MorphicDialog
import br.com.fpagency.fptube.morphic.components.MorphicSearchBar
import br.com.fpagency.fptube.morphic.components.MorphicSectionHeader
import br.com.fpagency.fptube.morphic.components.MorphicSettingRow
import br.com.fpagency.fptube.morphic.components.MorphicSlider
import br.com.fpagency.fptube.morphic.components.MorphicSurface
import br.com.fpagency.fptube.morphic.components.MorphicSwitch
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onAboutClick: () -> Unit,
    onDiagnosticClick: () -> Unit
) {
    val palette = MorphicTheme.colors
    val activeTier = MorphicTheme.quality
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val simultaneousDownloads by viewModel.simultaneousDownloads.collectAsStateWithLifecycle()
    val speedLimit by viewModel.speedLimit.collectAsStateWithLifecycle()
    val qualityMode by viewModel.qualityMode.collectAsStateWithLifecycle()
    val showProgressNotification by viewModel.showProgressNotification.collectAsStateWithLifecycle()
    val showCompletedNotification by viewModel.showCompletedNotification.collectAsStateWithLifecycle()
    val defaultDownloadType by viewModel.defaultDownloadType.collectAsStateWithLifecycle()
    val audioQuality by viewModel.audioQuality.collectAsStateWithLifecycle()
    val downloadLocationUri by viewModel.downloadLocationUri.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()

    val morphicQualityMode by viewModel.morphicQualityMode.collectAsStateWithLifecycle()
    val morphicMotionIntensity by viewModel.morphicMotionIntensity.collectAsStateWithLifecycle()
    val ambientLightingEnabled by viewModel.ambientLightingEnabled.collectAsStateWithLifecycle()
    val reduceMotionEnabled by viewModel.reduceMotionEnabled.collectAsStateWithLifecycle()
    val highContrastEnabled by viewModel.highContrastEnabled.collectAsStateWithLifecycle()
    val hapticFeedbackEnabled by viewModel.hapticFeedbackEnabled.collectAsStateWithLifecycle()

    val defaultPlaybackSpeed by viewModel.defaultPlaybackSpeed.collectAsStateWithLifecycle()
    val resumePlaybackEnabled by viewModel.resumePlaybackEnabled.collectAsStateWithLifecycle()
    val seekIntervalSeconds by viewModel.seekIntervalSeconds.collectAsStateWithLifecycle()
    val autoMiniPlayerEnabled by viewModel.autoMiniPlayerEnabled.collectAsStateWithLifecycle()

    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showPlatformsDialog by rememberSaveable { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            viewModel.updateDownloadLocationUri(treeUri.toString())
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshLanguage()
    }

    val speedLimits = remember {
        listOf(
            "64 kbps", "128 kbps", "256 kbps", "512 kbps",
            "1 Mbps", "2 Mbps", "5 Mbps", "10 Mbps",
            "20 Mbps", "50 Mbps", "100 Mbps", "Ilimitado"
        )
    }

    val systemDefaultLabel = stringResource(R.string.system_default)
    val supportedLanguageCodes = remember {
        listOf(
            "System", "pt", "en", "es", "fr", "de", "it", "ru", "ja", "zh-CN", "zh-TW",
            "ar", "hi", "ko", "tr", "pl", "nl", "vi", "id", "th", "he",
            "sv", "uk", "el", "cs", "ro", "hu", "da", "fi", "no", "sk"
        )
    }
    val languageOptions = remember(systemDefaultLabel) {
        supportedLanguageCodes.map { code ->
            if (code == "System") {
                code to systemDefaultLabel
            } else {
                val nativeName = runCatching {
                    val locale = Locale.forLanguageTag(code)
                    val name = locale.getDisplayName(locale)
                    if (name.isNotEmpty()) name.replaceFirstChar { it.uppercase(locale) } else code
                }.getOrDefault(code)
                code to nativeName
            }
        }
    }

    val currentLanguageName = languageOptions.find { (code, _) ->
        code == appLanguage || (code != "System" && appLanguage.startsWith(code))
    }?.second ?: if (appLanguage == "System" || appLanguage.isEmpty()) systemDefaultLabel else appLanguage

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.settings),
            style = MorphicTheme.typography.displayLarge,
            color = palette.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // 1. APPEARANCE
        MorphicSectionHeader(stringResource(R.string.appearance_header))
        MorphicSurface(material = MorphicMaterialType.SATIN, shape = MorphicTheme.shapes.lgShape) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MorphicSettingRow(
                    title = stringResource(R.string.app_theme),
                    description = themeMode,
                    icon = Icons.Outlined.Palette
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Sistema" to stringResource(R.string.theme_system),
                        "Claro" to stringResource(R.string.theme_light),
                        "Escuro" to stringResource(R.string.theme_dark),
                        "AMOLED" to stringResource(R.string.theme_amoled)
                    ).forEach { (key, label) ->
                        MorphicChip(
                            label = label,
                            selected = themeMode == key,
                            onClick = { viewModel.updateThemeMode(key) }
                        )
                    }
                }

                HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))

                MorphicSettingRow(
                    title = stringResource(R.string.morphic_quality_title),
                    description = stringResource(R.string.morphic_quality_effective, activeTier.name),
                    icon = Icons.Outlined.AutoAwesome
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Auto" to stringResource(R.string.morphic_quality_auto),
                        "Essential" to stringResource(R.string.morphic_quality_essential),
                        "Balanced" to stringResource(R.string.morphic_quality_balanced),
                        "Advanced" to stringResource(R.string.morphic_quality_advanced),
                        "Ultra" to stringResource(R.string.morphic_quality_ultra)
                    ).forEach { (key, label) ->
                        MorphicChip(
                            label = label,
                            selected = morphicQualityMode == key,
                            onClick = { viewModel.updateMorphicQualityMode(key) }
                        )
                    }
                }

                HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))

                MorphicSettingRow(
                    title = stringResource(R.string.morphic_motion_intensity),
                    description = morphicMotionIntensity,
                    icon = Icons.Outlined.Tune
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Padrão" to stringResource(R.string.motion_standard),
                        "Suave" to stringResource(R.string.motion_gentle),
                        "Reduzida" to stringResource(R.string.motion_reduced)
                    ).forEach { (key, label) ->
                        MorphicChip(
                            label = label,
                            selected = morphicMotionIntensity == key,
                            onClick = { viewModel.updateMorphicMotionIntensity(key) }
                        )
                    }
                }

                HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))

                MorphicSettingRow(
                    title = stringResource(R.string.morphic_ambient_lighting),
                    description = stringResource(R.string.morphic_ambient_desc),
                    icon = Icons.Outlined.Visibility,
                    trailingContent = {
                        MorphicSwitch(
                            checked = ambientLightingEnabled,
                            onCheckedChange = { viewModel.updateAmbientLightingEnabled(it) }
                        )
                    }
                )
            }
        }

        // 2. DOWNLOADS & STORAGE
        MorphicSectionHeader(stringResource(R.string.downloads))
        MorphicSurface(material = MorphicMaterialType.SATIN, shape = MorphicTheme.shapes.lgShape) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MorphicSlider(
                    title = stringResource(R.string.simultaneous_downloads),
                    value = simultaneousDownloads.toFloat(),
                    onValueChange = { viewModel.updateSimultaneousDownloads(it.toInt()) },
                    valueRange = 1f..50f,
                    steps = 48,
                    valueDisplay = simultaneousDownloads.toString(),
                    supportingText = stringResource(R.string.simultaneous_capped_note)
                )

                MorphicSlider(
                    title = stringResource(R.string.speed_limit),
                    value = speedLimits.indexOf(speedLimit).coerceAtLeast(0).toFloat(),
                    onValueChange = { viewModel.updateSpeedLimit(speedLimits[it.toInt()]) },
                    valueRange = 0f..(speedLimits.size - 1).toFloat(),
                    steps = speedLimits.size - 2,
                    valueDisplay = speedLimit
                )

                HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))

                Text(
                    text = stringResource(R.string.quality_mode),
                    style = MorphicTheme.typography.titleSmall,
                    color = palette.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Perguntar sempre" to stringResource(R.string.quality_ask),
                        "Automático" to stringResource(R.string.quality_auto),
                        "Sempre máxima" to stringResource(R.string.quality_max)
                    ).forEach { (key, label) ->
                        MorphicChip(
                            label = label,
                            selected = qualityMode == key,
                            onClick = { viewModel.updateQualityMode(key) }
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.download_type),
                    style = MorphicTheme.typography.titleSmall,
                    color = palette.onSurface,
                    modifier = Modifier.padding(top = 6.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Vídeo" to stringResource(R.string.video_format),
                        "Áudio" to stringResource(R.string.audio_format)
                    ).forEach { (key, label) ->
                        MorphicChip(
                            label = label,
                            selected = defaultDownloadType.equals(key, ignoreCase = true),
                            onClick = { viewModel.updateDefaultDownloadType(key) }
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.audio_quality),
                    style = MorphicTheme.typography.titleSmall,
                    color = palette.onSurface,
                    modifier = Modifier.padding(top = 6.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "M4A rápido (128 kbps)" to stringResource(R.string.audio_quality_fast_m4a),
                        "M4A alta (192 kbps)" to stringResource(R.string.audio_quality_high_m4a),
                        "Melhor áudio disponível" to stringResource(R.string.audio_quality_best)
                    ).forEach { (key, label) ->
                        MorphicChip(
                            label = label,
                            selected = audioQuality == key,
                            onClick = { viewModel.updateAudioQuality(key) }
                        )
                    }
                }

                HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))

                MorphicSettingRow(
                    title = stringResource(R.string.download_location),
                    description = if (downloadLocationUri.isNullOrBlank()) {
                        stringResource(R.string.folder_default_mediastore)
                    } else {
                        stringResource(R.string.folder_custom_saf)
                    },
                    icon = Icons.Filled.Folder,
                    onClick = { folderPickerLauncher.launch(null) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MorphicCompactButton(
                        text = stringResource(R.string.select_folder),
                        onClick = { folderPickerLauncher.launch(null) }
                    )
                    if (!downloadLocationUri.isNullOrBlank()) {
                        MorphicCompactButton(
                            text = stringResource(R.string.reset_default_folder),
                            isSecondary = true,
                            onClick = { viewModel.updateDownloadLocationUri(null) }
                        )
                    }
                }

                HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))

                MorphicSettingRow(
                    title = stringResource(R.string.show_progress_notification),
                    trailingContent = {
                        MorphicSwitch(
                            checked = showProgressNotification,
                            onCheckedChange = { viewModel.updateShowProgressNotification(it) }
                        )
                    }
                )
                MorphicSettingRow(
                    title = stringResource(R.string.show_completed_notification),
                    trailingContent = {
                        MorphicSwitch(
                            checked = showCompletedNotification,
                            onCheckedChange = { viewModel.updateShowCompletedNotification(it) }
                        )
                    }
                )
            }
        }

        // 3. PLAYBACK
        MorphicSectionHeader(stringResource(R.string.playback_header))
        MorphicSurface(material = MorphicMaterialType.SATIN, shape = MorphicTheme.shapes.lgShape) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MorphicSettingRow(
                    title = stringResource(R.string.default_playback_speed),
                    description = "${defaultPlaybackSpeed}x",
                    icon = Icons.Outlined.Speed
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        MorphicChip(
                            label = "${spd}x",
                            selected = defaultPlaybackSpeed == spd,
                            onClick = { viewModel.updateDefaultPlaybackSpeed(spd) }
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.seek_interval_title),
                    style = MorphicTheme.typography.titleSmall,
                    color = palette.onSurface,
                    modifier = Modifier.padding(top = 6.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15).forEach { sec ->
                        MorphicChip(
                            label = "${sec}s",
                            selected = seekIntervalSeconds == sec,
                            onClick = { viewModel.updateSeekIntervalSeconds(sec) }
                        )
                    }
                }

                HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))

                MorphicSettingRow(
                    title = stringResource(R.string.resume_playback_title),
                    description = stringResource(R.string.resume_playback_desc),
                    trailingContent = {
                        MorphicSwitch(
                            checked = resumePlaybackEnabled,
                            onCheckedChange = { viewModel.updateResumePlaybackEnabled(it) }
                        )
                    }
                )
                MorphicSettingRow(
                    title = stringResource(R.string.auto_miniplayer_title),
                    description = stringResource(R.string.auto_miniplayer_desc),
                    trailingContent = {
                        MorphicSwitch(
                            checked = autoMiniPlayerEnabled,
                            onCheckedChange = { viewModel.updateAutoMiniPlayerEnabled(it) }
                        )
                    }
                )
            }
        }

        // 4. ACCESSIBILITY
        MorphicSectionHeader(stringResource(R.string.accessibility_header))
        MorphicSurface(material = MorphicMaterialType.SATIN, shape = MorphicTheme.shapes.lgShape) {
            Column(modifier = Modifier.padding(14.dp)) {
                MorphicSettingRow(
                    title = stringResource(R.string.reduce_motion_title),
                    description = stringResource(R.string.reduce_motion_desc),
                    icon = Icons.Outlined.Tune,
                    trailingContent = {
                        MorphicSwitch(
                            checked = reduceMotionEnabled,
                            onCheckedChange = { viewModel.updateReduceMotionEnabled(it) }
                        )
                    }
                )
                MorphicSettingRow(
                    title = stringResource(R.string.high_contrast_title),
                    description = stringResource(R.string.high_contrast_desc),
                    icon = Icons.Outlined.Contrast,
                    trailingContent = {
                        MorphicSwitch(
                            checked = highContrastEnabled,
                            onCheckedChange = { viewModel.updateHighContrastEnabled(it) }
                        )
                    }
                )
                MorphicSettingRow(
                    title = stringResource(R.string.haptic_feedback_title),
                    description = stringResource(R.string.haptic_feedback_desc),
                    icon = Icons.Outlined.Vibration,
                    trailingContent = {
                        MorphicSwitch(
                            checked = hapticFeedbackEnabled,
                            onCheckedChange = { viewModel.updateHapticFeedbackEnabled(it) }
                        )
                    }
                )
            }
        }

        // 5. LANGUAGE
        MorphicSectionHeader(stringResource(R.string.interface_language))
        MorphicSurface(material = MorphicMaterialType.SATIN, shape = MorphicTheme.shapes.lgShape) {
            Box(modifier = Modifier.padding(8.dp)) {
                MorphicSettingRow(
                    title = stringResource(R.string.app_language),
                    description = currentLanguageName,
                    icon = Icons.Outlined.Translate,
                    onClick = { showLanguageDialog = true }
                )
            }
        }

        // 6. PRIVACY & DIAGNOSTICS
        MorphicSectionHeader(stringResource(R.string.privacy_header))
        MorphicSurface(material = MorphicMaterialType.CARBON, shape = MorphicTheme.shapes.lgShape) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = palette.statusCompleted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.privacy_summary_card),
                        style = MorphicTheme.typography.bodyMedium,
                        color = palette.onSurface
                    )
                }
                HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))
                val cleanTemplate = stringResource(R.string.clean_temp_done)
                MorphicSettingRow(
                    title = stringResource(R.string.clean_temp_cache),
                    icon = Icons.Outlined.CleaningServices,
                    onClick = {
                        viewModel.cleanTempCache { freed ->
                            Toast.makeText(
                                context,
                                String.format(cleanTemplate, freed),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
                MorphicSettingRow(
                    title = stringResource(R.string.diagnostic_panel),
                    icon = Icons.Outlined.Assessment,
                    onClick = onDiagnosticClick
                )
                MorphicSettingRow(
                    title = stringResource(R.string.supported_platforms),
                    description = stringResource(R.string.supported_platforms_desc),
                    icon = Icons.Outlined.CheckCircle,
                    onClick = { showPlatformsDialog = true }
                )
            }
        }

        // 7. ABOUT & SUPPORT
        MorphicSectionHeader(stringResource(R.string.support_header))
        MorphicSurface(material = MorphicMaterialType.SATIN, shape = MorphicTheme.shapes.lgShape) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                        style = MorphicTheme.typography.monoMetric,
                        color = palette.onSurfaceMuted
                    )
                    MorphicBadge(
                        text = stringResource(
                            if (BuildConfig.ALLOW_YOUTUBE) R.string.edition_foss else R.string.edition_play
                        ),
                        containerColor = palette.primaryContainer,
                        contentColor = palette.onPrimaryContainer
                    )
                }
                MorphicSettingRow(
                    title = stringResource(R.string.about_fptube),
                    description = stringResource(R.string.fp_agency_credits),
                    icon = Icons.Outlined.Info,
                    onClick = onAboutClick
                )
                MorphicSettingRow(
                    title = stringResource(R.string.app_page),
                    icon = Icons.Outlined.Language,
                    onClick = { runCatching { uriHandler.openUri("https://fpagency.com.br/fptube") } }
                )
                MorphicSettingRow(
                    title = stringResource(R.string.contact_us),
                    icon = Icons.Outlined.SupportAgent,
                    onClick = { runCatching { uriHandler.openUri("https://wa.me/message/3YJWHJM7UOR6C1") } }
                )
                MorphicSettingRow(
                    title = stringResource(R.string.monetize),
                    icon = Icons.Outlined.MonetizationOn,
                    onClick = { runCatching { uriHandler.openUri("https://fpagency.com.br/monetize") } }
                )
                MorphicSettingRow(
                    title = stringResource(R.string.learning_to_edit),
                    icon = Icons.Outlined.School,
                    onClick = { runCatching { uriHandler.openUri("https://fpagency.com.br/treinamento") } }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }

    if (showLanguageDialog) {
        var searchFilter by rememberSaveable { mutableStateOf("") }
        val filteredOptions = remember(searchFilter, languageOptions) {
            if (searchFilter.isBlank()) languageOptions
            else languageOptions.filter { (code, label) ->
                label.contains(searchFilter, ignoreCase = true) || code.contains(searchFilter, ignoreCase = true)
            }
        }
        MorphicDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.select_language)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    MorphicSearchBar(
                        query = searchFilter,
                        onQueryChange = { searchFilter = it },
                        placeholder = stringResource(R.string.search),
                        clearContentDescription = stringResource(R.string.clear),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        filteredOptions.forEach { (code, label) ->
                            val isSelected = (code == "System" && (appLanguage == "System" || appLanguage.isEmpty())) ||
                                (code != "System" && (appLanguage == code || appLanguage.startsWith(code)))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MorphicTheme.shapes.smShape)
                                    .clickable(role = Role.RadioButton) {
                                        viewModel.updateLanguage(code)
                                        showLanguageDialog = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = isSelected, onClick = null)
                                Text(
                                    text = label,
                                    style = MorphicTheme.typography.bodyLarge,
                                    color = palette.onSurface,
                                    modifier = Modifier.padding(start = 10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showPlatformsDialog) {
        val platforms = remember {
            buildList {
                if (BuildConfig.ALLOW_YOUTUBE) {
                    add("YouTube (Vídeos, Shorts, Live)")
                }
                addAll(
                    listOf(
                        "TikTok",
                        "Instagram (Reels, Posts, Stories)",
                        "Facebook (Watch, Reels, Vídeos)",
                        "Twitter / X",
                        "Snapchat (Spotlight)",
                        "Pinterest",
                        "SoundCloud",
                        "Dailymotion",
                        "Vimeo",
                        "Reddit",
                        "Twitch (VODs, Clips)",
                        "Bluesky",
                        "VK (Vkontakte)",
                        "OK.ru (Odnoklassniki)",
                        "Telegram (Links públicos)",
                        "Kwai",
                        "Threads",
                        "SnackVideo"
                    )
                )
            }
        }
        MorphicDialog(
            onDismissRequest = { showPlatformsDialog = false },
            title = { Text(stringResource(R.string.compatible_platforms_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = stringResource(R.string.compatible_platforms_desc),
                        style = MorphicTheme.typography.bodyMedium,
                        color = palette.onSurfaceMuted,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    platforms.forEach { platform ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = platform,
                                style = MorphicTheme.typography.bodyMedium,
                                color = palette.onSurface,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = palette.outline)
                    Text(
                        text = stringResource(R.string.drm_warning),
                        style = MorphicTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.statusError
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlatformsDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}
