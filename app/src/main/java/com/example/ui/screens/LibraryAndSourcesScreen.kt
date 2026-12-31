package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.ExternalSourceEntity
import com.example.data.db.PlaylistWithTracks
import com.example.data.db.TrackEntity
import com.example.data.model.RadioPreferencesState
import com.example.data.model.RepeatModeOption
import com.example.data.model.SourcePlatform
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.components.formatDuration
import com.example.ui.theme.BroadcastGreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IcecastCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAirRed
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPewter
import com.example.ui.theme.YouTubeRed

@Composable
fun LibraryAndSourcesScreen(
    prefs: RadioPreferencesState,
    tracks: List<TrackEntity>,
    playlists: List<PlaylistWithTracks>,
    externalSources: List<ExternalSourceEntity>,
    selectedGenre: String,
    searchQuery: String,
    onGenreChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onImportAudioFiles: (List<Uri>, String) -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onUpdateTrack: (TrackEntity, String, String, String) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlayPlaylist: (PlaylistWithTracks) -> Unit,
    onAddTrackToPlaylist: (Long, Long) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSaveExternalSource: (Long, String, String, SourcePlatform, String, String) -> Unit,
    onDeleteExternalSource: (Long) -> Unit,
    onPlayOrOpenSource: (ExternalSourceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Biblioteca Local, 1 = Fontes & Links

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SectionHeader(
            title = if (activeTab == 0) "Biblioteca Musical" else "Fontes & Links Externos",
            subtitle = if (activeTab == 0) "${tracks.size} músicas · ${playlists.size} playlists"
            else "Rádios online, Icecast/SHOUTcast e plataformas oficiais"
        )
        Spacer(Modifier.height(12.dp))

        // Segmented top switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceCard, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Local & Playlists", "Fontes & Links").forEachIndexed { idx, title ->
                val selected = activeTab == idx
                Surface(
                    onClick = { activeTab = idx },
                    color = if (selected) GoldPrimary else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("library_tab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) ObsidianBg else TextPewter
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (activeTab == 0) {
            LocalLibraryContent(
                prefs = prefs,
                tracks = tracks,
                playlists = playlists,
                selectedGenre = selectedGenre,
                searchQuery = searchQuery,
                onGenreChange = onGenreChange,
                onSearchChange = onSearchChange,
                onImportAudioFiles = onImportAudioFiles,
                onPlayTrack = onPlayTrack,
                onUpdateTrack = onUpdateTrack,
                onDeleteTrack = onDeleteTrack,
                onCreatePlaylist = onCreatePlaylist,
                onRenamePlaylist = onRenamePlaylist,
                onDeletePlaylist = onDeletePlaylist,
                onPlayPlaylist = onPlayPlaylist,
                onAddTrackToPlaylist = onAddTrackToPlaylist,
                onRemoveTrackFromPlaylist = onRemoveTrackFromPlaylist,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat
            )
        } else {
            ExternalSourcesContent(
                sources = externalSources,
                onSaveSource = onSaveExternalSource,
                onDeleteSource = onDeleteExternalSource,
                onPlayOrOpenSource = onPlayOrOpenSource
            )
        }
    }
}

@Composable
private fun LocalLibraryContent(
    prefs: RadioPreferencesState,
    tracks: List<TrackEntity>,
    playlists: List<PlaylistWithTracks>,
    selectedGenre: String,
    searchQuery: String,
    onGenreChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onImportAudioFiles: (List<Uri>, String) -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onUpdateTrack: (TrackEntity, String, String, String) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlayPlaylist: (PlaylistWithTracks) -> Unit,
    onAddTrackToPlaylist: (Long, Long) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportAudioFiles(uris, if (selectedGenre == "Todos") "Treino" else selectedGenre)
        }
    }

    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistWithTracks?>(null) }
    var editTrackTarget by remember { mutableStateOf<TrackEntity?>(null) }
    var addToPlaylistTarget by remember { mutableStateOf<TrackEntity?>(null) }
    var expandedPlaylistId by remember { mutableStateOf<Long?>(null) }

    val allGenres = remember(tracks) {
        val base = listOf("Todos", "Treino", "Cardio", "Eletrônica", "Rock", "Pop", "Gospel", "Alongamento")
        (base + tracks.map { it.genre }.filter { it.isNotBlank() }).distinct()
    }

    val filteredTracks = remember(tracks, selectedGenre, searchQuery) {
        tracks.filter { track ->
            val genreOk = selectedGenre == "Todos" || track.genre.equals(selectedGenre, ignoreCase = true)
            val queryOk = searchQuery.isBlank() ||
                track.title.contains(searchQuery, ignoreCase = true) ||
                track.artist.contains(searchQuery, ignoreCase = true) ||
                track.genre.contains(searchQuery, ignoreCase = true)
            genreOk && queryOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // IMPORT + PLAYBACK MODE CONTROLS
        item {
            GoldPrimaryButton(
                text = "Importar Músicas (MP3, WAV, AAC, FLAC)",
                onClick = { filePicker.launch(arrayOf("audio/*")) },
                testTag = "import_audio_button",
                icon = {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = ObsidianBg)
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = onToggleShuffle,
                    color = if (prefs.shuffleEnabled) GoldContainer else SurfaceCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (prefs.shuffleEnabled) GoldPrimary else GoldPrimary.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("toggle_shuffle_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = null,
                            tint = if (prefs.shuffleEnabled) GoldBright else TextPewter,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (prefs.shuffleEnabled) "Aleatório" else "Sequencial",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (prefs.shuffleEnabled) GoldBright else TextIvory
                        )
                    }
                }
                Surface(
                    onClick = onCycleRepeat,
                    color = if (prefs.repeatMode != RepeatModeOption.OFF) GoldContainer else SurfaceCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (prefs.repeatMode != RepeatModeOption.OFF) GoldPrimary else GoldPrimary.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cycle_repeat_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (prefs.repeatMode == RepeatModeOption.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = null,
                            tint = if (prefs.repeatMode != RepeatModeOption.OFF) GoldBright else TextPewter,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = prefs.repeatMode.labelPt,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (prefs.repeatMode != RepeatModeOption.OFF) GoldBright else TextIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // PLAYLISTS
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Playlists", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                TextButton(
                    onClick = { showCreatePlaylist = true },
                    modifier = Modifier.testTag("create_playlist_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nova Playlist", color = GoldBright)
                }
            }
        }

        items(playlists, key = { "pl_${it.playlist.id}" }) { pwt ->
            val isExpanded = expandedPlaylistId == pwt.playlist.id
            StudioCard(
                contentPadding = PaddingValues(12.dp),
                borderColor = if (prefs.activePlaylistId == pwt.playlist.id) GoldPrimary else GoldPrimary.copy(alpha = 0.2f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedPlaylistId = if (isExpanded) null else pwt.playlist.id }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pwt.playlist.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pwt.tracks.size} faixa(s)" +
                                    if (pwt.playlist.description.isNotBlank()) " · ${pwt.playlist.description}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPewter,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onPlayPlaylist(pwt) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Tocar playlist", tint = GoldBright)
                        }
                        IconButton(onClick = { renameTarget = pwt }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Renomear playlist", tint = TextPewter, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDeletePlaylist(pwt.playlist.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Excluir playlist", tint = OnAirRed, modifier = Modifier.size(20.dp))
                        }
                    }

                    if (isExpanded) {
                        if (pwt.tracks.isEmpty()) {
                            Text(
                                text = "Toque no ícone + em qualquer música abaixo para adicionar nesta playlist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            pwt.tracks.forEach { t ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(SurfaceElevated, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = t.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextIvory,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onRemoveTrackFromPlaylist(pwt.playlist.id, t.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remover da playlist", tint = TextPewter, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // SEARCH & GENRE FILTER
        item {
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Buscar música, artista ou gênero...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = GoldPrimary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("track_search_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                allGenres.forEach { genre ->
                    FilterChip(
                        selected = selectedGenre == genre,
                        onClick = { onGenreChange(genre) },
                        label = { Text(genre) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldContainer,
                            selectedLabelColor = GoldBright,
                            containerColor = SurfaceCard,
                            labelColor = TextPewter
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedGenre == genre,
                            selectedBorderColor = GoldPrimary,
                            borderColor = Color.Transparent
                        )
                    )
                }
            }
        }

        // TRACK LIST
        if (filteredTracks.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = GoldPrimary.copy(alpha = 0.6f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (tracks.isEmpty()) "Nenhuma música importada ainda"
                            else "Nenhuma faixa encontrada neste filtro",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextIvory
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Use o botão dourado acima para selecionar vários arquivos MP3, WAV, AAC ou FLAC do celular.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPewter
                        )
                    }
                }
            }
        } else {
            items(filteredTracks, key = { "tr_${it.id}" }) { track ->
                StudioCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayTrack(track, filteredTracks) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .background(GoldContainer, RoundedCornerShape(10.dp))
                        ) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = GoldBright)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.artist} · ${track.genre} · ${formatDuration(track.durationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPewter,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { addToPlaylistTarget = track }) {
                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Adicionar à playlist", tint = GoldBright)
                        }
                        IconButton(onClick = { editTrackTarget = track }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar faixa", tint = TextPewter, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDeleteTrack(track) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Excluir música", tint = OnAirRed, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        PlaylistFormDialog(
            title = "Nova Playlist",
            initialName = "",
            initialDesc = "",
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreatePlaylist = false
            }
        )
    }

    renameTarget?.let { target ->
        PlaylistFormDialog(
            title = "Renomear Playlist",
            initialName = target.playlist.name,
            initialDesc = target.playlist.description,
            onDismiss = { renameTarget = null },
            onConfirm = { name, _ ->
                onRenamePlaylist(target.playlist.id, name)
                renameTarget = null
            }
        )
    }

    editTrackTarget?.let { track ->
        TrackEditDialog(
            track = track,
            onDismiss = { editTrackTarget = null },
            onSave = { title, artist, genre ->
                onUpdateTrack(track, title, artist, genre)
                editTrackTarget = null
            }
        )
    }

    addToPlaylistTarget?.let { track ->
        AlertDialog(
            onDismissRequest = { addToPlaylistTarget = null },
            containerColor = SurfaceCard,
            title = { Text("Adicionar à playlist", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(track.title, style = MaterialTheme.typography.bodySmall, color = TextPewter)
                    if (playlists.isEmpty()) {
                        Text("Crie uma playlist primeiro.", color = TextIvory)
                    } else {
                        playlists.forEach { pwt ->
                            Surface(
                                onClick = {
                                    onAddTrackToPlaylist(pwt.playlist.id, track.id)
                                    addToPlaylistTarget = null
                                },
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = GoldBright)
                                    Spacer(Modifier.width(8.dp))
                                    Text(pwt.playlist.name, color = TextIvory, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addToPlaylistTarget = null }) {
                    Text("Fechar", color = GoldBright)
                }
            }
        )
    }
}

@Composable
private fun ExternalSourcesContent(
    sources: List<ExternalSourceEntity>,
    onSaveSource: (Long, String, String, SourcePlatform, String, String) -> Unit,
    onDeleteSource: (Long) -> Unit,
    onPlayOrOpenSource: (ExternalSourceEntity) -> Unit
) {
    var editingSource by remember { mutableStateOf<ExternalSourceEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoldPrimaryButton(
                text = "Adicionar Fonte ou Link Externo",
                onClick = { showAddDialog = true },
                testTag = "add_external_source_button",
                icon = { Icon(Icons.Filled.Add, contentDescription = null, tint = ObsidianBg) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            StudioCard(
                borderColor = BroadcastGreen.copy(alpha = 0.35f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = BroadcastGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Reprodução segura e autorizada: streams Icecast, SHOUTcast, Rádios Online e links diretos tocam diretamente pelo Media3/ExoPlayer. YouTube, YouTube Music e Spotify abrem nos respectivos aplicativos oficiais, sem extração não autorizada.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPewter
                    )
                }
            }
        }

        if (sources.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                    ) {
                        Icon(Icons.Filled.Radio, contentDescription = null, tint = GoldPrimary.copy(alpha = 0.6f), modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Nenhuma fonte externa cadastrada", style = MaterialTheme.typography.titleSmall, color = TextIvory)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Cadastre sua rádio Icecast/SHOUTcast, links MP3/AAC/M3U8, playlists do Spotify ou canais do YouTube.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPewter
                        )
                    }
                }
            }
        } else {
            items(sources, key = { "ext_${it.id}" }) { src ->
                val platform = runCatching { SourcePlatform.valueOf(src.platform) }
                    .getOrDefault(SourcePlatform.ONLINE_RADIO)
                val badgeColor = when (platform) {
                    SourcePlatform.SPOTIFY -> SpotifyGreen
                    SourcePlatform.YOUTUBE, SourcePlatform.YOUTUBE_MUSIC -> YouTubeRed
                    SourcePlatform.ICECAST, SourcePlatform.SHOUTCAST -> IcecastCyan
                    else -> GoldBright
                }

                StudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(badgeColor.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                            ) {
                                Icon(
                                    imageVector = if (platform.directStreamCapable) Icons.Filled.Radio else Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = badgeColor
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = src.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextIvory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${platform.labelPt} · ${src.genre}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor
                                )
                            }
                            IconButton(onClick = { editingSource = src }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Editar fonte", tint = TextPewter, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDeleteSource(src.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Excluir fonte", tint = OnAirRed, modifier = Modifier.size(20.dp))
                            }
                        }

                        Text(
                            text = src.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (src.notes.isNotBlank()) {
                            Text(src.notes, style = MaterialTheme.typography.bodySmall, color = TextPewter)
                        }

                        OutlinedButton(
                            onClick = { onPlayOrOpenSource(src) },
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = if (platform.directStreamCapable) Icons.Filled.PlayArrow else Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (platform.directStreamCapable) "Reproduzir na Rádio" else "Abrir no App Oficial",
                                color = badgeColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ExternalSourceDialog(
            existing = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, url, platform, genre, notes ->
                onSaveSource(0L, name, url, platform, genre, notes)
                showAddDialog = false
            }
        )
    }

    editingSource?.let { existing ->
        ExternalSourceDialog(
            existing = existing,
            onDismiss = { editingSource = null },
            onSave = { name, url, platform, genre, notes ->
                onSaveSource(existing.id, name, url, platform, genre, notes)
                editingSource = null
            }
        )
    }
}

@Composable
private fun PlaylistFormDialog(
    title: String,
    initialName: String,
    initialDesc: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf(initialDesc) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = { Text(title, color = GoldBright) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome da playlist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initialName.isEmpty()) {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Descrição (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name, desc) }) {
                Text("Salvar", color = GoldBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextPewter)
            }
        }
    )
}

@Composable
private fun TrackEditDialog(
    track: TrackEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(track.title) }
    var artist by remember { mutableStateOf(track.artist) }
    var genre by remember { mutableStateOf(track.genre) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = { Text("Editar Faixa", color = GoldBright) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true)
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artista") }, singleLine = true)
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Gênero") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, artist, genre) }) {
                Text("Salvar", color = GoldBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = TextPewter) }
        }
    )
}

@Composable
private fun ExternalSourceDialog(
    existing: ExternalSourceEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, SourcePlatform, String, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var url by remember { mutableStateOf(existing?.url.orEmpty()) }
    var genre by remember { mutableStateOf(existing?.genre ?: "Ao vivo") }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var platform by remember {
        mutableStateOf(
            existing?.let { runCatching { SourcePlatform.valueOf(it.platform) }.getOrNull() }
                ?: SourcePlatform.ICECAST
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(if (existing == null) "Nova Fonte Externa" else "Editar Fonte", color = GoldBright)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Plataforma:", style = MaterialTheme.typography.labelMedium, color = TextPewter)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    SourcePlatform.entries.forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p.labelPt, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = GoldBright
                            )
                        )
                    }
                }
                Text(platform.complianceNote, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome da estação ou playlist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL (https://... ou http://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Gênero / Categoria") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank() && url.isNotBlank()) onSave(name, url, platform, genre, notes) }
            ) {
                Text("Salvar", color = GoldBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = TextPewter) }
        }
    )
}
