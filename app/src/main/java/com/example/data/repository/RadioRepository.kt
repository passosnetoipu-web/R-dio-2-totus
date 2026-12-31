package com.example.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.db.DjScriptEntity
import com.example.data.db.ExternalSourceEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackCrossRef
import com.example.data.db.PlaylistWithTracks
import com.example.data.db.RadioDatabase
import com.example.data.db.RadioPreferences
import com.example.data.db.ScheduleItemEntity
import com.example.data.db.TrackEntity
import com.example.data.db.VoiceClipEntity
import com.example.data.model.BackupDjScript
import com.example.data.model.BackupExternalSource
import com.example.data.model.BackupPlaylist
import com.example.data.model.BackupScheduleItem
import com.example.data.model.BackupSettings
import com.example.data.model.BackupTrack
import com.example.data.model.BackupVoiceClip
import com.example.data.model.ClipCategory
import com.example.data.model.DjGender
import com.example.data.model.DjVoiceMode
import com.example.data.model.OperationMode
import com.example.data.model.RadioBackupPayload
import com.example.data.model.RadioPreferencesState
import com.example.data.model.RepeatModeOption
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class RadioRepository(
    private val context: Context,
    private val database: RadioDatabase,
    val preferences: RadioPreferences
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val backupAdapter = moshi.adapter(RadioBackupPayload::class.java).indent("  ")

    val tracks: Flow<List<TrackEntity>> = database.trackDao().observeAll()
    val playlists: Flow<List<PlaylistWithTracks>> = database.playlistDao().observePlaylistsWithTracks()
    val externalSources: Flow<List<ExternalSourceEntity>> = database.externalSourceDao().observeAll()
    val voiceClips: Flow<List<VoiceClipEntity>> = database.voiceClipDao().observeAll()
    val djScripts: Flow<List<DjScriptEntity>> = database.djScriptDao().observeAll()
    val scheduleItems: Flow<List<ScheduleItemEntity>> = database.scheduleDao().observeAll()
    val preferencesState: Flow<RadioPreferencesState> = preferences.stateFlow

    // --- Tracks & SAF Audio Import ---

    suspend fun importAudioUris(uris: List<Uri>, defaultGenre: String = "Treino"): Int =
        withContext(Dispatchers.IO) {
            var imported = 0
            val resolver = context.contentResolver
            for (uri in uris) {
                runCatching {
                    resolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val uriStr = uri.toString()
                if (database.trackDao().getByUri(uriStr) != null) continue

                val meta = extractAudioMetadata(uri)
                val insertedId = database.trackDao().insert(
                    TrackEntity(
                        title = meta.title,
                        artist = meta.artist,
                        genre = meta.genre.ifBlank { defaultGenre },
                        uriString = uriStr,
                        durationMs = meta.durationMs,
                        mimeType = resolver.getType(uri)
                    )
                )
                if (insertedId > 0L) imported++
            }
            imported
        }

    suspend fun getAllTracks(): List<TrackEntity> = database.trackDao().getAll()

    suspend fun updateTrack(track: TrackEntity) = database.trackDao().update(track)

    suspend fun deleteTrack(track: TrackEntity) = database.trackDao().delete(track)

    // --- Playlists ---

    suspend fun createPlaylist(name: String, description: String = ""): Long {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return -1L
        return database.playlistDao().insert(
            PlaylistEntity(name = cleanName, description = description.trim())
        )
    }

    suspend fun renamePlaylist(id: Long, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isNotBlank()) database.playlistDao().rename(id, cleanName)
    }

    suspend fun deletePlaylist(id: Long) {
        database.playlistDao().deleteById(id)
        if (preferences.current().activePlaylistId == id) {
            preferences.setActivePlaylistId(null)
        }
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        database.playlistDao().addTrackToPlaylist(
            PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId)
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        database.playlistDao().removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun getPlaylistTracks(playlistId: Long): List<TrackEntity> =
        database.playlistDao().getPlaylistWithTracks(playlistId)?.tracks.orEmpty()

    // --- External Sources ---

    suspend fun saveExternalSource(source: ExternalSourceEntity): Long =
        database.externalSourceDao().insert(source)

    suspend fun updateExternalSource(source: ExternalSourceEntity) =
        database.externalSourceDao().update(source)

    suspend fun deleteExternalSource(id: Long) =
        database.externalSourceDao().deleteById(id)

    suspend fun getExternalSourceById(id: Long): ExternalSourceEntity? =
        database.externalSourceDao().getById(id)

    // --- Voice Clips & Studio Recording ---

    suspend fun importVoiceClipUri(uri: Uri, name: String?, category: ClipCategory): Long =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val meta = extractAudioMetadata(uri)
            database.voiceClipDao().insert(
                VoiceClipEntity(
                    name = name?.trim().takeIf { !it.isNullOrBlank() } ?: meta.title,
                    category = category.name,
                    uriString = uri.toString(),
                    isRecordedInApp = false,
                    durationMs = meta.durationMs
                )
            )
        }

    suspend fun saveRecordedClip(
        file: File,
        name: String,
        category: ClipCategory,
        durationMs: Long,
        transcript: String = ""
    ): Long = database.voiceClipDao().insert(
        VoiceClipEntity(
            name = name.trim().ifBlank { "Gravação ${category.labelPt}" },
            category = category.name,
            uriString = Uri.fromFile(file).toString(),
            isRecordedInApp = true,
            durationMs = durationMs,
            transcript = transcript.trim()
        )
    )

    suspend fun updateVoiceClip(clip: VoiceClipEntity) = database.voiceClipDao().update(clip)

    suspend fun deleteVoiceClip(clip: VoiceClipEntity) {
        database.voiceClipDao().deleteById(clip.id)
        if (clip.isRecordedInApp) {
            runCatching {
                val path = Uri.parse(clip.uriString).path
                if (path != null) File(path).delete()
            }
        }
    }

    suspend fun getAllVoiceClips(): List<VoiceClipEntity> = database.voiceClipDao().getAll()

    suspend fun getVoiceClipById(id: Long): VoiceClipEntity? = database.voiceClipDao().getById(id)

    // --- DJ Scripts ---

    suspend fun saveDjScript(script: DjScriptEntity): Long = database.djScriptDao().insert(script)

    suspend fun updateDjScript(script: DjScriptEntity) = database.djScriptDao().update(script)

    suspend fun deleteDjScript(id: Long) = database.djScriptDao().deleteById(id)

    suspend fun getEnabledDjScripts(): List<DjScriptEntity> = database.djScriptDao().getEnabled()

    // --- Schedule ---

    suspend fun saveScheduleItem(item: ScheduleItemEntity): Long =
        database.scheduleDao().insert(item)

    suspend fun updateScheduleItem(item: ScheduleItemEntity) =
        database.scheduleDao().update(item)

    suspend fun deleteScheduleItem(id: Long) =
        database.scheduleDao().deleteById(id)

    suspend fun getEnabledSchedules(): List<ScheduleItemEntity> =
        database.scheduleDao().getEnabled()

    suspend fun markScheduleTriggered(id: Long, dayKey: String) =
        database.scheduleDao().markTriggered(id, dayKey)

    // --- Preferences Shortcuts ---

    suspend fun setStationName(name: String) = preferences.setStationName(name)
    suspend fun setStationLogoUri(uri: String?) = preferences.setStationLogoUri(uri)
    suspend fun setOperationMode(mode: OperationMode) = preferences.setOperationMode(mode)
    suspend fun setActiveDj(dj: DjGender) = preferences.setActiveDj(dj)
    suspend fun setAutoAlternateDj(enabled: Boolean) = preferences.setAutoAlternateDj(enabled)
    suspend fun setDjVoiceMode(mode: DjVoiceMode) = preferences.setDjVoiceMode(mode)
    suspend fun setDjFrequencyTracks(count: Int) = preferences.setDjFrequencyTracks(count)
    suspend fun setVoiceTuning(dj: DjGender, pitch: Float, rate: Float, voiceName: String?) =
        preferences.setVoiceTuning(dj, pitch, rate, voiceName)
    suspend fun setMusicVolume(v: Float) = preferences.setMusicVolume(v)
    suspend fun setDjVolume(v: Float) = preferences.setDjVolume(v)
    suspend fun setJingleVolume(v: Float) = preferences.setJingleVolume(v)
    suspend fun setAdVolume(v: Float) = preferences.setAdVolume(v)
    suspend fun setMasterVolume(v: Float) = preferences.setMasterVolume(v)
    suspend fun setFadeDurationMs(ms: Int) = preferences.setFadeDurationMs(ms)
    suspend fun setCrossfadeEnabled(enabled: Boolean) = preferences.setCrossfadeEnabled(enabled)
    suspend fun setShuffleEnabled(enabled: Boolean) = preferences.setShuffleEnabled(enabled)
    suspend fun setRepeatMode(mode: RepeatModeOption) = preferences.setRepeatMode(mode)
    suspend fun setActivePlaylistId(playlistId: Long?) = preferences.setActivePlaylistId(playlistId)
    suspend fun setDuckMusicDuringDj(enabled: Boolean) = preferences.setDuckMusicDuringDj(enabled)
    suspend fun setAutoResume(enabled: Boolean) = preferences.setAutoResume(enabled)

    // --- Backup & Restore (JSON via Moshi + SAF) ---

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val prefs = preferences.current()
        val tracks = database.trackDao().getAll()
        val playlists = database.playlistDao().getAll()
        val crossRefs = database.playlistDao().getAllCrossRefs()
        val trackIdToUri = tracks.associate { it.id to it.uriString }

        val backupPlaylists = playlists.map { pl ->
            val uris = crossRefs
                .filter { it.playlistId == pl.id }
                .mapNotNull { trackIdToUri[it.trackId] }
            BackupPlaylist(name = pl.name, description = pl.description, trackUris = uris)
        }

        val payload = RadioBackupPayload(
            settings = BackupSettings(
                stationName = prefs.stationName,
                operationMode = prefs.operationMode.name,
                activeDj = prefs.activeDj.name,
                autoAlternateDj = prefs.autoAlternateDj,
                djVoiceMode = prefs.djVoiceMode.name,
                djFrequencyTracks = prefs.djFrequencyTracks,
                musicVolume = prefs.musicVolume,
                djVolume = prefs.djVolume,
                jingleVolume = prefs.jingleVolume,
                adVolume = prefs.adVolume,
                masterVolume = prefs.masterVolume,
                fadeDurationMs = prefs.fadeDurationMs,
                crossfadeEnabled = prefs.crossfadeEnabled,
                shuffleEnabled = prefs.shuffleEnabled,
                repeatMode = prefs.repeatMode.name,
                duckMusicDuringDj = prefs.duckMusicDuringDj
            ),
            tracks = tracks.map {
                BackupTrack(
                    title = it.title,
                    artist = it.artist,
                    genre = it.genre,
                    uriString = it.uriString,
                    durationMs = it.durationMs,
                    mimeType = it.mimeType
                )
            },
            playlists = backupPlaylists,
            externalSources = database.externalSourceDao().getAll().map {
                BackupExternalSource(
                    name = it.name,
                    url = it.url,
                    platform = it.platform,
                    genre = it.genre,
                    notes = it.notes
                )
            },
            voiceClips = database.voiceClipDao().getAll().map {
                BackupVoiceClip(
                    name = it.name,
                    category = it.category,
                    uriString = it.uriString,
                    isRecordedInApp = it.isRecordedInApp,
                    durationMs = it.durationMs,
                    transcript = it.transcript
                )
            },
            djScripts = database.djScriptDao().getAll().map {
                BackupDjScript(
                    title = it.title,
                    text = it.text,
                    djGender = it.djGender,
                    category = it.category,
                    enabled = it.enabled
                )
            },
            scheduleItems = database.scheduleDao().getAll().map {
                BackupScheduleItem(
                    title = it.title,
                    hour = it.hour,
                    minute = it.minute,
                    daysMask = it.daysMask,
                    actionType = it.actionType,
                    targetId = it.targetId,
                    customMessage = it.customMessage,
                    enabled = it.enabled
                )
            }
        )
        backupAdapter.toJson(payload)
    }

    suspend fun importBackupJson(json: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = backupAdapter.fromJson(json)
                ?: throw IllegalArgumentException("Arquivo de backup inválido.")

            preferences.applyBackupSettings(payload.settings)

            // Restore tracks (ignoring duplicates by URI)
            val uriToId = mutableMapOf<String, Long>()
            for (bt in payload.tracks) {
                val existing = database.trackDao().getByUri(bt.uriString)
                val id = existing?.id ?: database.trackDao().insert(
                    TrackEntity(
                        title = bt.title,
                        artist = bt.artist,
                        genre = bt.genre,
                        uriString = bt.uriString,
                        durationMs = bt.durationMs,
                        mimeType = bt.mimeType
                    )
                )
                if (id > 0L) uriToId[bt.uriString] = id
            }

            // Restore playlists
            val existingPlaylistNames = database.playlistDao().getAll().associateBy { it.name.lowercase() }
            for (bp in payload.playlists) {
                val plId = existingPlaylistNames[bp.name.lowercase()]?.id
                    ?: database.playlistDao().insert(
                        PlaylistEntity(name = bp.name, description = bp.description)
                    )
                for (uri in bp.trackUris) {
                    val tId = uriToId[uri] ?: continue
                    database.playlistDao().addTrackToPlaylist(
                        PlaylistTrackCrossRef(playlistId = plId, trackId = tId)
                    )
                }
            }

            // Restore external sources (avoid exact URL duplicates)
            val existingUrls = database.externalSourceDao().getAll().map { it.url.trim().lowercase() }.toSet()
            for (bs in payload.externalSources) {
                if (bs.url.trim().lowercase() !in existingUrls) {
                    database.externalSourceDao().insert(
                        ExternalSourceEntity(
                            name = bs.name,
                            url = bs.url,
                            platform = bs.platform,
                            genre = bs.genre,
                            notes = bs.notes
                        )
                    )
                }
            }

            // Restore DJ scripts (avoid exact title+text duplicates)
            val existingScriptKeys = database.djScriptDao().getAll().map { "${it.title}|${it.text}" }.toSet()
            for (sc in payload.djScripts) {
                if ("${sc.title}|${sc.text}" !in existingScriptKeys) {
                    database.djScriptDao().insert(
                        DjScriptEntity(
                            title = sc.title,
                            text = sc.text,
                            djGender = sc.djGender,
                            category = sc.category,
                            enabled = sc.enabled
                        )
                    )
                }
            }

            // Restore schedule items (avoid exact title+hour+minute duplicates)
            val existingScheduleKeys = database.scheduleDao().getAll()
                .map { "${it.title}|${it.hour}:${it.minute}" }.toSet()
            for (sch in payload.scheduleItems) {
                if ("${sch.title}|${sch.hour}:${sch.minute}" !in existingScheduleKeys) {
                    database.scheduleDao().insert(
                        ScheduleItemEntity(
                            title = sch.title,
                            hour = sch.hour,
                            minute = sch.minute,
                            daysMask = sch.daysMask,
                            actionType = sch.actionType,
                            targetId = sch.targetId,
                            customMessage = sch.customMessage,
                            enabled = sch.enabled
                        )
                    )
                }
            }

            "Restaurado: ${payload.tracks.size} músicas, ${payload.playlists.size} playlists, ${payload.externalSources.size} fontes, ${payload.djScripts.size} roteiros e ${payload.scheduleItems.size} agendamentos."
        }
    }

    private data class AudioMeta(
        val title: String,
        val artist: String,
        val genre: String,
        val durationMs: Long
    )

    private fun extractAudioMetadata(uri: Uri): AudioMeta {
        var displayName: String? = null
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = c.getString(idx)
                }
            }
        }
        val cleanFilename = displayName
            ?.substringBeforeLast('.')
            ?.replace('_', ' ')
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "Faixa importada"

        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotBlank() } ?: cleanFilename
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()?.takeIf { it.isNotBlank() } ?: "Biblioteca Local"
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.trim()?.takeIf { it.isNotBlank() } ?: "Treino"
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            AudioMeta(title = title, artist = artist, genre = genre, durationMs = duration)
        } catch (_: Exception) {
            AudioMeta(title = cleanFilename, artist = "Biblioteca Local", genre = "Treino", durationMs = 0L)
        } finally {
            runCatching { retriever.release() }
        }
    }
}
