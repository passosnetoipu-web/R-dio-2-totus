package com.example

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.BroadcastStatus
import com.example.service.RadioBroadcastService
import com.example.ui.components.MiniBroadcastBar
import com.example.ui.navigation.RadioDestination
import com.example.ui.screens.DjVoiceStudioScreen
import com.example.ui.screens.HomeConsoleScreen
import com.example.ui.screens.LibraryAndSourcesScreen
import com.example.ui.screens.MixerScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextPewter
import com.example.ui.theme.TotusTuusRadioTheme
import com.example.ui.viewmodel.RadioViewModel
import com.google.common.util.concurrent.ListenableFuture

class MainActivity : ComponentActivity() {

    private val viewModel: RadioViewModel by viewModels()
    private var controllerFuture: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            TotusTuusRadioTheme {
                // Request POST_NOTIFICATIONS on Android 13+ for foreground playback controls
                val notifLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { /* User may allow or deny; playback still works */ }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                TotusTuusRadioApp(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching {
            val sessionToken = SessionToken(this, ComponentName(this, RadioBroadcastService::class.java))
            controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        }
    }

    override fun onStop() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onStop()
    }
}

@Composable
fun TotusTuusRadioApp(viewModel: RadioViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val runtime by viewModel.runtime.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val externalSources by viewModel.externalSources.collectAsStateWithLifecycle()
    val voiceClips by viewModel.voiceClips.collectAsStateWithLifecycle()
    val djScripts by viewModel.djScripts.collectAsStateWithLifecycle()
    val scheduleItems by viewModel.scheduleItems.collectAsStateWithLifecycle()
    val audioOutputs by viewModel.audioOutputs.collectAsStateWithLifecycle()
    val activeOutput by viewModel.activeAudioOutput.collectAsStateWithLifecycle()
    val ttsReady by viewModel.ttsReady.collectAsStateWithLifecycle()
    val ttsStatus by viewModel.ttsStatusMessage.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val recordingElapsedMs by viewModel.recordingElapsedMs.collectAsStateWithLifecycle()
    val recordingWaveform by viewModel.recordingWaveform.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(RadioDestination.CONSOLE) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.uiMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = SurfaceCard,
                        contentColor = TextIvory,
                        actionColor = GoldBright
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    Column(modifier = Modifier.background(SurfaceDark)) {
                        if (currentDestination != RadioDestination.CONSOLE) {
                            MiniBroadcastBar(
                                runtime = runtime,
                                onTogglePlay = {
                                    val isPlaying = runtime.status == BroadcastStatus.PLAYING ||
                                        runtime.status == BroadcastStatus.ANNOUNCING
                                    if (isPlaying) viewModel.pauseRadio() else viewModel.startRadio()
                                },
                                onNext = viewModel::nextTrack,
                                onOpenConsole = { currentDestination = RadioDestination.CONSOLE },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        NavigationBar(
                            containerColor = SurfaceDark,
                            contentColor = TextPewter,
                            tonalElevation = 0.dp
                        ) {
                            RadioDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.labelPt
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.labelPt,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = GoldBright,
                                        selectedTextColor = GoldBright,
                                        indicatorColor = GoldContainer,
                                        unselectedIconColor = TextPewter,
                                        unselectedTextColor = TextPewter
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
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
                if (useRail) {
                    NavigationRail(
                        containerColor = SurfaceDark,
                        contentColor = TextPewter,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        RadioDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelPt
                                    )
                                },
                                label = { Text(dest.labelPt, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = GoldBright,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = GoldContainer,
                                    unselectedIconColor = TextPewter,
                                    unselectedTextColor = TextPewter
                                ),
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)

                    when (currentDestination) {
                        RadioDestination.CONSOLE -> HomeConsoleScreen(
                            prefs = prefs,
                            runtime = runtime,
                            trackCount = tracks.size,
                            quickVinheta = voiceClips.firstOrNull(),
                            onStartRadio = viewModel::startRadio,
                            onPauseRadio = viewModel::pauseRadio,
                            onStopRadio = viewModel::stopRadio,
                            onNextTrack = viewModel::nextTrack,
                            onPreviousTrack = viewModel::previousTrack,
                            onSeekTo = viewModel::seekTo,
                            onMasterVolumeChange = viewModel::setMasterVolume,
                            onOperationModeChange = viewModel::setOperationMode,
                            onSwitchDj = viewModel::setActiveDj,
                            onTriggerDjNow = viewModel::triggerDjNow,
                            onPlayQuickVinheta = viewModel::playVoiceClipNow,
                            onOpenSettings = { showSettingsSheet = true },
                            onOpenOutputSettings = { currentDestination = RadioDestination.MIXER },
                            modifier = contentModifier
                        )
                        RadioDestination.LIBRARY -> LibraryAndSourcesScreen(
                            prefs = prefs,
                            tracks = tracks,
                            playlists = playlists,
                            externalSources = externalSources,
                            selectedGenre = selectedGenre,
                            searchQuery = searchQuery,
                            onGenreChange = viewModel::setSelectedGenre,
                            onSearchChange = viewModel::setSearchQuery,
                            onImportAudioFiles = viewModel::importAudioFiles,
                            onPlayTrack = viewModel::playTrack,
                            onUpdateTrack = viewModel::updateTrackDetails,
                            onDeleteTrack = viewModel::deleteTrack,
                            onCreatePlaylist = viewModel::createPlaylist,
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onPlayPlaylist = viewModel::playPlaylist,
                            onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                            onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeatMode,
                            onSaveExternalSource = viewModel::saveExternalSource,
                            onDeleteExternalSource = viewModel::deleteExternalSource,
                            onPlayOrOpenSource = viewModel::openOrPlayExternalSource,
                            modifier = contentModifier
                        )
                        RadioDestination.DJ_VOICE -> DjVoiceStudioScreen(
                            prefs = prefs,
                            scripts = djScripts,
                            voiceClips = voiceClips,
                            availableVoices = availableVoices,
                            ttsReady = ttsReady,
                            ttsStatus = ttsStatus,
                            isRecording = isRecording,
                            recordingElapsedMs = recordingElapsedMs,
                            recordingWaveform = recordingWaveform,
                            onSelectDj = viewModel::setActiveDj,
                            onAutoAlternateChange = viewModel::setAutoAlternateDj,
                            onVoiceModeChange = viewModel::setDjVoiceMode,
                            onFrequencyChange = viewModel::setDjFrequencyTracks,
                            onSaveTuning = viewModel::saveDjTuning,
                            onSpeakNow = viewModel::speakCustomDj,
                            onStopOverlay = viewModel::stopDjOverlay,
                            onSaveScript = viewModel::saveDjScript,
                            onToggleScript = viewModel::toggleDjScriptEnabled,
                            onDeleteScript = viewModel::deleteDjScript,
                            onStartRecording = viewModel::startRecording,
                            onStopAndSaveRecording = viewModel::stopAndSaveRecording,
                            onCancelRecording = viewModel::cancelRecording,
                            onImportVoiceClip = viewModel::importVoiceClip,
                            onPlayClip = viewModel::playVoiceClipNow,
                            onRenameClip = viewModel::renameVoiceClip,
                            onDeleteClip = viewModel::deleteVoiceClip,
                            onNotify = viewModel::notifyMessage,
                            modifier = contentModifier
                        )
                        RadioDestination.SCHEDULE -> ScheduleScreen(
                            operationMode = prefs.operationMode,
                            items = scheduleItems,
                            playlists = playlists,
                            voiceClips = voiceClips,
                            externalSources = externalSources,
                            onSaveItem = viewModel::saveScheduleItem,
                            onToggleEnabled = viewModel::toggleScheduleEnabled,
                            onDeleteItem = viewModel::deleteScheduleItem,
                            modifier = contentModifier
                        )
                        RadioDestination.MIXER -> MixerScreen(
                            prefs = prefs,
                            outputs = audioOutputs,
                            activeOutput = activeOutput,
                            onMusicVolume = viewModel::setMusicVolume,
                            onDjVolume = viewModel::setDjVolume,
                            onJingleVolume = viewModel::setJingleVolume,
                            onAdVolume = viewModel::setAdVolume,
                            onMasterVolume = viewModel::setMasterVolume,
                            onFadeDurationMs = viewModel::setFadeDurationMs,
                            onCrossfadeToggle = viewModel::setCrossfadeEnabled,
                            onDuckMusicToggle = viewModel::setDuckMusicDuringDj,
                            onAutoResumeToggle = viewModel::setAutoResume,
                            onRefreshOutputs = viewModel::refreshAudioOutputs,
                            onOpenBluetoothSettings = viewModel.outputMonitor::openBluetoothSettings,
                            onOpenSoundSettings = viewModel.outputMonitor::openSoundSettings,
                            onOpenBackupSettings = { showSettingsSheet = true },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        SettingsSheet(
            prefs = prefs,
            onDismiss = { showSettingsSheet = false },
            onSaveStationName = viewModel::setStationName,
            onPickStationLogo = viewModel::setStationLogo,
            onExportBackup = viewModel::exportBackupToUri,
            onImportBackup = viewModel::importBackupFromUri
        )
    }
}
