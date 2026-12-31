package com.example.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.RadioApplication
import com.example.data.db.ExternalSourceEntity
import com.example.data.db.ScheduleItemEntity
import com.example.data.db.TrackEntity
import com.example.data.db.VoiceClipEntity
import com.example.data.model.BroadcastStatus
import com.example.data.model.ClipCategory
import com.example.data.model.DjGender
import com.example.data.model.DjVoiceMode
import com.example.data.model.OperationMode
import com.example.data.model.RadioPreferencesState
import com.example.data.model.RepeatModeOption
import com.example.data.model.ScheduleActionType
import com.example.data.model.ScheduleDaysHelper
import com.example.data.model.SourcePlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class RadioBroadcastService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var app: RadioApplication
    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null

    private var currentPrefs = RadioPreferencesState()
    private var activeQueue: List<TrackEntity> = emptyList()
    private var activeSource: ExternalSourceEntity? = null
    private var activeQueueIndex: Int = 0
    private var tracksPlayedSinceDj: Int = 0
    private var lastScriptIndex: Int = -1
    private var fadeJob: Job? = null
    private var retryJob: Job? = null
    private var retryAttempts: Int = 0
    private var wasPlayingBeforeNoisy = false
    private var duckingActive = false

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                wasPlayingBeforeNoisy = player.isPlaying
                player.pause()
                app.controller.postMessage("Saída de áudio desconectada. Rádio pausada por segurança.")
            }
        }
    }

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        app = application as RadioApplication

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true // Automatic audio focus (pauses/ducks during phone calls!)
            )
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(playerListener)
        applyBaseMusicVolume()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            registerReceiver(
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            )
        }

        registerNetworkRecovery()
        observePreferences()
        observeCommands()
        observeAudioOutputs()
        startProgressLoop()
        startScheduleLoop()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY
    }

    private fun observePreferences() {
        serviceScope.launch {
            app.repository.preferencesState.collectLatest { prefs ->
                currentPrefs = prefs
                syncRepeatShuffle(prefs)
                if (!duckingActive) applyBaseMusicVolume()
                app.controller.updateState { st ->
                    st.copy(activeDj = prefs.activeDj)
                }
            }
        }
    }

    private fun observeAudioOutputs() {
        serviceScope.launch {
            app.outputMonitor.activeOutput.collectLatest { out ->
                app.controller.updateState { st ->
                    st.copy(
                        activeOutputLabel = "${out.name} (${out.typeLabel})",
                        isConnectedToExternalAudio = out.isExternal
                    )
                }
                if (out.isExternal && wasPlayingBeforeNoisy && currentPrefs.autoResumeAfterInterruption) {
                    wasPlayingBeforeNoisy = false
                    app.controller.postMessage("Áudio reconectado em ${out.name}. Retomando programação!")
                    if (player.mediaItemCount > 0) player.play()
                }
            }
        }
    }

    private fun observeCommands() {
        serviceScope.launch {
            app.controller.commands.collect { cmd ->
                handleCommand(cmd)
            }
        }
    }

    private suspend fun handleCommand(cmd: RadioCommand) {
        when (cmd) {
            RadioCommand.StartOrResume -> {
                if (player.mediaItemCount > 0) {
                    if (player.playbackState == Player.STATE_ENDED) {
                        player.seekTo(0, 0)
                    }
                    fadeInAndPlay()
                } else {
                    val activePlId = currentPrefs.activePlaylistId
                    val tracks = if (activePlId != null) {
                        app.repository.getPlaylistTracks(activePlId).ifEmpty { app.repository.getAllTracks() }
                    } else {
                        app.repository.getAllTracks()
                    }
                    if (tracks.isNotEmpty()) {
                        startTrackQueue(tracks, 0, currentPrefs.shuffleEnabled)
                    } else {
                        // Try first direct-stream external source if no local files yet
                        val firstStream = app.repository.externalSources.first().firstOrNull { src ->
                            runCatching { SourcePlatform.valueOf(src.platform).directStreamCapable }.getOrDefault(false)
                        }
                        if (firstStream != null) {
                            playExternalStream(firstStream)
                        } else {
                            // Speak welcoming DJ greeting so user immediately gets feedback!
                            speakDjInternal(
                                "Rádio Academia Totus Tuus pronta para transmitir! Importe músicas na biblioteca ou cadastre uma rádio online para iniciar a programação.",
                                currentPrefs.activeDj,
                                ClipCategory.VINHETA
                            )
                            app.controller.postMessage("Importe músicas na aba Músicas ou adicione uma rádio online.")
                        }
                    }
                }
            }
            RadioCommand.Pause -> {
                fadeOutAndAction { player.pause() }
            }
            RadioCommand.Stop -> {
                retryJob?.cancel()
                app.djVoiceEngine.stopOverlay(invokeCallback = false)
                duckingActive = false
                fadeOutAndAction {
                    player.stop()
                    player.clearMediaItems()
                    activeSource = null
                    app.controller.updateState {
                        it.copy(
                            status = BroadcastStatus.STOPPED,
                            currentPositionMs = 0L,
                            currentDurationMs = 0L,
                            isDjSpeaking = false,
                            activeDjText = "",
                            isLiveStream = false,
                            errorMessage = null
                        )
                    }
                }
            }
            RadioCommand.Next -> {
                if (player.mediaItemCount > 0 && player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.play()
                } else if (activeQueue.isNotEmpty()) {
                    val nextIdx = (activeQueueIndex + 1) % activeQueue.size
                    player.seekTo(nextIdx, 0L)
                    player.play()
                }
            }
            RadioCommand.Previous -> {
                if (player.currentPosition > 4000L) {
                    player.seekTo(0L)
                } else if (player.mediaItemCount > 0 && player.hasPreviousMediaItem()) {
                    player.seekToPreviousMediaItem()
                    player.play()
                } else if (activeQueue.isNotEmpty()) {
                    val prevIdx = if (activeQueueIndex - 1 < 0) activeQueue.lastIndex else activeQueueIndex - 1
                    player.seekTo(prevIdx, 0L)
                    player.play()
                }
            }
            is RadioCommand.SeekTo -> {
                if (activeSource == null) {
                    player.seekTo(cmd.positionMs.coerceAtLeast(0L))
                }
            }
            is RadioCommand.PlayTrack -> {
                val queue = cmd.queue.ifEmpty { listOf(cmd.track) }
                val startIdx = queue.indexOfFirst { it.id == cmd.track.id }.coerceAtLeast(0)
                startTrackQueue(queue, startIdx, shuffle = false)
            }
            is RadioCommand.PlayPlaylist -> {
                if (cmd.tracks.isEmpty()) {
                    app.controller.postMessage("Esta playlist ainda não possui músicas.")
                    return
                }
                app.repository.setActivePlaylistId(cmd.playlistId)
                startTrackQueue(cmd.tracks, 0, cmd.shuffle)
            }
            is RadioCommand.PlayExternalStream -> playExternalStream(cmd.source)
            is RadioCommand.SpeakDj -> speakDjInternal(cmd.text, cmd.gender, cmd.category)
            RadioCommand.TriggerAutoDjNow -> triggerAutoDjTurn(force = true)
            is RadioCommand.PlayVoiceClip -> playVoiceClipInternal(cmd.clip)
            RadioCommand.StopDjOverlay -> {
                app.djVoiceEngine.stopOverlay(invokeCallback = true)
            }
            RadioCommand.ReapplyVolumes -> {
                if (!duckingActive) applyBaseMusicVolume()
                else app.djVoiceEngine.updateOverlayVolume(computeOverlayVolume(ClipCategory.LOCUCAO))
            }
        }
    }

    private fun startTrackQueue(tracks: List<TrackEntity>, startIndex: Int, shuffle: Boolean) {
        retryJob?.cancel()
        activeSource = null
        activeQueue = if (shuffle && tracks.size > 1) {
            val first = tracks[startIndex.coerceIn(tracks.indices)]
            val rest = tracks.filterIndexed { i, _ -> i != startIndex }.shuffled()
            listOf(first) + rest
        } else {
            tracks
        }
        activeQueueIndex = if (shuffle) 0 else startIndex.coerceIn(activeQueue.indices)

        val mediaItems = activeQueue.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(Uri.parse(track.uriString))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setGenre(track.genre)
                        .setAlbumTitle(currentPrefs.stationName)
                        .build()
                )
                .build()
        }

        player.setMediaItems(mediaItems, activeQueueIndex, 0L)
        syncRepeatShuffle(currentPrefs)
        player.prepare()
        fadeInAndPlay()
        updateNowPlayingFromTrack(activeQueue[activeQueueIndex])
    }

    private fun playExternalStream(source: ExternalSourceEntity) {
        val platform = runCatching { SourcePlatform.valueOf(source.platform) }.getOrDefault(SourcePlatform.ONLINE_RADIO)
        if (!platform.directStreamCapable) {
            app.controller.postMessage("Use 'Abrir no App Oficial' para ${platform.labelPt}.")
            return
        }
        retryJob?.cancel()
        retryAttempts = 0
        activeSource = source
        activeQueue = emptyList()

        val mediaItem = MediaItem.Builder()
            .setMediaId("ext_${source.id}")
            .setUri(Uri.parse(source.url.trim()))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(source.name)
                    .setArtist("${platform.labelPt} · Ao vivo")
                    .setGenre(source.genre)
                    .setAlbumTitle(currentPrefs.stationName)
                    .build()
            )
            .build()

        player.setMediaItem(mediaItem)
        player.prepare()
        fadeInAndPlay()

        app.controller.updateState {
            it.copy(
                status = BroadcastStatus.BUFFERING,
                currentTitle = source.name,
                currentSubtitle = "${platform.labelPt} · Transmissão online",
                currentGenre = source.genre,
                currentSourceId = source.id,
                currentTrackId = null,
                isLiveStream = true,
                errorMessage = null,
                queueSize = 1,
                queueIndex = 0
            )
        }
    }

    private fun syncRepeatShuffle(prefs: RadioPreferencesState) {
        player.repeatMode = when (prefs.repeatMode) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
        }
        player.shuffleModeEnabled = prefs.shuffleEnabled && activeSource == null
    }

    private fun computeMusicVolume(): Float =
        (currentPrefs.musicVolume * currentPrefs.masterVolume).coerceIn(0f, 1f)

    private fun computeOverlayVolume(category: ClipCategory): Float {
        val channel = when (category) {
            ClipCategory.VINHETA -> currentPrefs.jingleVolume
            ClipCategory.COMERCIAL -> currentPrefs.adVolume
            ClipCategory.LOCUCAO, ClipCategory.MOTIVACIONAL, ClipCategory.COMUNICADO -> currentPrefs.djVolume
        }
        return (channel * currentPrefs.masterVolume).coerceIn(0f, 1f)
    }

    private fun applyBaseMusicVolume() {
        player.volume = computeMusicVolume()
    }

    private fun fadeInAndPlay() {
        fadeJob?.cancel()
        val targetVol = computeMusicVolume()
        val durationMs = if (currentPrefs.crossfadeEnabled) currentPrefs.fadeDurationMs else 0
        if (durationMs <= 100) {
            player.volume = if (duckingActive) targetVol * 0.2f else targetVol
            player.play()
            return
        }
        player.volume = 0.05f
        player.play()
        fadeJob = serviceScope.launch {
            val steps = 16
            val stepDelay = (durationMs / steps).toLong().coerceAtLeast(16L)
            for (i in 1..steps) {
                val frac = i.toFloat() / steps
                val finalTarget = if (duckingActive) computeMusicVolume() * 0.2f else computeMusicVolume()
                player.volume = (0.05f + (finalTarget - 0.05f) * frac).coerceIn(0f, 1f)
                delay(stepDelay)
            }
        }
    }

    private fun fadeOutAndAction(after: () -> Unit) {
        fadeJob?.cancel()
        val startVol = player.volume
        val durationMs = if (currentPrefs.crossfadeEnabled && player.isPlaying) {
            (currentPrefs.fadeDurationMs / 2).coerceAtMost(1500)
        } else 0
        if (durationMs <= 80 || startVol <= 0.02f) {
            after()
            return
        }
        fadeJob = serviceScope.launch {
            val steps = 12
            val stepDelay = (durationMs / steps).toLong().coerceAtLeast(16L)
            for (i in 1..steps) {
                val frac = 1f - (i.toFloat() / steps)
                player.volume = (startVol * frac).coerceIn(0f, 1f)
                delay(stepDelay)
            }
            after()
            applyBaseMusicVolume()
        }
    }

    private fun beginDucking() {
        duckingActive = true
        fadeJob?.cancel()
        if (!currentPrefs.duckMusicDuringDj) return
        val startVol = player.volume
        val duckVol = (computeMusicVolume() * 0.18f).coerceIn(0f, 0.35f)
        fadeJob = serviceScope.launch {
            val steps = 8
            for (i in 1..steps) {
                player.volume = startVol + (duckVol - startVol) * (i.toFloat() / steps)
                delay(35L)
            }
        }
    }

    private fun endDucking() {
        duckingActive = false
        fadeJob?.cancel()
        val startVol = player.volume
        val targetVol = computeMusicVolume()
        fadeJob = serviceScope.launch {
            val steps = 10
            for (i in 1..steps) {
                player.volume = startVol + (targetVol - startVol) * (i.toFloat() / steps)
                delay(45L)
            }
            player.volume = targetVol
        }
    }

    private fun speakDjInternal(
        text: String,
        requestedGender: DjGender?,
        category: ClipCategory
    ) {
        val dj = requestedGender ?: currentPrefs.activeDj
        val pitch = if (dj == DjGender.MALE) currentPrefs.maleVoicePitch else currentPrefs.femaleVoicePitch
        val rate = if (dj == DjGender.MALE) currentPrefs.maleVoiceRate else currentPrefs.femaleVoiceRate
        val voiceName = if (dj == DjGender.MALE) currentPrefs.maleVoiceName else currentPrefs.femaleVoiceName

        app.djVoiceEngine.speak(
            text = text,
            dj = dj,
            volume = computeOverlayVolume(category),
            pitch = pitch,
            rate = rate,
            preferredVoiceName = voiceName,
            onStart = {
                beginDucking()
                app.controller.updateState {
                    it.copy(
                        activeDj = dj,
                        isDjSpeaking = true,
                        activeDjText = text,
                        status = if (player.isPlaying) BroadcastStatus.ANNOUNCING else it.status
                    )
                }
            },
            onComplete = {
                endDucking()
                app.controller.updateState {
                    it.copy(
                        isDjSpeaking = false,
                        activeDjText = "",
                        status = when {
                            player.isPlaying -> BroadcastStatus.PLAYING
                            player.playbackState == Player.STATE_BUFFERING -> BroadcastStatus.BUFFERING
                            else -> BroadcastStatus.PAUSED.takeIf { _ -> player.mediaItemCount > 0 } ?: BroadcastStatus.STOPPED
                        }
                    )
                }
            }
        )
    }

    private fun playVoiceClipInternal(clip: VoiceClipEntity) {
        val cat = runCatching { ClipCategory.valueOf(clip.category) }.getOrDefault(ClipCategory.VINHETA)
        app.djVoiceEngine.playClip(
            uriString = clip.uriString,
            volume = computeOverlayVolume(cat),
            onStart = {
                beginDucking()
                app.controller.updateState {
                    it.copy(
                        isDjSpeaking = true,
                        activeDjText = "${cat.labelPt}: ${clip.name}",
                        status = BroadcastStatus.ANNOUNCING
                    )
                }
            },
            onComplete = {
                endDucking()
                app.controller.updateState {
                    it.copy(
                        isDjSpeaking = false,
                        activeDjText = "",
                        status = if (player.isPlaying) BroadcastStatus.PLAYING else BroadcastStatus.STOPPED
                    )
                }
            }
        )
    }

    private suspend fun triggerAutoDjTurn(force: Boolean) {
        if (!force && currentPrefs.operationMode != OperationMode.AUTOMATIC) return
        if (app.djVoiceEngine.isSpeaking.value) return

        val currentDj = currentPrefs.activeDj
        val nextDj = if (currentPrefs.autoAlternateDj) {
            if (currentDj == DjGender.MALE) DjGender.FEMALE else DjGender.MALE
        } else currentDj

        val mode = currentPrefs.djVoiceMode
        val clips = app.repository.getAllVoiceClips()
        val scripts = app.repository.getEnabledDjScripts()

        if ((mode == DjVoiceMode.RECORDED || (mode == DjVoiceMode.HYBRID && clips.isNotEmpty() && lastScriptIndex % 2 == 1)) && clips.isNotEmpty()) {
            lastScriptIndex++
            val clip = clips[lastScriptIndex % clips.size]
            playVoiceClipInternal(clip)
        } else if (scripts.isNotEmpty()) {
            val compatible = scripts.filter {
                it.djGender == "BOTH" || it.djGender == nextDj.name
            }.ifEmpty { scripts }
            lastScriptIndex++
            val chosen = compatible[lastScriptIndex % compatible.size]
            val cat = runCatching { ClipCategory.valueOf(chosen.category) }.getOrDefault(ClipCategory.MOTIVACIONAL)
            val currentTrack = activeQueue.getOrNull(activeQueueIndex)
            val intro = if (currentTrack != null && lastScriptIndex % 2 == 0) {
                "${chosen.text} Agora você ouve ${currentTrack.title}, de ${currentTrack.artist}!"
            } else {
                chosen.text
            }
            speakDjInternal(intro, nextDj, cat)
        } else {
            val fallback = if (nextDj == DjGender.MALE) {
                "Vamos treinar! Sua saúde merece o melhor! Você está na Rádio Academia Totus Tuus!"
            } else {
                "Não desista! Cada treino é uma conquista! Energia que transforma!"
            }
            speakDjInternal(fallback, nextDj, ClipCategory.MOTIVACIONAL)
        }

        if (currentPrefs.autoAlternateDj) {
            app.repository.setActiveDj(nextDj)
        }
        tracksPlayedSinceDj = 0
        app.controller.updateState { it.copy(tracksSinceLastDj = 0) }
    }

    private fun updateNowPlayingFromTrack(track: TrackEntity) {
        app.controller.updateState {
            it.copy(
                currentTitle = track.title,
                currentSubtitle = track.artist,
                currentGenre = track.genre,
                currentTrackId = track.id,
                currentSourceId = null,
                isLiveStream = false,
                queueSize = activeQueue.size,
                queueIndex = activeQueueIndex,
                errorMessage = null
            )
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val state = when {
                app.djVoiceEngine.isSpeaking.value -> BroadcastStatus.ANNOUNCING
                isPlaying -> BroadcastStatus.PLAYING
                player.playbackState == Player.STATE_BUFFERING -> BroadcastStatus.BUFFERING
                player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED -> BroadcastStatus.STOPPED
                else -> BroadcastStatus.PAUSED
            }
            if (isPlaying) retryAttempts = 0
            app.controller.updateState { it.copy(status = state, errorMessage = if (isPlaying) null else it.errorMessage) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val state = when {
                app.djVoiceEngine.isSpeaking.value -> BroadcastStatus.ANNOUNCING
                playbackState == Player.STATE_BUFFERING -> BroadcastStatus.BUFFERING
                playbackState == Player.STATE_READY && player.isPlaying -> BroadcastStatus.PLAYING
                playbackState == Player.STATE_READY -> BroadcastStatus.PAUSED
                else -> BroadcastStatus.STOPPED
            }
            app.controller.updateState {
                it.copy(
                    status = state,
                    currentDurationMs = player.duration.coerceAtLeast(0L)
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (activeSource == null && activeQueue.isNotEmpty()) {
                val idx = player.currentMediaItemIndex
                if (idx in activeQueue.indices) {
                    activeQueueIndex = idx
                    updateNowPlayingFromTrack(activeQueue[idx])
                }
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    tracksPlayedSinceDj++
                    app.controller.updateState { it.copy(tracksSinceLastDj = tracksPlayedSinceDj) }
                    if (currentPrefs.operationMode == OperationMode.AUTOMATIC &&
                        tracksPlayedSinceDj >= currentPrefs.djFrequencyTracks
                    ) {
                        serviceScope.launch { triggerAutoDjTurn(force = false) }
                    }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val src = activeSource
            val readable = error.cause?.localizedMessage ?: "Falha ao reproduzir o áudio."
            app.controller.updateState {
                it.copy(
                    status = BroadcastStatus.ERROR,
                    errorMessage = readable
                )
            }
            if (src != null && currentPrefs.autoResumeAfterInterruption && retryAttempts < 5) {
                retryAttempts++
                val backoffMs = (retryAttempts * 3000L).coerceAtMost(15_000L)
                app.controller.postMessage("Reconectando sinal em ${backoffMs / 1000}s (tentativa $retryAttempts/5)...")
                retryJob?.cancel()
                retryJob = serviceScope.launch {
                    delay(backoffMs)
                    playExternalStream(src)
                }
            } else if (activeQueue.size > 1 && player.hasNextMediaItem()) {
                app.controller.postMessage("Arquivo indisponível. Avançando para a próxima faixa.")
                player.seekToNextMediaItem()
                player.play()
            }
        }
    }

    private fun startProgressLoop() {
        serviceScope.launch {
            while (isActive) {
                if (player.mediaItemCount > 0 && activeSource == null) {
                    app.controller.updateState {
                        it.copy(
                            currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                            currentDurationMs = player.duration.coerceAtLeast(0L)
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun startScheduleLoop() {
        serviceScope.launch {
            val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            while (isActive) {
                val items = app.repository.getEnabledSchedules()
                val cal = Calendar.getInstance()
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                val minute = cal.get(Calendar.MINUTE)
                val bitIdx = ScheduleDaysHelper.calendarDayToBitIndex(cal.get(Calendar.DAY_OF_WEEK))
                val todayKey = "${dayFormat.format(Date())}_$hour:$minute"

                // Compute next scheduled label for the console
                val nextLabel = computeNextScheduleLabel(items, cal)
                app.controller.updateState { it.copy(nextScheduledLabel = nextLabel) }

                if (currentPrefs.operationMode == OperationMode.AUTOMATIC) {
                    for (item in items) {
                        if (ScheduleDaysHelper.isDayEnabled(item.daysMask, bitIdx) &&
                            item.hour == hour &&
                            item.minute == minute &&
                            item.lastTriggeredDayKey != todayKey
                        ) {
                            app.repository.markScheduleTriggered(item.id, todayKey)
                            executeScheduledItem(item)
                        }
                    }
                }
                delay(10_000L)
            }
        }
    }

    private suspend fun executeScheduledItem(item: ScheduleItemEntity) {
        val action = runCatching { ScheduleActionType.valueOf(item.actionType) }
            .getOrDefault(ScheduleActionType.DJ_ANNOUNCEMENT)
        app.controller.postMessage("Programação executada: ${item.title}")
        when (action) {
            ScheduleActionType.PLAYLIST -> {
                val tracks = item.targetId?.let { app.repository.getPlaylistTracks(it) }
                    ?.takeIf { it.isNotEmpty() }
                    ?: app.repository.getAllTracks()
                if (tracks.isNotEmpty()) {
                    startTrackQueue(tracks, 0, currentPrefs.shuffleEnabled)
                }
            }
            ScheduleActionType.DJ_ANNOUNCEMENT -> {
                speakDjInternal(
                    item.customMessage.ifBlank { item.title },
                    null,
                    ClipCategory.LOCUCAO
                )
            }
            ScheduleActionType.MOTIVATIONAL -> {
                speakDjInternal(
                    item.customMessage.ifBlank { "Não desista! Cada treino é uma conquista!" },
                    null,
                    ClipCategory.MOTIVACIONAL
                )
            }
            ScheduleActionType.COMMERCIAL -> {
                val clip = item.targetId?.let { app.repository.getVoiceClipById(it) }
                if (clip != null) playVoiceClipInternal(clip)
                else speakDjInternal(item.customMessage.ifBlank { item.title }, null, ClipCategory.COMERCIAL)
            }
            ScheduleActionType.VOICE_CLIP -> {
                val clip = item.targetId?.let { app.repository.getVoiceClipById(it) }
                if (clip != null) playVoiceClipInternal(clip)
                else speakDjInternal(item.customMessage.ifBlank { item.title }, null, ClipCategory.VINHETA)
            }
            ScheduleActionType.EXTERNAL_STREAM -> {
                val src = item.targetId?.let { app.repository.getExternalSourceById(it) }
                if (src != null) playExternalStream(src)
            }
        }
    }

    private fun computeNextScheduleLabel(items: List<ScheduleItemEntity>, now: Calendar): String? {
        if (items.isEmpty()) return null
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val todayBit = ScheduleDaysHelper.calendarDayToBitIndex(now.get(Calendar.DAY_OF_WEEK))
        val todayNext = items
            .filter { ScheduleDaysHelper.isDayEnabled(it.daysMask, todayBit) && (it.hour * 60 + it.minute) > nowMinutes }
            .minByOrNull { it.hour * 60 + it.minute }
        if (todayNext != null) {
            return String.format(Locale.US, "%02d:%02d · %s", todayNext.hour, todayNext.minute, todayNext.title)
        }
        val firstTomorrow = items.firstOrNull() ?: return null
        return String.format(Locale.US, "%02d:%02d · %s", firstTomorrow.hour, firstTomorrow.minute, firstTomorrow.title)
    }

    private fun registerNetworkRecovery() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                serviceScope.launch {
                    val src = activeSource
                    if (src != null &&
                        currentPrefs.autoResumeAfterInterruption &&
                        app.controller.runtimeState.value.status == BroadcastStatus.ERROR
                    ) {
                        app.controller.postMessage("Internet restabelecida. Reconectando ${src.name}...")
                        playExternalStream(src)
                    }
                }
            }
        }
        networkCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    override fun onDestroy() {
        fadeJob?.cancel()
        retryJob?.cancel()
        runCatching { unregisterReceiver(becomingNoisyReceiver) }
        networkCallback?.let { cb ->
            runCatching { getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb) }
        }
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }
}
