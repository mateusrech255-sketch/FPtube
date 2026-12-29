package br.com.fpagency.fptube.ui.main

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.fpagency.fptube.R
import br.com.fpagency.fptube.core.ui.R as UiR
import br.com.fpagency.fptube.data.DownloadEntity
import br.com.fpagency.fptube.diagnostic.DiagnosticScreen
import br.com.fpagency.fptube.morphic.navigation.MorphicBar
import br.com.fpagency.fptube.morphic.navigation.MorphicNavDestination
import br.com.fpagency.fptube.morphic.navigation.MorphicNavigationRail
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import br.com.fpagency.fptube.ui.about.compose.AboutScreen
import br.com.fpagency.fptube.ui.developer.compose.DeveloperScreen
import br.com.fpagency.fptube.ui.downloads.DownloadsScreen
import br.com.fpagency.fptube.ui.downloads.DownloadsViewModel
import br.com.fpagency.fptube.ui.legal.LegalContent
import br.com.fpagency.fptube.ui.legal.LegalScreen
import br.com.fpagency.fptube.ui.morphic.player.MorphicMiniPlayer
import br.com.fpagency.fptube.ui.morphic.player.MorphicPlaybackManager
import br.com.fpagency.fptube.ui.player.VideoPlayerActivity
import br.com.fpagency.fptube.ui.search.compose.SearchScreen
import br.com.fpagency.fptube.ui.settings.compose.SettingsScreen

sealed class Screen(val route: String, val labelRes: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    object Search : Screen("search", UiR.string.search, Icons.Outlined.Search, Icons.Filled.Search)
    object Downloads : Screen("downloads", UiR.string.downloads, Icons.Outlined.Download, Icons.Filled.Download)
    object Settings : Screen("settings", UiR.string.settings, Icons.Outlined.Settings, Icons.Filled.Settings)

    // Internal screens
    object About : Screen("about", UiR.string.about, Icons.Default.Info, Icons.Filled.Info)
    object Developer : Screen("developer", UiR.string.developer_mode, Icons.Default.BugReport, Icons.Filled.BugReport)
    object Diagnostic : Screen("diagnostic", UiR.string.diagnostic_panel, Icons.Default.Assessment, Icons.Filled.Assessment)
    object PrivacyPolicy : Screen("privacy_policy", UiR.string.privacy_policy, Icons.Default.Gavel, Icons.Filled.Gavel)
    object CopyrightPolicy : Screen("copyright_policy", UiR.string.copyright_policy, Icons.Default.Copyright, Icons.Filled.Copyright)
    object TermsOfService : Screen("terms_of_service", UiR.string.terms_of_service, Icons.Default.Description, Icons.Filled.Description)
    object LegalNotice : Screen("legal_notice", UiR.string.legal_notice, Icons.Default.Warning, Icons.Filled.Warning)
}

@Composable
fun MainScreen(
    playbackManager: MorphicPlaybackManager,
    seekIntervalSeconds: Int = 10,
    requestedRoute: String? = null,
    onRouteRequestConsumed: () -> Unit = {},
    downloadsViewModel: DownloadsViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val palette = MorphicTheme.colors
    val windowSizeClass = MorphicTheme.context.windowSizeClass

    val items = remember { listOf(Screen.Search, Screen.Downloads, Screen.Settings) }
    val summary by downloadsViewModel.summary.collectAsStateWithLifecycle()
    val playbackSession by playbackManager.sessionState.collectAsStateWithLifecycle()
    val playbackTimeline by playbackManager.timelineState.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevel = currentRoute in items.map { it.route }
    val selectedIndex = items.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    LaunchedEffect(requestedRoute) {
        if (!requestedRoute.isNullOrBlank()) {
            runCatching {
                navController.navigate(requestedRoute) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            onRouteRequestConsumed()
        }
    }

    val searchLabel = stringResource(UiR.string.search)
    val downloadsLabel = stringResource(UiR.string.downloads)
    val settingsLabel = stringResource(UiR.string.settings)
    val activeBadgeDesc = if (summary.activeCount > 0) {
        stringResource(UiR.string.morphic_nav_active_badge, summary.activeCount)
    } else null

    val destinations = remember(searchLabel, downloadsLabel, settingsLabel, summary.activeCount, activeBadgeDesc) {
        listOf(
            MorphicNavDestination(
                route = Screen.Search.route,
                label = searchLabel,
                icon = Screen.Search.icon,
                selectedIcon = Screen.Search.selectedIcon
            ),
            MorphicNavDestination(
                route = Screen.Downloads.route,
                label = downloadsLabel,
                icon = Screen.Downloads.icon,
                selectedIcon = Screen.Downloads.selectedIcon,
                badgeCount = summary.activeCount,
                badgeContentDescription = activeBadgeDesc
            ),
            MorphicNavDestination(
                route = Screen.Settings.route,
                label = settingsLabel,
                icon = Screen.Settings.icon,
                selectedIcon = Screen.Settings.selectedIcon
            )
        )
    }

    val onNavigateTopLevel: (MorphicNavDestination) -> Unit = { dest ->
        runCatching {
            navController.navigate(dest.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val onOpenDownloadPlayer: (DownloadEntity) -> Unit = { download ->
        val path = download.filePath
        if (!path.isNullOrBlank()) {
            playbackManager.playDownload(download)
            val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                putExtra(VideoPlayerActivity.EXTRA_USE_ACTIVE_SESSION, true)
                putExtra("VIDEO_PATH", path)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    val miniPlayerSlot: (@Composable () -> Unit)? = if (playbackSession.hasActiveMedia) {
        {
            MorphicMiniPlayer(
                session = playbackSession,
                progressProvider = { playbackTimeline.progressFraction },
                seekSeconds = seekIntervalSeconds,
                onExpand = {
                    val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                        putExtra(VideoPlayerActivity.EXTRA_USE_ACTIVE_SESSION, true)
                    }
                    runCatching { context.startActivity(intent) }
                },
                onTogglePlayPause = { playbackManager.togglePlayPause() },
                onSeekForward = { playbackManager.seekBy(seekIntervalSeconds * 1000L) },
                onClose = { playbackManager.stopAndClose() },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    } else null

    val navHostContent: @Composable (Modifier) -> Unit = { hostModifier ->
        NavHost(
            navController = navController,
            startDestination = requestedRoute ?: Screen.Search.route,
            modifier = hostModifier
        ) {
            composable(Screen.Search.route) {
                SearchScreen()
            }
            composable(Screen.Downloads.route) {
                DownloadsScreen(
                    viewModel = downloadsViewModel,
                    onPlayClick = onOpenDownloadPlayer,
                    onListenMiniPlayer = { download ->
                        playbackManager.playDownload(download)
                    }
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onAboutClick = { navController.navigate(Screen.About.route) },
                    onDiagnosticClick = { navController.navigate(Screen.Diagnostic.route) }
                )
            }
            composable(Screen.About.route) {
                AboutScreen(
                    onBackClick = { navController.popBackStack() },
                    onVersionClick = { navController.navigate(Screen.Developer.route) },
                    onPrivacyClick = { navController.navigate(Screen.PrivacyPolicy.route) },
                    onCopyrightClick = { navController.navigate(Screen.CopyrightPolicy.route) },
                    onTermsClick = { navController.navigate(Screen.TermsOfService.route) },
                    onLegalNoticeClick = { navController.navigate(Screen.LegalNotice.route) }
                )
            }
            composable(Screen.Developer.route) {
                DeveloperScreen(onBackClick = { navController.popBackStack() })
            }
            composable(Screen.Diagnostic.route) {
                DiagnosticScreen(onBackClick = { navController.popBackStack() })
            }
            composable(Screen.PrivacyPolicy.route) {
                LegalScreen(
                    title = stringResource(UiR.string.privacy_policy),
                    content = LegalContent.PRIVACY_POLICY,
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable(Screen.CopyrightPolicy.route) {
                LegalScreen(
                    title = stringResource(UiR.string.copyright_policy),
                    content = LegalContent.COPYRIGHT_POLICY,
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable(Screen.TermsOfService.route) {
                LegalScreen(
                    title = stringResource(UiR.string.terms_of_service),
                    content = LegalContent.TERMS_OF_SERVICE,
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable(Screen.LegalNotice.route) {
                LegalScreen(
                    title = stringResource(UiR.string.legal_notice),
                    content = LegalContent.LEGAL_NOTICE,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }

    if (windowSizeClass.isExpandedLayout) {
        // Adaptive tablet/foldable/landscape layout: vertical MorphicNavigationRail + main workspace
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.canvas)
        ) {
            if (isTopLevel) {
                MorphicNavigationRail(
                    destinations = destinations,
                    selectedIndex = selectedIndex,
                    onSelect = onNavigateTopLevel,
                    headerContent = {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MorphicTheme.shapes.smShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            colorResource(id = R.color.logo_start),
                                            colorResource(id = R.color.logo_end)
                                        )
                                    )
                                )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = stringResource(UiR.string.app_name),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    navHostContent(Modifier.fillMaxSize())
                }
                if (isTopLevel && miniPlayerSlot != null) {
                    Box(modifier = Modifier.padding(bottom = 8.dp)) {
                        miniPlayerSlot()
                    }
                }
            }
        }
    } else {
        Scaffold(
            containerColor = palette.canvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevel) {
                    MorphicBar(
                        destinations = destinations,
                        selectedIndex = selectedIndex,
                        onSelect = onNavigateTopLevel,
                        activeDownloadProgressProvider = {
                            if (summary.activeCount > 0) summary.averageActiveProgress else 0f
                        },
                        miniPlayerContent = miniPlayerSlot
                    )
                }
            }
        ) { innerPadding ->
            navHostContent(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    }
}
