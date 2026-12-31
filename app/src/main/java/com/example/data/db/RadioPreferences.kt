package com.example.data.db

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BackupSettings
import com.example.data.model.DjGender
import com.example.data.model.DjVoiceMode
import com.example.data.model.OperationMode
import com.example.data.model.RadioPreferencesState
import com.example.data.model.RepeatModeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.radioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "totus_tuus_radio_prefs"
)

class RadioPreferences(private val context: Context) {

    private object Keys {
        val STATION_NAME = stringPreferencesKey("station_name")
        val STATION_LOGO_URI = stringPreferencesKey("station_logo_uri")
        val OPERATION_MODE = stringPreferencesKey("operation_mode")
        val ACTIVE_DJ = stringPreferencesKey("active_dj")
        val AUTO_ALTERNATE_DJ = booleanPreferencesKey("auto_alternate_dj")
        val DJ_VOICE_MODE = stringPreferencesKey("dj_voice_mode")
        val DJ_FREQUENCY_TRACKS = intPreferencesKey("dj_frequency_tracks")
        val MALE_PITCH = floatPreferencesKey("male_pitch")
        val MALE_RATE = floatPreferencesKey("male_rate")
        val FEMALE_PITCH = floatPreferencesKey("female_pitch")
        val FEMALE_RATE = floatPreferencesKey("female_rate")
        val MALE_VOICE_NAME = stringPreferencesKey("male_voice_name")
        val FEMALE_VOICE_NAME = stringPreferencesKey("female_voice_name")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val DJ_VOLUME = floatPreferencesKey("dj_volume")
        val JINGLE_VOLUME = floatPreferencesKey("jingle_volume")
        val AD_VOLUME = floatPreferencesKey("ad_volume")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val FADE_DURATION_MS = intPreferencesKey("fade_duration_ms")
        val CROSSFADE_ENABLED = booleanPreferencesKey("crossfade_enabled")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val ACTIVE_PLAYLIST_ID = longPreferencesKey("active_playlist_id")
        val AUTO_RESUME = booleanPreferencesKey("auto_resume")
        val DUCK_MUSIC = booleanPreferencesKey("duck_music")
    }

    val stateFlow: Flow<RadioPreferencesState> = context.radioDataStore.data.map { prefs ->
        RadioPreferencesState(
            stationName = prefs[Keys.STATION_NAME] ?: "Rádio Academia Totus Tuus",
            stationLogoUri = prefs[Keys.STATION_LOGO_URI]?.takeIf { it.isNotBlank() },
            operationMode = safeEnum(prefs[Keys.OPERATION_MODE], OperationMode.AUTOMATIC),
            activeDj = safeEnum(prefs[Keys.ACTIVE_DJ], DjGender.MALE),
            autoAlternateDj = prefs[Keys.AUTO_ALTERNATE_DJ] ?: true,
            djVoiceMode = safeEnum(prefs[Keys.DJ_VOICE_MODE], DjVoiceMode.HYBRID),
            djFrequencyTracks = (prefs[Keys.DJ_FREQUENCY_TRACKS] ?: 3).coerceIn(1, 20),
            maleVoicePitch = prefs[Keys.MALE_PITCH] ?: 0.88f,
            maleVoiceRate = prefs[Keys.MALE_RATE] ?: 1.03f,
            femaleVoicePitch = prefs[Keys.FEMALE_PITCH] ?: 1.15f,
            femaleVoiceRate = prefs[Keys.FEMALE_RATE] ?: 1.05f,
            maleVoiceName = prefs[Keys.MALE_VOICE_NAME],
            femaleVoiceName = prefs[Keys.FEMALE_VOICE_NAME],
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.85f,
            djVolume = prefs[Keys.DJ_VOLUME] ?: 1.0f,
            jingleVolume = prefs[Keys.JINGLE_VOLUME] ?: 0.95f,
            adVolume = prefs[Keys.AD_VOLUME] ?: 0.95f,
            masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.9f,
            fadeDurationMs = (prefs[Keys.FADE_DURATION_MS] ?: 1800).coerceIn(0, 6000),
            crossfadeEnabled = prefs[Keys.CROSSFADE_ENABLED] ?: true,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = safeEnum(prefs[Keys.REPEAT_MODE], RepeatModeOption.ALL),
            activePlaylistId = prefs[Keys.ACTIVE_PLAYLIST_ID]?.takeIf { it > 0L },
            autoResumeAfterInterruption = prefs[Keys.AUTO_RESUME] ?: true,
            duckMusicDuringDj = prefs[Keys.DUCK_MUSIC] ?: true
        )
    }

    suspend fun current(): RadioPreferencesState = stateFlow.first()

    suspend fun setStationName(name: String) {
        context.radioDataStore.edit { it[Keys.STATION_NAME] = name.trim().ifBlank { "Rádio Academia Totus Tuus" } }
    }

    suspend fun setStationLogoUri(uri: String?) {
        context.radioDataStore.edit {
            if (uri.isNullOrBlank()) it.remove(Keys.STATION_LOGO_URI)
            else it[Keys.STATION_LOGO_URI] = uri
        }
    }

    suspend fun setOperationMode(mode: OperationMode) {
        context.radioDataStore.edit { it[Keys.OPERATION_MODE] = mode.name }
    }

    suspend fun setActiveDj(dj: DjGender) {
        context.radioDataStore.edit { it[Keys.ACTIVE_DJ] = dj.name }
    }

    suspend fun setAutoAlternateDj(enabled: Boolean) {
        context.radioDataStore.edit { it[Keys.AUTO_ALTERNATE_DJ] = enabled }
    }

    suspend fun setDjVoiceMode(mode: DjVoiceMode) {
        context.radioDataStore.edit { it[Keys.DJ_VOICE_MODE] = mode.name }
    }

    suspend fun setDjFrequencyTracks(count: Int) {
        context.radioDataStore.edit { it[Keys.DJ_FREQUENCY_TRACKS] = count.coerceIn(1, 20) }
    }

    suspend fun setVoiceTuning(dj: DjGender, pitch: Float, rate: Float, voiceName: String?) {
        context.radioDataStore.edit {
            if (dj == DjGender.MALE) {
                it[Keys.MALE_PITCH] = pitch.coerceIn(0.6f, 1.4f)
                it[Keys.MALE_RATE] = rate.coerceIn(0.75f, 1.4f)
                if (voiceName.isNullOrBlank()) it.remove(Keys.MALE_VOICE_NAME)
                else it[Keys.MALE_VOICE_NAME] = voiceName
            } else {
                it[Keys.FEMALE_PITCH] = pitch.coerceIn(0.6f, 1.5f)
                it[Keys.FEMALE_RATE] = rate.coerceIn(0.75f, 1.4f)
                if (voiceName.isNullOrBlank()) it.remove(Keys.FEMALE_VOICE_NAME)
                else it[Keys.FEMALE_VOICE_NAME] = voiceName
            }
        }
    }

    suspend fun setMusicVolume(v: Float) {
        context.radioDataStore.edit { it[Keys.MUSIC_VOLUME] = v.coerceIn(0f, 1f) }
    }

    suspend fun setDjVolume(v: Float) {
        context.radioDataStore.edit { it[Keys.DJ_VOLUME] = v.coerceIn(0f, 1f) }
    }

    suspend fun setJingleVolume(v: Float) {
        context.radioDataStore.edit { it[Keys.JINGLE_VOLUME] = v.coerceIn(0f, 1f) }
    }

    suspend fun setAdVolume(v: Float) {
        context.radioDataStore.edit { it[Keys.AD_VOLUME] = v.coerceIn(0f, 1f) }
    }

    suspend fun setMasterVolume(v: Float) {
        context.radioDataStore.edit { it[Keys.MASTER_VOLUME] = v.coerceIn(0f, 1f) }
    }

    suspend fun setFadeDurationMs(ms: Int) {
        context.radioDataStore.edit { it[Keys.FADE_DURATION_MS] = ms.coerceIn(0, 6000) }
    }

    suspend fun setCrossfadeEnabled(enabled: Boolean) {
        context.radioDataStore.edit { it[Keys.CROSSFADE_ENABLED] = enabled }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.radioDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(mode: RepeatModeOption) {
        context.radioDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }

    suspend fun setActivePlaylistId(playlistId: Long?) {
        context.radioDataStore.edit {
            if (playlistId == null || playlistId <= 0L) it.remove(Keys.ACTIVE_PLAYLIST_ID)
            else it[Keys.ACTIVE_PLAYLIST_ID] = playlistId
        }
    }

    suspend fun setDuckMusicDuringDj(enabled: Boolean) {
        context.radioDataStore.edit { it[Keys.DUCK_MUSIC] = enabled }
    }

    suspend fun setAutoResume(enabled: Boolean) {
        context.radioDataStore.edit { it[Keys.AUTO_RESUME] = enabled }
    }

    suspend fun applyBackupSettings(settings: BackupSettings) {
        context.radioDataStore.edit {
            it[Keys.STATION_NAME] = settings.stationName
            it[Keys.OPERATION_MODE] = settings.operationMode
            it[Keys.ACTIVE_DJ] = settings.activeDj
            it[Keys.AUTO_ALTERNATE_DJ] = settings.autoAlternateDj
            it[Keys.DJ_VOICE_MODE] = settings.djVoiceMode
            it[Keys.DJ_FREQUENCY_TRACKS] = settings.djFrequencyTracks.coerceIn(1, 20)
            it[Keys.MUSIC_VOLUME] = settings.musicVolume.coerceIn(0f, 1f)
            it[Keys.DJ_VOLUME] = settings.djVolume.coerceIn(0f, 1f)
            it[Keys.JINGLE_VOLUME] = settings.jingleVolume.coerceIn(0f, 1f)
            it[Keys.AD_VOLUME] = settings.adVolume.coerceIn(0f, 1f)
            it[Keys.MASTER_VOLUME] = settings.masterVolume.coerceIn(0f, 1f)
            it[Keys.FADE_DURATION_MS] = settings.fadeDurationMs.coerceIn(0, 6000)
            it[Keys.CROSSFADE_ENABLED] = settings.crossfadeEnabled
            it[Keys.SHUFFLE_ENABLED] = settings.shuffleEnabled
            it[Keys.REPEAT_MODE] = settings.repeatMode
            it[Keys.DUCK_MUSIC] = settings.duckMusicDuringDj
        }
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String?, default: T): T {
        if (name == null) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}
