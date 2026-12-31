package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioOutputInfo
import com.example.data.model.RadioPreferencesState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.theme.BroadcastGreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPewter

@Composable
fun MixerScreen(
    prefs: RadioPreferencesState,
    outputs: List<AudioOutputInfo>,
    activeOutput: AudioOutputInfo,
    onMusicVolume: (Float) -> Unit,
    onDjVolume: (Float) -> Unit,
    onJingleVolume: (Float) -> Unit,
    onAdVolume: (Float) -> Unit,
    onMasterVolume: (Float) -> Unit,
    onFadeDurationMs: (Int) -> Unit,
    onCrossfadeToggle: (Boolean) -> Unit,
    onDuckMusicToggle: (Boolean) -> Unit,
    onAutoResumeToggle: (Boolean) -> Unit,
    onRefreshOutputs: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenBackupSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SectionHeader(
            title = "Mesa de Som Virtual",
            subtitle = "Canais independentes, transições e saída BT/USB",
            trailing = {
                IconButton(onClick = onOpenBackupSettings, modifier = Modifier.testTag("mixer_settings_button")) {
                    Icon(Icons.Filled.Settings, contentDescription = "Backup e identidade visual", tint = GoldBright)
                }
            }
        )
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // INDEPENDENT CHANNELS
            item {
                StudioCard(borderColor = GoldPrimary.copy(alpha = 0.4f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Canais do Mixer", style = MaterialTheme.typography.titleMedium, color = GoldBright)

                        MixerChannelRow(
                            label = "Músicas",
                            icon = Icons.Filled.MusicNote,
                            value = prefs.musicVolume,
                            onValueChange = onMusicVolume,
                            testTag = "slider_music_volume"
                        )
                        MixerChannelRow(
                            label = "DJ Virtual (Voz)",
                            icon = Icons.Filled.RecordVoiceOver,
                            value = prefs.djVolume,
                            onValueChange = onDjVolume,
                            testTag = "slider_dj_volume"
                        )
                        MixerChannelRow(
                            label = "Vinhetas",
                            icon = Icons.Filled.Campaign,
                            value = prefs.jingleVolume,
                            onValueChange = onJingleVolume,
                            testTag = "slider_jingle_volume"
                        )
                        MixerChannelRow(
                            label = "Anúncios / Comerciais",
                            icon = Icons.Filled.Storefront,
                            value = prefs.adVolume,
                            onValueChange = onAdVolume,
                            testTag = "slider_ad_volume"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(GoldPrimary.copy(alpha = 0.25f))
                        )

                        MixerChannelRow(
                            label = "MASTER (Volume Geral)",
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            value = prefs.masterVolume,
                            onValueChange = onMasterVolume,
                            highlight = true,
                            testTag = "slider_master_volume"
                        )
                    }
                }
            }

            // TRANSITIONS, FADE & DUCKING
            item {
                StudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Transições & Processamento", style = MaterialTheme.typography.titleMedium, color = GoldBright)

                        SwitchSettingRow(
                            title = "Fade In / Fade Out suave",
                            subtitle = "Evita cortes secos ao iniciar, pausar ou trocar faixas.",
                            checked = prefs.crossfadeEnabled,
                            onCheckedChange = onCrossfadeToggle
                        )

                        if (prefs.crossfadeEnabled) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Duração do Fade", style = MaterialTheme.typography.bodyMedium, color = TextIvory)
                                Text(
                                    text = "${"%.1f".format(prefs.fadeDurationMs / 1000f)}s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = GoldBright
                                )
                            }
                            Slider(
                                value = prefs.fadeDurationMs.toFloat(),
                                onValueChange = { onFadeDurationMs(it.toInt()) },
                                valueRange = 0f..5000f,
                                colors = SliderDefaults.colors(
                                    thumbColor = GoldBright,
                                    activeTrackColor = GoldPrimary,
                                    inactiveTrackColor = SurfaceElevated
                                )
                            )
                        }

                        SwitchSettingRow(
                            title = "Ducking automático (Abaixar música)",
                            subtitle = "Reduz o volume da música enquanto o DJ ou uma vinheta fala.",
                            checked = prefs.duckMusicDuringDj,
                            onCheckedChange = onDuckMusicToggle
                        )

                        SwitchSettingRow(
                            title = "Recuperação automática de transmissão",
                            subtitle = "Retoma streams e áudio após queda de rede ou reconexão Bluetooth.",
                            checked = prefs.autoResumeAfterInterruption,
                            onCheckedChange = onAutoResumeToggle
                        )
                    }
                }
            }

            // AUDIO OUTPUT (BLUETOOTH / USB / AUX)
            item {
                StudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Saídas de Áudio (Mesa / Amplificador)", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                            IconButton(onClick = onRefreshOutputs) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Atualizar saídas", tint = GoldBright)
                            }
                        }

                        outputs.forEach { out ->
                            val isActive = out.id == activeOutput.id && out.name == activeOutput.name
                            Surface(
                                color = if (isActive) GoldContainer else SurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) GoldPrimary else Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            out.typeLabel.startsWith("Bluetooth") -> Icons.Filled.BluetoothAudio
                                            out.typeLabel == "USB" -> Icons.Filled.Usb
                                            else -> Icons.Filled.Speaker
                                        },
                                        contentDescription = null,
                                        tint = if (isActive) BroadcastGreen else TextPewter
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(out.name, style = MaterialTheme.typography.titleSmall, color = TextIvory)
                                        Text(out.typeLabel, style = MaterialTheme.typography.bodySmall, color = TextPewter)
                                    }
                                    if (isActive) {
                                        Text("ATIVA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BroadcastGreen)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onOpenBluetoothSettings,
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.BluetoothAudio, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bluetooth", color = GoldBright)
                            }
                            OutlinedButton(
                                onClick = onOpenSoundSettings,
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Som do Android", color = GoldBright, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MixerChannelRow(
    label: String,
    icon: ImageVector,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String,
    highlight: Boolean = false
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlight) GoldBright else GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (highlight) GoldBright else TextIvory
                )
            }
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (highlight) GoldBright else TextPewter
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = if (highlight) GoldBright else GoldPrimary,
                activeTrackColor = if (highlight) GoldBright else GoldPrimary,
                inactiveTrackColor = SurfaceElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = TextIvory)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = GoldPrimary)
        )
    }
}
