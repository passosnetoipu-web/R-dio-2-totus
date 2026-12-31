package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.DjScriptEntity
import com.example.data.db.ExternalSourceEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackCrossRef
import com.example.data.db.RadioDatabase
import com.example.data.db.RadioPreferences
import com.example.data.db.ScheduleItemEntity
import com.example.data.db.TrackEntity
import com.example.data.model.ScheduleDaysHelper
import com.example.data.repository.RadioRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: RadioDatabase
    private lateinit var repo: RadioRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, RadioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = RadioRepository(context, db, RadioPreferences(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Rádio Totus Tuus", appName)
        assertEquals("Rádio Academia Totus Tuus", context.getString(R.string.station_full_name))
    }

    @Test
    fun `room database persists tracks playlists sources scripts and schedules`() = runBlocking {
        val trackId = db.trackDao().insert(
            TrackEntity(
                title = "Energia Máxima",
                artist = "Studio Beat",
                genre = "Eletrônica",
                uriString = "content://media/audio/1",
                durationMs = 185_000L
            )
        )
        val playlistId = db.playlistDao().insert(
            PlaylistEntity(name = "Treino HIIT", description = "Alta intensidade")
        )
        db.playlistDao().addTrackToPlaylist(
            PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId)
        )
        val loadedPlaylist = db.playlistDao().getPlaylistWithTracks(playlistId)
        assertEquals(1, loadedPlaylist?.tracks?.size)
        assertEquals("Energia Máxima", loadedPlaylist?.tracks?.first()?.title)

        db.externalSourceDao().insert(
            ExternalSourceEntity(
                name = "Rádio Fitness Icecast",
                url = "https://stream.example.com/fitness.mp3",
                platform = "ICECAST",
                genre = "Eletrônica"
            )
        )
        db.djScriptDao().insert(
            DjScriptEntity(
                title = "Vinheta Teste",
                text = "Rádio Academia Totus Tuus: energia que transforma!",
                djGender = "BOTH",
                category = "VINHETA"
            )
        )
        db.scheduleDao().insert(
            ScheduleItemEntity(
                title = "Abertura",
                hour = 6,
                minute = 0,
                daysMask = ScheduleDaysHelper.ALL_DAYS,
                actionType = "DJ_ANNOUNCEMENT",
                customMessage = "Bom dia! Você está na Rádio Academia Totus Tuus!"
            )
        )

        assertEquals(1, db.externalSourceDao().getAll().size)
        assertEquals(1, db.djScriptDao().getAll().size)
        assertEquals(1, db.scheduleDao().getAll().size)

        // Export and verify backup JSON contains station data
        val backupJson = repo.exportBackupJson()
        assertTrue(backupJson.contains("Energia Máxima"))
        assertTrue(backupJson.contains("Treino HIIT"))
        assertTrue(backupJson.contains("Rádio Fitness Icecast"))

        // Import into cleared DB and verify round-trip succeeds
        val restored = repo.importBackupJson(backupJson)
        assertTrue(restored.isSuccess)
        assertEquals(1, repo.tracks.first().size)
    }
}
