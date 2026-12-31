package com.example.ui.viewmodel

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.RadioApplication
import com.example.audio.DjVoiceEngine
import com.example.data.db.DjScriptEntity
import com.example.data.db.ExternalSourceEntity
import com.example.data.db.PlaylistWithTracks
import com.example.data.db.ScheduleItemEntity
import com.example.data.db.TrackEntity
import com.example.data.db.VoiceClipEntity
import com.example.data.model.AudioOutputInfo
import com.example.data.model.BroadcastRuntimeState
import com.example.data.model.ClipCategory
import com.example.data.model.DjGender
import com.example.data.model.DjVoiceMode
import com.example.data.model.OperationMode
import com.example.data.model.RadioPreferencesState
import com.example.data.model.RepeatModeOption
import com.example.data.model.ScheduleActionType
import com.example.data.model.SourcePlatform
import com.example.service.RadioBroadcastService
import com.example.service.RadioCommand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RadioApplication
    private val repo = app.repository
    private val controller = app.controller
    val recorder = app.recorderManager
    val outputMonitor = app.outputMonitor
    val djVoiceEngine = app.djVoiceEngine

    val preferences: StateFlow<RadioPreferencesState> = repo.preferencesState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RadioPreferencesState())

    val runtime: StateFlow<BroadcastRuntimeState> = controller.runtimeState

    val tracks: StateFlow<List<TrackEntity>> = repo.tracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistWithTracks>> = repo.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val externalSources: StateFlow<List<ExternalSourceEntity>> = repo.externalSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceClips: StateFlow<List<VoiceClipEntity>> = repo.voiceClips
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val djScripts: StateFlow<List<DjScriptEntity>> = repo.djScripts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduleItems: StateFlow<List<ScheduleItemEntity>> = repo.scheduleItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioOutputs: StateFlow<List<AudioOutputInfo>> = outputMonitor.outputs
    val activeAudioOutput: StateFlow<AudioOutputInfo> = outputMonitor.activeOutput
    val ttsReady: StateFlow<Boolean> = djVoiceEngine.ttsReady
    val ttsStatusMessage: StateFlow<String> = djVoiceEngine.statusMessage
    val availableVoices: StateFlow<List<DjVoiceEngine.VoiceInfo>> = djVoiceEngine.availablePtBrVoices

    val isRecording: StateFlow<Boolean> = recorder.isRecording
    val recordingElapsedMs: StateFlow<Long> = recorder.elapsedMs
    val recordingWaveform: StateFlow<List<Float>> = recorder.waveform
    val recordingError: StateFlow<String?> = recorder.errorMessage

    private val _selectedGenre = MutableStateFlow("Todos")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            controller.events.collect { msg ->
                _uiMessages.tryEmit(msg)
            }
        }
    }

    private fun ensureServiceRunning() {
        runCatching {
            val intent = Intent(app, RadioBroadcastService::class.java)
            app.startService(intent)
        }
    }

    // --- Broadcast Controls ---

    fun startRadio() {
        ensureServiceRunning()
        controller.dispatch(RadioCommand.StartOrResume)
    }

    fun pauseRadio() {
        controller.dispatch(RadioCommand.Pause)
    }

    fun stopRadio() {
        controller.dispatch(RadioCommand.Stop)
    }

    fun nextTrack() {
        ensureServiceRunning()
        controller.dispatch(RadioCommand.Next)
    }

    fun previousTrack() {
        ensureServiceRunning()
        controller.dispatch(RadioCommand.Previous)
    }

    fun seekTo(positionMs: Long) {
        controller.dispatch(RadioCommand.SeekTo(positionMs))
    }

    fun playTrack(track: TrackEntity, queue: List<TrackEntity>) {
        ensureServiceRunning()
        controller.dispatch(RadioCommand.PlayTrack(track, queue))
    }

    fun playPlaylist(playlistWithTracks: PlaylistWithTracks) {
        ensureServiceRunning()
        controller.dispatch(
            RadioCommand.PlayPlaylist(
                playlistId = playlistWithTracks.playlist.id,
                tracks = playlistWithTracks.tracks,
                shuffle = preferences.value.shuffleEnabled
            )
        )
    }

    fun triggerDjNow() {
        ensureServiceRunning()
        controller.dispatch(RadioCommand.TriggerAutoDjNow)
    }

    fun speakCustomDj(text: String, gender: DjGender? = null, category: ClipCategory = ClipCategory.LOCUCAO) {
        ensureServiceRunning()
        controller.dispatch(RadioCommand.SpeakDj(text, gender, category))
    }

    fun playVoiceClipNow(clip: VoiceClipEntity) {
        ensureServiceRunning()
        controller.dispatch(RadioCommand.PlayVoiceClip(clip))
    }

    fun stopDjOverlay() {
        controller.dispatch(RadioCommand.StopDjOverlay)
    }

    // --- Library & Playlists ---

    fun setSelectedGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun importAudioFiles(uris: List<Uri>, defaultGenre: String = "Treino") {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = repo.importAudioUris(uris, defaultGenre)
            if (count > 0) {
                _uiMessages.tryEmit("$count música(s) importada(s) para a biblioteca.")
            } else {
                _uiMessages.tryEmit("Essas músicas já estão na biblioteca.")
            }
        }
    }

    fun updateTrackDetails(track: TrackEntity, title: String, artist: String, genre: String) {
        viewModelScope.launch {
            repo.updateTrack(
                track.copy(
                    title = title.trim().ifBlank { track.title },
                    artist = artist.trim().ifBlank { track.artist },
                    genre = genre.trim().ifBlank { "Treino" }
                )
            )
            _uiMessages.tryEmit("Faixa atualizada.")
        }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            repo.deleteTrack(track)
            _uiMessages.tryEmit("Música removida.")
        }
    }

    fun createPlaylist(name: String, description: String = "") {
        viewModelScope.launch {
            val id = repo.createPlaylist(name, description)
            if (id > 0L) _uiMessages.tryEmit("Playlist \"$name\" criada!")
        }
    }

    fun renamePlaylist(id: Long, newName: String) {
        viewModelScope.launch {
            repo.renamePlaylist(id, newName)
            _uiMessages.tryEmit("Playlist renomeada.")
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            repo.deletePlaylist(id)
            _uiMessages.tryEmit("Playlist excluída.")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repo.addTrackToPlaylist(playlistId, trackId)
            _uiMessages.tryEmit("Música adicionada à playlist.")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repo.removeTrackFromPlaylist(playlistId, trackId)
            _uiMessages.tryEmit("Música removida da playlist.")
        }
    }

    fun toggleShuffle() {
        viewModelScope.launch {
            val next = !preferences.value.shuffleEnabled
            repo.setShuffleEnabled(next)
            _uiMessages.tryEmit(if (next) "Reprodução aleatória ativada" else "Reprodução sequencial ativada")
        }
    }

    fun cycleRepeatMode() {
        viewModelScope.launch {
            val next = when (preferences.value.repeatMode) {
                RepeatModeOption.OFF -> RepeatModeOption.ALL
                RepeatModeOption.ALL -> RepeatModeOption.ONE
                RepeatModeOption.ONE -> RepeatModeOption.OFF
            }
            repo.setRepeatMode(next)
            _uiMessages.tryEmit("Modo de repetição: ${next.labelPt}")
        }
    }

    // --- External Sources ---

    fun saveExternalSource(
        id: Long = 0,
        name: String,
        url: String,
        platform: SourcePlatform,
        genre: String,
        notes: String
    ) {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        if (cleanName.isBlank() || cleanUrl.isBlank()) {
            _uiMessages.tryEmit("Informe nome e URL válidos.")
            return
        }
        viewModelScope.launch {
            val entity = ExternalSourceEntity(
                id = id,
                name = cleanName,
                url = cleanUrl,
                platform = platform.name,
                genre = genre.trim().ifBlank { "Ao vivo" },
                notes = notes.trim()
            )
            if (id == 0L) repo.saveExternalSource(entity) else repo.updateExternalSource(entity)
            _uiMessages.tryEmit("Fonte externa salva.")
        }
    }

    fun deleteExternalSource(id: Long) {
        viewModelScope.launch {
            repo.deleteExternalSource(id)
            _uiMessages.tryEmit("Fonte externa removida.")
        }
    }

    fun openOrPlayExternalSource(source: ExternalSourceEntity) {
        val platform = runCatching { SourcePlatform.valueOf(source.platform) }.getOrDefault(SourcePlatform.ONLINE_RADIO)
        if (platform.directStreamCapable) {
            ensureServiceRunning()
            controller.dispatch(RadioCommand.PlayExternalStream(source))
        } else {
            val normalizedUrl = if (source.url.startsWith("http://") || source.url.startsWith("https://")) {
                source.url.trim()
            } else {
                "https://${source.url.trim()}"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                app.startActivity(intent)
                _uiMessages.tryEmit("Abrindo ${platform.labelPt} de forma autorizada.")
            } catch (_: ActivityNotFoundException) {
                _uiMessages.tryEmit("Não foi possível abrir o link. Verifique se o aplicativo oficial está instalado.")
            }
        }
    }

    // --- Virtual DJs & Scripts ---

    fun setActiveDj(dj: DjGender) {
        viewModelScope.launch {
            repo.setActiveDj(dj)
            _uiMessages.tryEmit("${dj.labelPt} (${dj.stageName}) selecionado.")
        }
    }

    fun setAutoAlternateDj(enabled: Boolean) {
        viewModelScope.launch { repo.setAutoAlternateDj(enabled) }
    }

    fun setDjVoiceMode(mode: DjVoiceMode) {
        viewModelScope.launch { repo.setDjVoiceMode(mode) }
    }

    fun setDjFrequencyTracks(count: Int) {
        viewModelScope.launch { repo.setDjFrequencyTracks(count) }
    }

    fun saveDjTuning(dj: DjGender, pitch: Float, rate: Float, voiceName: String?) {
        viewModelScope.launch {
            repo.setVoiceTuning(dj, pitch, rate, voiceName)
            _uiMessages.tryEmit("Configuração de voz salva.")
        }
    }

    fun saveDjScript(id: Long = 0, title: String, text: String, djGender: String, category: ClipCategory, enabled: Boolean = true) {
        if (title.isBlank() || text.isBlank()) {
            _uiMessages.tryEmit("Preencha o título e o texto da locução.")
            return
        }
        viewModelScope.launch {
            val entity = DjScriptEntity(
                id = id,
                title = title.trim(),
                text = text.trim(),
                djGender = djGender,
                category = category.name,
                enabled = enabled
            )
            if (id == 0L) repo.saveDjScript(entity) else repo.updateDjScript(entity)
            _uiMessages.tryEmit("Roteiro salvo.")
        }
    }

    fun toggleDjScriptEnabled(script: DjScriptEntity) {
        viewModelScope.launch {
            repo.updateDjScript(script.copy(enabled = !script.enabled))
        }
    }

    fun deleteDjScript(id: Long) {
        viewModelScope.launch {
            repo.deleteDjScript(id)
            _uiMessages.tryEmit("Roteiro excluído.")
        }
    }

    // --- Recording Studio & Voice Clips ---

    fun startRecording(): Boolean = recorder.startRecording()

    fun stopAndSaveRecording(name: String, category: ClipCategory, transcript: String = "") {
        val result = recorder.stopRecording()
        if (result == null) {
            _uiMessages.tryEmit(recorder.errorMessage.value ?: "Não foi possível salvar a gravação.")
            return
        }
        viewModelScope.launch {
            repo.saveRecordedClip(
                file = result.file,
                name = name,
                category = category,
                durationMs = result.durationMs,
                transcript = transcript
            )
            _uiMessages.tryEmit("Áudio salvo em ${category.labelPt}!")
        }
    }

    fun cancelRecording() {
        recorder.cancelRecording()
    }

    fun importVoiceClip(uri: Uri, name: String?, category: ClipCategory) {
        viewModelScope.launch {
            repo.importVoiceClipUri(uri, name, category)
            _uiMessages.tryEmit("Áudio importado para ${category.labelPt}.")
        }
    }

    fun renameVoiceClip(clip: VoiceClipEntity, newName: String, category: ClipCategory) {
        viewModelScope.launch {
            repo.updateVoiceClip(
                clip.copy(
                    name = newName.trim().ifBlank { clip.name },
                    category = category.name
                )
            )
            _uiMessages.tryEmit("Chamada atualizada.")
        }
    }

    fun deleteVoiceClip(clip: VoiceClipEntity) {
        viewModelScope.launch {
            repo.deleteVoiceClip(clip)
            _uiMessages.tryEmit("Áudio excluído.")
        }
    }

    // --- Schedule ---

    fun saveScheduleItem(
        id: Long = 0,
        title: String,
        hour: Int,
        minute: Int,
        daysMask: Int,
        actionType: ScheduleActionType,
        targetId: Long?,
        customMessage: String,
        enabled: Boolean = true
    ) {
        if (title.isBlank()) {
            _uiMessages.tryEmit("Informe um nome para o agendamento.")
            return
        }
        viewModelScope.launch {
            val entity = ScheduleItemEntity(
                id = id,
                title = title.trim(),
                hour = hour.coerceIn(0, 23),
                minute = minute.coerceIn(0, 59),
                daysMask = daysMask,
                actionType = actionType.name,
                targetId = targetId,
                customMessage = customMessage.trim(),
                enabled = enabled
            )
            if (id == 0L) repo.saveScheduleItem(entity) else repo.updateScheduleItem(entity)
            _uiMessages.tryEmit("Programação salva.")
        }
    }

    fun toggleScheduleEnabled(item: ScheduleItemEntity) {
        viewModelScope.launch {
            repo.updateScheduleItem(item.copy(enabled = !item.enabled))
        }
    }

    fun deleteScheduleItem(id: Long) {
        viewModelScope.launch {
            repo.deleteScheduleItem(id)
            _uiMessages.tryEmit("Agendamento removido.")
        }
    }

    // --- Mixer & Settings ---

    fun setOperationMode(mode: OperationMode) {
        viewModelScope.launch {
            repo.setOperationMode(mode)
            _uiMessages.tryEmit("Modo alterado para ${mode.labelPt}.")
        }
    }

    fun setMusicVolume(v: Float) {
        viewModelScope.launch {
            repo.setMusicVolume(v)
            controller.dispatch(RadioCommand.ReapplyVolumes)
        }
    }

    fun setDjVolume(v: Float) {
        viewModelScope.launch {
            repo.setDjVolume(v)
            controller.dispatch(RadioCommand.ReapplyVolumes)
        }
    }

    fun setJingleVolume(v: Float) {
        viewModelScope.launch {
            repo.setJingleVolume(v)
            controller.dispatch(RadioCommand.ReapplyVolumes)
        }
    }

    fun setAdVolume(v: Float) {
        viewModelScope.launch {
            repo.setAdVolume(v)
            controller.dispatch(RadioCommand.ReapplyVolumes)
        }
    }

    fun setMasterVolume(v: Float) {
        viewModelScope.launch {
            repo.setMasterVolume(v)
            controller.dispatch(RadioCommand.ReapplyVolumes)
        }
    }

    fun setFadeDurationMs(ms: Int) {
        viewModelScope.launch { repo.setFadeDurationMs(ms) }
    }

    fun setCrossfadeEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setCrossfadeEnabled(enabled) }
    }

    fun setDuckMusicDuringDj(enabled: Boolean) {
        viewModelScope.launch { repo.setDuckMusicDuringDj(enabled) }
    }

    fun setAutoResume(enabled: Boolean) {
        viewModelScope.launch { repo.setAutoResume(enabled) }
    }

    fun setStationName(name: String) {
        viewModelScope.launch {
            repo.setStationName(name)
            _uiMessages.tryEmit("Nome da rádio atualizado.")
        }
    }

    fun setStationLogo(uri: Uri?) {
        if (uri != null) {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        viewModelScope.launch {
            repo.setStationLogoUri(uri?.toString())
            _uiMessages.tryEmit(if (uri != null) "Logotipo personalizado aplicado!" else "Logotipo padrão restaurado.")
        }
    }

    fun refreshAudioOutputs() {
        outputMonitor.refresh()
        _uiMessages.tryEmit("Saídas de áudio atualizadas.")
    }

    // --- Backup & Restore via SAF ---

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = repo.exportBackupJson()
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Não foi possível gravar o arquivo.")
                }
                _uiMessages.tryEmit("Backup exportado com sucesso!")
            } catch (e: Exception) {
                _uiMessages.tryEmit("Erro ao exportar backup: ${e.localizedMessage}")
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Não foi possível ler o arquivo.")
                }
                val result = repo.importBackupJson(json)
                result.onSuccess { summary ->
                    _uiMessages.tryEmit(summary)
                }.onFailure { err ->
                    _uiMessages.tryEmit("Backup inválido: ${err.localizedMessage}")
                }
            } catch (e: Exception) {
                _uiMessages.tryEmit("Erro ao importar backup: ${e.localizedMessage}")
            }
        }
    }

    fun notifyMessage(msg: String) {
        _uiMessages.tryEmit(msg)
    }

    override fun onCleared() {
        // Keep singleton service & engines alive across config changes; only clean temporary UI state if needed
        super.onCleared()
    }
}
