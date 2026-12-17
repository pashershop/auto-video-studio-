package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.database.GeneratedVideoEntity
import com.example.navigation.HomeRoute
import com.example.navigation.LibraryRoute
import com.example.navigation.SettingsRoute
import com.example.navigation.TemplatesRoute
import com.example.navigation.VideosRoute
import com.example.navigation.studioDestinations
import com.example.ui.StudioViewModel
import com.example.ui.components.VideoPreviewDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.IslamicStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: StudioViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            IslamicStudioTheme(darkTheme = settings.darkMode) {
                IslamicStudioScaffold(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun IslamicStudioScaffold(viewModel: StudioViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val contents by viewModel.contents.collectAsStateWithLifecycle()
    val approvedCount by viewModel.approvedContentCount.collectAsStateWithLifecycle()
    val unusedCount by viewModel.unusedContentCount.collectAsStateWithLifecycle()
    val pendingDraftCount by viewModel.pendingAiDraftCount.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val todayCount by viewModel.todayVideoCount.collectAsStateWithLifecycle()
    val recentLogs by viewModel.recentJobLogs.collectAsStateWithLifecycle()
    val renderProgress by viewModel.renderProgress.collectAsStateWithLifecycle()
    val isTestingAi by viewModel.isTestingAi.collectAsStateWithLifecycle()
    val isGeneratingDrafts by viewModel.isGeneratingDrafts.collectAsStateWithLifecycle()

    var previewVideo by remember { mutableStateOf<GeneratedVideoEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navigateToRoute: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        studioDestinations.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToRoute(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        studioDestinations.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier
                        .weight(1f)
                        .statusBarsPadding()
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            settings = settings,
                            todayCount = todayCount,
                            unusedLocalCount = unusedCount,
                            totalApprovedCount = approvedCount,
                            pendingDraftCount = pendingDraftCount,
                            recentVideos = videos,
                            recentLogs = recentLogs,
                            renderProgress = renderProgress,
                            onToggleAutomation = viewModel::toggleAutomation,
                            onGenerateNow = { viewModel.generateVideoNow() },
                            onDismissRenderStatus = viewModel::dismissRenderStatus,
                            onOpenLibrary = { navigateToRoute(LibraryRoute) },
                            onOpenVideos = { navigateToRoute(VideosRoute) },
                            onPlayVideo = { previewVideo = it }
                        )
                    }

                    composable<TemplatesRoute> {
                        TemplatesScreen(
                            templates = templates,
                            onSaveTemplate = viewModel::saveTemplate,
                            onSetDefaultTemplate = viewModel::setDefaultTemplate
                        )
                    }

                    composable<LibraryRoute> {
                        LibraryScreen(
                            contents = contents,
                            isGeneratingDrafts = isGeneratingDrafts,
                            aiEnabled = settings.aiEnabled,
                            onSaveContent = viewModel::saveContent,
                            onDeleteContent = viewModel::deleteContent,
                            onApproveDraft = viewModel::approveAiDraft,
                            onGenerateAiDrafts = viewModel::generateAiDrafts,
                            onRenderWithContent = { content ->
                                viewModel.generateVideoNow(content)
                                navigateToRoute(HomeRoute)
                            },
                            onResetUsedFlags = viewModel::resetUsedFlags,
                            onExportLibraryUri = viewModel::exportBackup,
                            onImportLibraryUri = viewModel::importBackup
                        )
                    }

                    composable<VideosRoute> {
                        VideosScreen(
                            videos = videos,
                            onPlayVideo = { previewVideo = it },
                            onExportToGallery = viewModel::exportToGallery,
                            onRegenerate = viewModel::regenerateVideo,
                            onDelete = viewModel::deleteVideo
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            settings = settings,
                            isTestingAi = isTestingAi,
                            onToggleAutomation = viewModel::toggleAutomation,
                            onUpdateScheduleTimes = viewModel::updateScheduleTimes,
                            onUpdateSourceMode = viewModel::updateContentSourceMode,
                            onUpdateAllowRepetition = viewModel::updateAllowRepetition,
                            onUpdateRequireAiApproval = viewModel::updateRequireAiApproval,
                            onUpdateDuration = viewModel::updateVideoDuration,
                            onUpdateQuality = viewModel::updateVideoQuality,
                            onUpdateFonts = viewModel::updateFonts,
                            onUpdateMusicUri = viewModel::updateBackgroundMusicUri,
                            onSaveAiConfig = viewModel::saveAiConfig,
                            onTestAiConnection = viewModel::testAiConnection,
                            onUpdateNotifications = viewModel::updateNotificationsEnabled,
                            onUpdateDarkMode = viewModel::updateDarkMode,
                            onExportBackupUri = viewModel::exportBackup,
                            onImportBackupUri = viewModel::importBackup
                        )
                    }
                }
            }
        }
    }

    previewVideo?.let { video ->
        VideoPreviewDialog(
            video = video,
            onDismiss = { previewVideo = null }
        )
    }
}
