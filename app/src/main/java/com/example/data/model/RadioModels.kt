package com.example.data.model

import com.squareup.moshi.JsonClass

enum class OperationMode(val labelPt: String, val descPt: String) {
    AUTOMATIC(
        "Automático",
        "Músicas, DJs, vinhetas e grade executam sozinhos 24h."
    ),
    SEMI_AUTOMATIC(
        "Semiautomático",
        "Músicas tocam em sequência; DJ e vinhetas podem ser acionados."
    ),
    MANUAL(
        "Manual",
        "Você controla totalmente faixas, anúncios e locuções."
    )
}

enum class DjGender(val labelPt: String, val stageName: String, val styleDesc: String) {
    MALE(
        "DJ Masculino",
        "Locutor Rafael",
        "Voz masculina animada, estilo locutor profissional de rádio."
    ),
    FEMALE(
        "DJ Feminino",
        "Locutora Camila",
        "Voz feminina alegre, descontraída e motivacional."
    )
}

enum class DjVoiceMode(val labelPt: String) {
    TTS("Síntese de voz (TTS)"),
    RECORDED("Áudios gravados"),
    HYBRID("Alternar TTS + gravados")
}

enum class RepeatModeOption(val labelPt: String) {
    OFF("Sem repetição"),
    ALL("Repetir tudo"),
    ONE("Repetir faixa")
}

enum class ClipCategory(val labelPt: String) {
    VINHETA("Vinheta"),
    LOCUCAO("Locução"),
    COMERCIAL("Comercial"),
    MOTIVACIONAL("Motivacional"),
    COMUNICADO("Comunicado")
}

enum class SourcePlatform(
    val labelPt: String,
    val directStreamCapable: Boolean,
    val complianceNote: String
) {
    ICECAST(
        "Icecast",
        true,
        "Reprodução direta compatível via Media3 / ExoPlayer."
    ),
    SHOUTCAST(
        "SHOUTcast",
        true,
        "Reprodução direta compatível via Media3 / ExoPlayer."
    ),
    ONLINE_RADIO(
        "Rádio Online",
        true,
        "Fluxo HTTP/HTTPS, MP3, AAC ou HLS reproduzido diretamente."
    ),
    DIRECT_AUDIO(
        "Link Direto de Áudio",
        true,
        "URL direta MP3, WAV, AAC, FLAC ou M3U8 reproduzida no app."
    ),
    YOUTUBE(
        "YouTube",
        false,
        "Abertura autorizada pelo app oficial YouTube ou navegador, respeitando os termos da plataforma."
    ),
    YOUTUBE_MUSIC(
        "YouTube Music",
        false,
        "Abertura autorizada pelo app oficial YouTube Music ou navegador, respeitando os termos da plataforma."
    ),
    SPOTIFY(
        "Spotify",
        false,
        "Abertura autorizada pelo app oficial Spotify ou navegador, respeitando os termos da plataforma."
    )
}

enum class ScheduleActionType(val labelPt: String) {
    PLAYLIST("Tocar Playlist"),
    DJ_ANNOUNCEMENT("Locução do DJ"),
    VOICE_CLIP("Vinheta / Áudio"),
    MOTIVATIONAL("Mensagem Motivacional"),
    COMMERCIAL("Anúncio Comercial"),
    EXTERNAL_STREAM("Link / Rádio Online")
}

enum class BroadcastStatus(val labelPt: String) {
    STOPPED("FORA DO AR"),
    PLAYING("NO AR"),
    PAUSED("PAUSADO"),
    BUFFERING("CONECTANDO..."),
    ANNOUNCING("LOCUÇÃO NO AR"),
    ERROR("SINAL INTERROMPIDO")
}

data class AudioOutputInfo(
    val id: Int,
    val name: String,
    val typeLabel: String,
    val isExternal: Boolean
)

data class RadioPreferencesState(
    val stationName: String = "Rádio Academia Totus Tuus",
    val stationLogoUri: String? = null,
    val operationMode: OperationMode = OperationMode.AUTOMATIC,
    val activeDj: DjGender = DjGender.MALE,
    val autoAlternateDj: Boolean = true,
    val djVoiceMode: DjVoiceMode = DjVoiceMode.HYBRID,
    val djFrequencyTracks: Int = 3,
    val maleVoicePitch: Float = 0.88f,
    val maleVoiceRate: Float = 1.03f,
    val femaleVoicePitch: Float = 1.15f,
    val femaleVoiceRate: Float = 1.05f,
    val maleVoiceName: String? = null,
    val femaleVoiceName: String? = null,
    val musicVolume: Float = 0.85f,
    val djVolume: Float = 1.0f,
    val jingleVolume: Float = 0.95f,
    val adVolume: Float = 0.95f,
    val masterVolume: Float = 0.9f,
    val fadeDurationMs: Int = 1800,
    val crossfadeEnabled: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.ALL,
    val activePlaylistId: Long? = null,
    val autoResumeAfterInterruption: Boolean = true,
    val duckMusicDuringDj: Boolean = true
)

data class BroadcastRuntimeState(
    val status: BroadcastStatus = BroadcastStatus.STOPPED,
    val currentTitle: String = "Pronto para transmitir",
    val currentSubtitle: String = "Selecione uma música, playlist ou rádio online",
    val currentGenre: String = "Estúdio",
    val currentTrackId: Long? = null,
    val currentSourceId: Long? = null,
    val currentPositionMs: Long = 0L,
    val currentDurationMs: Long = 0L,
    val activeDj: DjGender = DjGender.MALE,
    val isDjSpeaking: Boolean = false,
    val activeDjText: String = "",
    val queueSize: Int = 0,
    val queueIndex: Int = 0,
    val tracksSinceLastDj: Int = 0,
    val isLiveStream: Boolean = false,
    val errorMessage: String? = null,
    val nextScheduledLabel: String? = null,
    val activeOutputLabel: String = "Alto-falante do aparelho",
    val isConnectedToExternalAudio: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BackupTrack(
    val title: String,
    val artist: String,
    val genre: String,
    val uriString: String,
    val durationMs: Long,
    val mimeType: String?
)

@JsonClass(generateAdapter = true)
data class BackupPlaylist(
    val name: String,
    val description: String,
    val trackUris: List<String>
)

@JsonClass(generateAdapter = true)
data class BackupExternalSource(
    val name: String,
    val url: String,
    val platform: String,
    val genre: String,
    val notes: String
)

@JsonClass(generateAdapter = true)
data class BackupVoiceClip(
    val name: String,
    val category: String,
    val uriString: String,
    val isRecordedInApp: Boolean,
    val durationMs: Long,
    val transcript: String
)

@JsonClass(generateAdapter = true)
data class BackupDjScript(
    val title: String,
    val text: String,
    val djGender: String,
    val category: String,
    val enabled: Boolean
)

@JsonClass(generateAdapter = true)
data class BackupScheduleItem(
    val title: String,
    val hour: Int,
    val minute: Int,
    val daysMask: Int,
    val actionType: String,
    val targetId: Long?,
    val customMessage: String,
    val enabled: Boolean
)

@JsonClass(generateAdapter = true)
data class BackupSettings(
    val stationName: String,
    val operationMode: String,
    val activeDj: String,
    val autoAlternateDj: Boolean,
    val djVoiceMode: String,
    val djFrequencyTracks: Int,
    val musicVolume: Float,
    val djVolume: Float,
    val jingleVolume: Float,
    val adVolume: Float,
    val masterVolume: Float,
    val fadeDurationMs: Int,
    val crossfadeEnabled: Boolean,
    val shuffleEnabled: Boolean,
    val repeatMode: String,
    val duckMusicDuringDj: Boolean
)

@JsonClass(generateAdapter = true)
data class RadioBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val settings: BackupSettings,
    val tracks: List<BackupTrack>,
    val playlists: List<BackupPlaylist>,
    val externalSources: List<BackupExternalSource>,
    val voiceClips: List<BackupVoiceClip>,
    val djScripts: List<BackupDjScript>,
    val scheduleItems: List<BackupScheduleItem>
)

object ScheduleDaysHelper {
    // Bit positions: 0=Dom(Sun), 1=Seg(Mon), 2=Ter(Tue), 3=Qua(Wed), 4=Qui(Thu), 5=Sex(Fri), 6=Sab(Sat)
    const val ALL_DAYS = 0b1111111
    const val WEEKDAYS = 0b0111110
    const val WEEKEND = 0b1000001
    val SHORT_LABELS = listOf("D", "S", "T", "Q", "Q", "S", "S")
    val FULL_LABELS = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")

    fun isDayEnabled(mask: Int, dayIndex: Int): Boolean = (mask and (1 shl dayIndex)) != 0

    fun toggleDay(mask: Int, dayIndex: Int): Int = mask xor (1 shl dayIndex)

    fun formatMask(mask: Int): String = when (mask) {
        ALL_DAYS -> "Todos os dias"
        WEEKDAYS -> "Seg a Sex"
        WEEKEND -> "Sáb e Dom"
        0 -> "Nenhum dia"
        else -> (0..6).filter { isDayEnabled(mask, it) }.joinToString(", ") { FULL_LABELS[it] }
    }

    fun calendarDayToBitIndex(calendarDayOfWeek: Int): Int {
        // Calendar.SUNDAY == 1 -> bit 0 ... Calendar.SATURDAY == 7 -> bit 6
        return (calendarDayOfWeek - 1).coerceIn(0, 6)
    }
}
