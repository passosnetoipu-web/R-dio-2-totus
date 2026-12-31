package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.VoiceClipEntity
import com.example.data.model.BroadcastRuntimeState
import com.example.data.model.BroadcastStatus
import com.example.data.model.DjGender
import com.example.data.model.OperationMode
import com.example.data.model.RadioPreferencesState
import com.example.ui.components.GoldBrush
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OnAirBadge
import com.example.ui.components.StationLogoImage
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEqualizerBars
import com.example.ui.components.formatDuration
import com.example.ui.theme.BroadcastGreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAirRed
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPewter
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeConsoleScreen(
    prefs: RadioPreferencesState,
    runtime: BroadcastRuntimeState,
    trackCount: Int,
    quickVinheta: VoiceClipEntity?,
    onStartRadio: () -> Unit,
    onPauseRadio: () -> Unit,
    onStopRadio: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onOperationModeChange: (OperationMode) -> Unit,
    onSwitchDj: (DjGender) -> Unit,
    onTriggerDjNow: () -> Unit,
    onPlayQuickVinheta: (VoiceClipEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOutputSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var clockText by remember { mutableStateOf(formatClockNow()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatClockNow()
            delay(1000L)
        }
    }

    val isPlaying = runtime.status == BroadcastStatus.PLAYING ||
        runtime.status == BroadcastStatus.ANNOUNCING ||
        runtime.status == BroadcastStatus.BUFFERING

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // HERO STUDIO HEADER
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_studio_banner_1798733525704)
                } else null

                AsyncImage(
                    model = R.drawable.img_studio_banner_1798733525704,
                    contentDescription = stringResource(R.string.cd_studio_banner),
                    placeholder = previewPainter,
                    error = painterResource(R.drawable.img_studio_banner_1798733525704),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Vignette gradient ensuring high contrast gold & ivory text
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBg.copy(alpha = 0.65f),
                                    ObsidianBg.copy(alpha = 0.45f),
                                    ObsidianBg
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OnAirBadge(
                            status = runtime.status,
                            modifier = Modifier.testTag("on_air_badge")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = clockText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = GoldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("open_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "Configurações e Backup",
                                    tint = GoldBright
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StationLogoImage(
                            logoUri = prefs.stationLogoUri,
                            size = 66.dp,
                            modifier = Modifier.clickable(onClick = onOpenSettings)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prefs.stationName.uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.headlineLarge,
                                color = GoldBright,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.station_tagline) + " · $trackCount faixas",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPewter
                            )
                        }
                    }
                }
            }
        }

        // NOW PLAYING & EQUALIZER
        item {
            StudioCard(
                borderColor = if (isPlaying) GoldPrimary.copy(alpha = 0.65f) else GoldPrimary.copy(alpha = 0.25f),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (runtime.isLiveStream) "TRANSMISSÃO AO VIVO" else "TOCANDO AGORA",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = runtime.currentTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("now_playing_title")
                            )
                            Text(
                                text = "${runtime.currentSubtitle} · ${runtime.currentGenre}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPewter,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (runtime.queueSize > 0 && !runtime.isLiveStream) {
                            Surface(
                                color = GoldContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${runtime.queueIndex + 1}/${runtime.queueSize}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Active DJ Speech Ticker if speaking
                    if (runtime.isDjSpeaking && runtime.activeDjText.isNotBlank()) {
                        Surface(
                            color = GoldContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = runtime.activeDjText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = GoldBright,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (!runtime.errorMessage.isNullOrBlank()) {
                        Text(
                            text = runtime.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = OnAirRed
                        )
                    }

                    StudioEqualizerBars(
                        isActive = isPlaying,
                        barCount = 24,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    )

                    if (!runtime.isLiveStream) {
                        val duration = runtime.currentDurationMs.coerceAtLeast(1L)
                        val progress = (runtime.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                        Column {
                            Slider(
                                value = progress,
                                onValueChange = { frac ->
                                    if (runtime.currentDurationMs > 0L) {
                                        onSeekTo((frac * runtime.currentDurationMs).toLong())
                                    }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = GoldBright,
                                    activeTrackColor = GoldPrimary,
                                    inactiveTrackColor = SurfaceElevated
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                            )
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = formatDuration(runtime.currentPositionMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPewter
                                )
                                Text(
                                    text = formatDuration(runtime.currentDurationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPewter
                                )
                            }
                        }
                    }
                }
            }
        }

        // MAIN BROADCAST TRANSPORT BUTTONS (Large & Gym-Friendly)
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                GoldPrimaryButton(
                    text = if (isPlaying) "RÁDIO TRANSMITINDO" else "INICIAR RÁDIO",
                    onClick = onStartRadio,
                    height = 60.dp,
                    testTag = "start_radio_button",
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = ObsidianBg,
                            modifier = Modifier.size(28.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TransportActionButton(
                        label = "PAUSAR",
                        icon = Icons.Filled.Pause,
                        accentColor = GoldBright,
                        onClick = onPauseRadio,
                        testTag = "pause_radio_button",
                        modifier = Modifier.weight(1f)
                    )
                    TransportActionButton(
                        label = "PARAR",
                        icon = Icons.Filled.Stop,
                        accentColor = OnAirRed,
                        onClick = onStopRadio,
                        testTag = "stop_radio_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TransportActionButton(
                        label = "ANTERIOR",
                        icon = Icons.Filled.SkipPrevious,
                        accentColor = TextIvory,
                        onClick = onPreviousTrack,
                        testTag = "prev_track_button",
                        modifier = Modifier.weight(1f)
                    )
                    TransportActionButton(
                        label = "PRÓXIMA",
                        icon = Icons.Filled.SkipNext,
                        accentColor = TextIvory,
                        onClick = onNextTrack,
                        testTag = "next_track_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // MASTER VOLUME & AUDIO OUTPUT
        item {
            StudioCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Volume Geral",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextIvory
                            )
                        }
                        Text(
                            text = "${(prefs.masterVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldBright
                        )
                    }
                    Slider(
                        value = prefs.masterVolume,
                        onValueChange = onMasterVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = GoldBright,
                            activeTrackColor = GoldPrimary,
                            inactiveTrackColor = SurfaceElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_master_volume_slider")
                    )
                    Surface(
                        onClick = onOpenOutputSettings,
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (runtime.isConnectedToExternalAudio) BroadcastGreen.copy(alpha = 0.5f)
                            else GoldPrimary.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (runtime.isConnectedToExternalAudio) Icons.Filled.BluetoothAudio else Icons.Filled.Speaker,
                                contentDescription = null,
                                tint = if (runtime.isConnectedToExternalAudio) BroadcastGreen else GoldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saída de Áudio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Text(
                                    text = runtime.activeOutputLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextIvory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "BT/USB",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                        }
                    }
                }
            }
        }

        // ACTIVE DJ CARD & QUICK TRIGGERS
        item {
            StudioCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val activeDj = runtime.activeDj
                        val djRes = if (activeDj == DjGender.MALE) {
                            R.drawable.img_dj_male_1798733527672
                        } else {
                            R.drawable.img_dj_female_1798733525784
                        }
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(2.dp, GoldBrush(), CircleShape)
                                .background(SurfaceElevated)
                        ) {
                            AsyncImage(
                                model = djRes,
                                contentDescription = stringResource(
                                    if (activeDj == DjGender.MALE) R.string.cd_dj_male else R.string.cd_dj_female
                                ),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (activeDj == DjGender.FEMALE) {
                                            scaleX = 1.45f
                                            scaleY = 1.45f
                                            translationY = 12f
                                        }
                                    }
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DJ ATIVO",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldPrimary
                            )
                            Text(
                                text = "${activeDj.labelPt} · ${activeDj.stageName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextIvory
                            )
                            Text(
                                text = if (prefs.autoAlternateDj) "Alternância automática a cada ${prefs.djFrequencyTracks} músicas"
                                else "Voz fixa selecionada manualmente",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPewter
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DjGender.entries.forEach { dj ->
                            FilterChip(
                                selected = prefs.activeDj == dj,
                                onClick = { onSwitchDj(dj) },
                                label = { Text(dj.labelPt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = GoldBright,
                                    containerColor = SurfaceElevated,
                                    labelColor = TextPewter
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = prefs.activeDj == dj,
                                    selectedBorderColor = GoldPrimary,
                                    borderColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = onTriggerDjNow,
                            color = GoldContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("trigger_dj_now_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Chamar DJ Agora", style = MaterialTheme.typography.labelMedium, color = GoldBright, maxLines = 1)
                            }
                        }

                        if (quickVinheta != null) {
                            Surface(
                                onClick = { onPlayQuickVinheta(quickVinheta) },
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = quickVinheta.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextIvory,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // OPERATION MODE & NEXT SCHEDULE
        item {
            StudioCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Modo de Operação",
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldBright
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OperationMode.entries.forEach { mode ->
                            val selected = prefs.operationMode == mode
                            Surface(
                                onClick = { onOperationModeChange(mode) },
                                color = if (selected) GoldPrimary else SurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("mode_${mode.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = mode.labelPt,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) ObsidianBg else TextIvory,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = prefs.operationMode.descPt,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPewter
                    )
                    if (!runtime.nextScheduledLabel.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Próxima na agenda: ${runtime.nextScheduledLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = SurfaceCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
        modifier = modifier
            .height(54.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextIvory,
                maxLines = 1
            )
        }
    }
}

private fun formatClockNow(): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
