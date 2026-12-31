package com.example.audio

import android.content.Context
import android.media.AudioAttributes as PlatformAudioAttributes
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.DjGender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class DjVoiceEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var clipPlayer: ExoPlayer? = null

    private val _ttsReady = MutableStateFlow(false)
    val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availablePtBrVoices = MutableStateFlow<List<VoiceInfo>>(emptyList())
    val availablePtBrVoices: StateFlow<List<VoiceInfo>> = _availablePtBrVoices.asStateFlow()

    private val _statusMessage = MutableStateFlow("Inicializando voz em português...")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private var activeCallback: (() -> Unit)? = null

    data class VoiceInfo(
        val name: String,
        val displayName: String,
        val localeTag: String
    )

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                scope.launch {
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts ?: return@launch
                        val ptBr = Locale.forLanguageTag("pt-BR")
                        val langResult = engine.setLanguage(ptBr)
                        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                            langResult == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            val fallbackPt = Locale.forLanguageTag("pt")
                            engine.setLanguage(fallbackPt)
                            _statusMessage.value = "Voz PT-BR não encontrada; usando português alternativo."
                        } else {
                            _statusMessage.value = "Síntese de voz PT-BR pronta"
                        }

                        engine.setAudioAttributes(
                            PlatformAudioAttributes.Builder()
                                .setUsage(PlatformAudioAttributes.USAGE_ASSISTANT)
                                .setContentType(PlatformAudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )

                        val ptVoices = engine.voices
                            ?.filter { it.locale.language.equals("pt", ignoreCase = true) }
                            ?.sortedWith(compareBy({ !it.locale.country.equals("BR", true) }, { it.name }))
                            ?.mapIndexed { idx, voice ->
                                val tag = if (voice.locale.country.equals("BR", true)) "PT-BR" else voice.locale.toLanguageTag().uppercase()
                                VoiceInfo(
                                    name = voice.name,
                                    displayName = "Voz ${idx + 1} ($tag) · ${voice.name.takeLast(10)}",
                                    localeTag = voice.locale.toLanguageTag()
                                )
                            }
                            .orEmpty()
                        _availablePtBrVoices.value = ptVoices

                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                scope.launch { _isSpeaking.value = true }
                            }

                            override fun onDone(utteranceId: String?) {
                                scope.launch { finishOverlay() }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                scope.launch { finishOverlay() }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                scope.launch { finishOverlay() }
                            }
                        })
                        _ttsReady.value = true
                    } else {
                        _ttsReady.value = false
                        _statusMessage.value = "Motor TTS indisponível neste aparelho."
                    }
                }
            }
        }.onFailure {
            _ttsReady.value = false
            _statusMessage.value = "Não foi possível iniciar o Text-to-Speech."
        }
    }

    fun speak(
        text: String,
        dj: DjGender,
        volume: Float,
        pitch: Float,
        rate: Float,
        preferredVoiceName: String?,
        onStart: () -> Unit = {},
        onComplete: () -> Unit = {}
    ): Boolean {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            onComplete()
            return false
        }
        val engine = tts
        if (!_ttsReady.value || engine == null) {
            _statusMessage.value = "Voz TTS ainda não pronta. Verifique o pacote PT-BR do Android."
            onComplete()
            return false
        }

        stopOverlay(invokeCallback = false)
        activeCallback = onComplete

        val targetVoice: Voice? = if (!preferredVoiceName.isNullOrBlank()) {
            engine.voices?.firstOrNull { it.name == preferredVoiceName }
        } else {
            // Best-effort heuristic to pick distinct PT voices if multiple exist
            val ptVoices = engine.voices
                ?.filter { it.locale.language.equals("pt", ignoreCase = true) }
                ?.sortedBy { it.name }
                .orEmpty()
            if (ptVoices.size >= 2) {
                val maleHint = ptVoices.firstOrNull {
                    it.name.contains("male", true) && !it.name.contains("female", true) ||
                        it.name.contains("-p", true) || it.name.contains("ptd", true)
                }
                val femaleHint = ptVoices.firstOrNull {
                    it.name.contains("female", true) || it.name.contains("ptf", true)
                }
                when (dj) {
                    DjGender.MALE -> maleHint ?: ptVoices.last()
                    DjGender.FEMALE -> femaleHint ?: ptVoices.first()
                }
            } else ptVoices.firstOrNull()
        }

        if (targetVoice != null) {
            runCatching { engine.voice = targetVoice }
        }

        engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
        engine.setSpeechRate(rate.coerceIn(0.7f, 1.4f))

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
        }
        val utteranceId = UUID.randomUUID().toString()
        _isSpeaking.value = true
        onStart()
        val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result == TextToSpeech.ERROR) {
            finishOverlay()
            return false
        }
        return true
    }

    fun playClip(
        uriString: String,
        volume: Float,
        onStart: () -> Unit = {},
        onComplete: () -> Unit = {}
    ): Boolean {
        stopOverlay(invokeCallback = false)
        activeCallback = onComplete

        val player = ensureClipPlayer()
        return try {
            val uri = Uri.parse(uriString)
            player.volume = volume.coerceIn(0f, 1f)
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            _isSpeaking.value = true
            onStart()
            player.play()
            true
        } catch (_: Exception) {
            _statusMessage.value = "Erro ao reproduzir áudio gravado."
            finishOverlay()
            false
        }
    }

    fun updateOverlayVolume(volume: Float) {
        clipPlayer?.volume = volume.coerceIn(0f, 1f)
    }

    fun stopOverlay(invokeCallback: Boolean = true) {
        runCatching { tts?.stop() }
        runCatching { clipPlayer?.stop() }
        _isSpeaking.value = false
        val cb = activeCallback
        activeCallback = null
        if (invokeCallback) cb?.invoke()
    }

    private fun finishOverlay() {
        _isSpeaking.value = false
        val cb = activeCallback
        activeCallback = null
        cb?.invoke()
    }

    private fun ensureClipPlayer(): ExoPlayer {
        clipPlayer?.let { return it }
        return ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_ASSISTANT)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                false // Main service manages audio focus and ducks music
            )
            .build()
            .also { player ->
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            finishOverlay()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        _statusMessage.value = "Não foi possível abrir o arquivo de áudio da vinheta."
                        finishOverlay()
                    }
                })
                clipPlayer = player
            }
    }

    fun release() {
        stopOverlay(invokeCallback = false)
        runCatching { tts?.shutdown() }
        tts = null
        runCatching { clipPlayer?.release() }
        clipPlayer = null
    }
}
