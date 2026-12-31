package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks ORDER BY title COLLATE NOCASE ASC")
    suspend fun getAll(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TrackEntity?

    @Query("SELECT * FROM tracks WHERE uriString = :uri LIMIT 1")
    suspend fun getByUri(uri: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(track: TrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(tracks: List<TrackEntity>): List<Long>

    @Update
    suspend fun update(track: TrackEntity)

    @Delete
    suspend fun delete(track: TrackEntity)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt ASC")
    fun observePlaylistsWithTracks(): Flow<List<PlaylistWithTracks>>

    @Query("SELECT * FROM playlists ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAt ASC")
    suspend fun getAll(): List<PlaylistEntity>

    @Transaction
    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistWithTracks(playlistId: Long): PlaylistWithTracks?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playlist: PlaylistEntity): Long

    @Update
    suspend fun update(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToPlaylist(crossRef: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_track_cross_ref WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)

    @Query("SELECT * FROM playlist_track_cross_ref")
    suspend fun getAllCrossRefs(): List<PlaylistTrackCrossRef>
}

@Dao
interface ExternalSourceDao {
    @Query("SELECT * FROM external_sources ORDER BY sortOrder ASC, addedAt DESC")
    fun observeAll(): Flow<List<ExternalSourceEntity>>

    @Query("SELECT * FROM external_sources ORDER BY sortOrder ASC, addedAt DESC")
    suspend fun getAll(): List<ExternalSourceEntity>

    @Query("SELECT * FROM external_sources WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ExternalSourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(source: ExternalSourceEntity): Long

    @Update
    suspend fun update(source: ExternalSourceEntity)

    @Query("DELETE FROM external_sources WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface VoiceClipDao {
    @Query("SELECT * FROM voice_clips ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<VoiceClipEntity>>

    @Query("SELECT * FROM voice_clips ORDER BY addedAt DESC")
    suspend fun getAll(): List<VoiceClipEntity>

    @Query("SELECT * FROM voice_clips WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VoiceClipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(clip: VoiceClipEntity): Long

    @Update
    suspend fun update(clip: VoiceClipEntity)

    @Query("DELETE FROM voice_clips WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DjScriptDao {
    @Query("SELECT * FROM dj_scripts ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<DjScriptEntity>>

    @Query("SELECT * FROM dj_scripts ORDER BY createdAt ASC")
    suspend fun getAll(): List<DjScriptEntity>

    @Query("SELECT * FROM dj_scripts WHERE enabled = 1")
    suspend fun getEnabled(): List<DjScriptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(script: DjScriptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(scripts: List<DjScriptEntity>)

    @Update
    suspend fun update(script: DjScriptEntity)

    @Query("DELETE FROM dj_scripts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedule_items ORDER BY hour ASC, minute ASC")
    fun observeAll(): Flow<List<ScheduleItemEntity>>

    @Query("SELECT * FROM schedule_items ORDER BY hour ASC, minute ASC")
    suspend fun getAll(): List<ScheduleItemEntity>

    @Query("SELECT * FROM schedule_items WHERE enabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getEnabled(): List<ScheduleItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ScheduleItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ScheduleItemEntity>)

    @Update
    suspend fun update(item: ScheduleItemEntity)

    @Query("UPDATE schedule_items SET lastTriggeredDayKey = :dayKey WHERE id = :id")
    suspend fun markTriggered(id: Long, dayKey: String)

    @Query("DELETE FROM schedule_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}
