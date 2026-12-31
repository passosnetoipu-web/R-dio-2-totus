package com.example.ui.screens

import android.app.TimePickerDialog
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.ExternalSourceEntity
import com.example.data.db.PlaylistWithTracks
import com.example.data.db.ScheduleItemEntity
import com.example.data.db.VoiceClipEntity
import com.example.data.model.OperationMode
import com.example.data.model.ScheduleActionType
import com.example.data.model.ScheduleDaysHelper
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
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
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun ScheduleScreen(
    operationMode: OperationMode,
    items: List<ScheduleItemEntity>,
    playlists: List<PlaylistWithTracks>,
    voiceClips: List<VoiceClipEntity>,
    externalSources: List<ExternalSourceEntity>,
    onSaveItem: (Long, String, Int, Int, Int, ScheduleActionType, Long?, String, Boolean) -> Unit,
    onToggleEnabled: (ScheduleItemEntity) -> Unit,
    onDeleteItem: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ScheduleItemEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SectionHeader(
            title = "Grade de Programação",
            subtitle = "Agendamento diário e semanal automático"
        )
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GoldPrimaryButton(
                    text = "Novo Horário na Programação",
                    onClick = { showAddDialog = true },
                    testTag = "add_schedule_button",
                    icon = { Icon(Icons.Filled.Add, contentDescription = null, tint = ObsidianBg) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                StudioCard(
                    borderColor = if (operationMode == OperationMode.AUTOMATIC) BroadcastGreen.copy(alpha = 0.45f)
                    else WarningAmber.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = if (operationMode == OperationMode.AUTOMATIC) BroadcastGreen else WarningAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (operationMode == OperationMode.AUTOMATIC)
                                "Modo Automático ativo: os horários executam sozinhos pelo serviço de segundo plano, mesmo com a tela bloqueada."
                            else
                                "Atenção: você está no modo ${operationMode.labelPt}. Ative o modo Automático no Estúdio para disparos automáticos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPewter
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                item {
                    StudioCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp)
                        ) {
                            Icon(Icons.Filled.AccessTime, contentDescription = null, tint = GoldPrimary.copy(alpha = 0.6f), modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Nenhum horário agendado", style = MaterialTheme.typography.titleSmall, color = TextIvory)
                            Text("Toque acima para criar sua grade diária e semanal.", style = MaterialTheme.typography.bodySmall, color = TextPewter)
                        }
                    }
                }
            } else {
                items(items, key = { "sch_${it.id}" }) { item ->
                    val action = runCatching { ScheduleActionType.valueOf(item.actionType) }
                        .getOrDefault(ScheduleActionType.DJ_ANNOUNCEMENT)
                    StudioCard(
                        borderColor = if (item.enabled) GoldPrimary.copy(alpha = 0.35f) else GoldPrimary.copy(alpha = 0.12f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = if (item.enabled) GoldContainer else SurfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (item.enabled) GoldPrimary else Color.Transparent)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%02d:%02d", item.hour, item.minute),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                                        color = if (item.enabled) GoldBright else TextMuted,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (item.enabled) TextIvory else TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = action.labelPt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldPrimary
                                    )
                                    Text(
                                        text = ScheduleDaysHelper.formatMask(item.daysMask),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPewter
                                    )
                                }
                                Switch(
                                    checked = item.enabled,
                                    onCheckedChange = { onToggleEnabled(item) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = GoldPrimary)
                                )
                            }

                            if (item.customMessage.isNotBlank()) {
                                Text(
                                    text = "\"${item.customMessage}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPewter,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ScheduleDaysHelper.SHORT_LABELS.forEachIndexed { idx, lbl ->
                                        val active = ScheduleDaysHelper.isDayEnabled(item.daysMask, idx)
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(if (active && item.enabled) GoldPrimary else SurfaceElevated)
                                        ) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (active && item.enabled) ObsidianBg else TextMuted
                                            )
                                        }
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingItem = item }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Editar horário", tint = TextPewter, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteItem(item.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Excluir horário", tint = OnAirRed, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ScheduleFormDialog(
            existing = null,
            playlists = playlists,
            voiceClips = voiceClips,
            externalSources = externalSources,
            onDismiss = { showAddDialog = false },
            onSave = { title, hour, min, mask, action, targetId, msg ->
                onSaveItem(0L, title, hour, min, mask, action, targetId, msg, true)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { existing ->
        ScheduleFormDialog(
            existing = existing,
            playlists = playlists,
            voiceClips = voiceClips,
            externalSources = externalSources,
            onDismiss = { editingItem = null },
            onSave = { title, hour, min, mask, action, targetId, msg ->
                onSaveItem(existing.id, title, hour, min, mask, action, targetId, msg, existing.enabled)
                editingItem = null
            }
        )
    }
}

@Composable
private fun ScheduleFormDialog(
    existing: ScheduleItemEntity?,
    playlists: List<PlaylistWithTracks>,
    voiceClips: List<VoiceClipEntity>,
    externalSources: List<ExternalSourceEntity>,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, ScheduleActionType, Long?, String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var hour by remember { mutableIntStateOf(existing?.hour ?: 8) }
    var minute by remember { mutableIntStateOf(existing?.minute ?: 0) }
    var daysMask by remember { mutableIntStateOf(existing?.daysMask ?: ScheduleDaysHelper.ALL_DAYS) }
    var actionType by remember {
        mutableStateOf(
            existing?.let { runCatching { ScheduleActionType.valueOf(it.actionType) }.getOrNull() }
                ?: ScheduleActionType.DJ_ANNOUNCEMENT
        )
    }
    var targetId by remember { mutableStateOf(existing?.targetId) }
    var customMessage by remember { mutableStateOf(existing?.customMessage.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(if (existing == null) "Novo Agendamento" else "Editar Agendamento", color = GoldBright)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nome da programação") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                hour = h
                                minute = m
                            },
                            hour,
                            minute,
                            true
                        ).show()
                    },
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.AccessTime, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = String.format(Locale.US, "Horário: %02d:%02d", hour, minute),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                            color = GoldBright
                        )
                    }
                }

                Text("Dias da semana:", style = MaterialTheme.typography.labelSmall, color = TextPewter)
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ScheduleDaysHelper.SHORT_LABELS.forEachIndexed { idx, lbl ->
                        val active = ScheduleDaysHelper.isDayEnabled(daysMask, idx)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (active) GoldPrimary else SurfaceElevated)
                                .clickable { daysMask = ScheduleDaysHelper.toggleDay(daysMask, idx) }
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) ObsidianBg else TextPewter
                            )
                        }
                    }
                }

                Text("Ação:", style = MaterialTheme.typography.labelSmall, color = TextPewter)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ScheduleActionType.entries.forEach { act ->
                        FilterChip(
                            selected = actionType == act,
                            onClick = {
                                actionType = act
                                targetId = null
                            },
                            label = { Text(act.labelPt, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = GoldBright
                            )
                        )
                    }
                }

                when (actionType) {
                    ScheduleActionType.PLAYLIST -> {
                        if (playlists.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                playlists.forEach { pl ->
                                    FilterChip(
                                        selected = targetId == pl.playlist.id,
                                        onClick = { targetId = pl.playlist.id },
                                        label = { Text(pl.playlist.name) }
                                    )
                                }
                            }
                        } else {
                            Text("Nenhuma playlist criada ainda.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                    ScheduleActionType.VOICE_CLIP, ScheduleActionType.COMMERCIAL -> {
                        if (voiceClips.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                voiceClips.forEach { vc ->
                                    FilterChip(
                                        selected = targetId == vc.id,
                                        onClick = { targetId = vc.id },
                                        label = { Text(vc.name) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = customMessage,
                            onValueChange = { customMessage = it },
                            label = { Text("Texto alternativo (TTS se sem áudio)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    ScheduleActionType.EXTERNAL_STREAM -> {
                        if (externalSources.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                externalSources.forEach { src ->
                                    FilterChip(
                                        selected = targetId == src.id,
                                        onClick = { targetId = src.id },
                                        label = { Text(src.name) }
                                    )
                                }
                            }
                        } else {
                            Text("Cadastre uma rádio online na aba Músicas > Fontes.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                    ScheduleActionType.DJ_ANNOUNCEMENT, ScheduleActionType.MOTIVATIONAL -> {
                        OutlinedTextField(
                            value = customMessage,
                            onValueChange = { customMessage = it },
                            label = { Text("Mensagem que o DJ irá falar") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank() && daysMask != 0) {
                    onSave(title, hour, minute, daysMask, actionType, targetId, customMessage)
                }
            }) {
                Text("Salvar", color = GoldBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = TextPewter) }
        }
    )
}
