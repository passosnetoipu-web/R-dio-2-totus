package com.example.service

import com.example.data.db.ExternalSourceEntity
import com.example.data.db.TrackEntity
import com.example.data.db.VoiceClipEntity
import com.example.data.model.BroadcastRuntimeState
import com.example.data.model.ClipCategory
import com.example.data.model.DjGender
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface RadioCommand {
    data object StartOrResume : RadioCommand
    data object Pause : RadioCommand
    data object Stop : RadioCommand
    data object Next : RadioCommand
    data object Previous : RadioCommand
    data class SeekTo(val positionMs: Long) : RadioCommand
    data class PlayTrack(val track: TrackEntity, val queue: List<TrackEntity>) : RadioCommand
    data class PlayPlaylist(val playlistId: Long?, val tracks: List<TrackEntity>, val shuffle: Boolean) : RadioCommand
    data class PlayExternalStream(val source: ExternalSourceEntity) : RadioCommand
    data class SpeakDj(val text: String, val gender: DjGender? = null, val category: ClipCategory = ClipCategory.LOCUCAO) : RadioCommand
    data object TriggerAutoDjNow : RadioCommand
    data class PlayVoiceClip(val clip: VoiceClipEntity) : RadioCommand
    data object StopDjOverlay : RadioCommand
    data object ReapplyVolumes : RadioCommand
}

class RadioController {
    private val _runtimeState = MutableStateFlow(BroadcastRuntimeState())
    val runtimeState: StateFlow<BroadcastRuntimeState> = _runtimeState.asStateFlow()

    private val _commands = MutableSharedFlow<RadioCommand>(extraBufferCapacity = 32)
    val commands: SharedFlow<RadioCommand> = _commands.asSharedFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun dispatch(command: RadioCommand) {
        _commands.tryEmit(command)
    }

    fun updateState(transform: (BroadcastRuntimeState) -> BroadcastRuntimeState) {
        _runtimeState.value = transform(_runtimeState.value)
    }

    fun postMessage(message: String) {
        _events.tryEmit(message)
    }
}
