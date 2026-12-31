package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.DjVoiceEngine
import com.example.data.db.DjScriptEntity
import com.example.data.db.VoiceClipEntity
import com.example.data.model.ClipCategory
import com.example.data.model.DjGender
import com.example.data.model.DjVoiceMode
import com.example.data.model.RadioPreferencesState
import com.example.ui.components.GoldBrush
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.components.WaveformMeter
import com.example.ui.components.formatDuration
import com.example.ui.theme.BroadcastGreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAirRed
import com.example.ui.theme.OnAirRedContainer
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPewter

@Composable
fun DjVoiceStudioScreen(
    prefs: RadioPreferencesState,
    scripts: List<DjScriptEntity>,
    voiceClips: List<VoiceClipEntity>,
    availableVoices: List<DjVoiceEngine.VoiceInfo>,
    ttsReady: Boolean,
    ttsStatus: String,
    isRecording: Boolean,
    recordingElapsedMs: Long,
    recordingWaveform: List<Float>,
    onSelectDj: (DjGender) -> Unit,
    onAutoAlternateChange: (Boolean) -> Unit,
    onVoiceModeChange: (DjVoiceMode) -> Unit,
    onFrequencyChange: (Int) -> Unit,
    onSaveTuning: (DjGender, Float, Float, String?) -> Unit,
    onSpeakNow: (String, DjGender?, ClipCategory) -> Unit,
    onStopOverlay: () -> Unit,
    onSaveScript: (Long, String, String, String, ClipCategory, Boolean) -> Unit,
    onToggleScript: (DjScriptEntity) -> Unit,
    onDeleteScript: (Long) -> Unit,
    onStartRecording: () -> Boolean,
    onStopAndSaveRecording: (String, ClipCategory, String) -> Unit,
    onCancelRecording: () -> Unit,
    onImportVoiceClip: (Uri, String?, ClipCategory) -> Unit,
    onPlayClip: (VoiceClipEntity) -> Unit,
    onRenameClip: (VoiceClipEntity, String, ClipCategory) -> Unit,
    onDeleteClip: (VoiceClipEntity) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = DJs Virtuais, 1 = Gravação & Vinhetas

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SectionHeader(
            title = if (activeTab == 0) "DJs Virtuais PT-BR" else "Estúdio de Gravação",
            subtitle = if (activeTab == 0) ttsStatus else "Grave chamadas, vinhetas, comunicados e comerciais"
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceCard, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("DJs Virtuais", "Gravação & Vinhetas").forEachIndexed { idx, label ->
                val selected = activeTab == idx
                Surface(
                    onClick = { activeTab = idx },
                    color = if (selected) GoldPrimary else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dj_tab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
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
            VirtualDjsTab(
                prefs = prefs,
                scripts = scripts,
                availableVoices = availableVoices,
                ttsReady = ttsReady,
                onSelectDj = onSelectDj,
                onAutoAlternateChange = onAutoAlternateChange,
                onVoiceModeChange = onVoiceModeChange,
                onFrequencyChange = onFrequencyChange,
                onSaveTuning = onSaveTuning,
                onSpeakNow = onSpeakNow,
                onStopOverlay = onStopOverlay,
                onSaveScript = onSaveScript,
                onToggleScript = onToggleScript,
                onDeleteScript = onDeleteScript
            )
        } else {
            RecordingStudioTab(
                voiceClips = voiceClips,
                isRecording = isRecording,
                recordingElapsedMs = recordingElapsedMs,
                recordingWaveform = recordingWaveform,
                onStartRecording = onStartRecording,
                onStopAndSaveRecording = onStopAndSaveRecording,
                onCancelRecording = onCancelRecording,
                onImportVoiceClip = onImportVoiceClip,
                onPlayClip = onPlayClip,
                onRenameClip = onRenameClip,
                onDeleteClip = onDeleteClip,
                onNotify = onNotify
            )
        }
    }
}

@Composable
private fun VirtualDjsTab(
    prefs: RadioPreferencesState,
    scripts: List<DjScriptEntity>,
    availableVoices: List<DjVoiceEngine.VoiceInfo>,
    ttsReady: Boolean,
    onSelectDj: (DjGender) -> Unit,
    onAutoAlternateChange: (Boolean) -> Unit,
    onVoiceModeChange: (DjVoiceMode) -> Unit,
    onFrequencyChange: (Int) -> Unit,
    onSaveTuning: (DjGender, Float, Float, String?) -> Unit,
    onSpeakNow: (String, DjGender?, ClipCategory) -> Unit,
    onStopOverlay: () -> Unit,
    onSaveScript: (Long, String, String, String, ClipCategory, Boolean) -> Unit,
    onToggleScript: (DjScriptEntity) -> Unit,
    onDeleteScript: (Long) -> Unit
) {
    var quickText by remember { mutableStateOf("Bom dia! Você está na Rádio Academia Totus Tuus!") }
    var editingScript by remember { mutableStateOf<DjScriptEntity?>(null) }
    var showNewScript by remember { mutableStateOf(false) }

    var malePitch by remember(prefs.maleVoicePitch) { mutableFloatStateOf(prefs.maleVoicePitch) }
    var maleRate by remember(prefs.maleVoiceRate) { mutableFloatStateOf(prefs.maleVoiceRate) }
    var femalePitch by remember(prefs.femaleVoicePitch) { mutableFloatStateOf(prefs.femaleVoicePitch) }
    var femaleRate by remember(prefs.femaleVoiceRate) { mutableFloatStateOf(prefs.femaleVoiceRate) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // TWO DJ PORTRAITS SIDE BY SIDE
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DjProfileCard(
                    dj = DjGender.MALE,
                    selected = prefs.activeDj == DjGender.MALE,
                    imageRes = R.drawable.img_dj_male_1798733527672,
                    zoomFemale = false,
                    onClick = { onSelectDj(DjGender.MALE) },
                    modifier = Modifier.weight(1f)
                )
                DjProfileCard(
                    dj = DjGender.FEMALE,
                    selected = prefs.activeDj == DjGender.FEMALE,
                    imageRes = R.drawable.img_dj_female_1798733525784,
                    zoomFemale = true,
                    onClick = { onSelectDj(DjGender.FEMALE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // LIVE TTS ANNOUNCEMENT BOX
        item {
            StudioCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Falar Ao Vivo (Síntese de Voz)", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                        Surface(
                            color = if (ttsReady) BroadcastGreen.copy(alpha = 0.16f) else SurfaceElevated,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (ttsReady) "TTS PT-BR ATIVO" else "AGUARDANDO TTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ttsReady) BroadcastGreen else TextPewter,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = quickText,
                        onValueChange = { quickText = it },
                        label = { Text("Mensagem do DJ") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dj_quick_message_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GoldPrimaryButton(
                            text = "Falar Agora (${prefs.activeDj.stageName})",
                            onClick = { onSpeakNow(quickText, prefs.activeDj, ClipCategory.LOCUCAO) },
                            height = 48.dp,
                            testTag = "dj_speak_now_button",
                            icon = { Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = onStopOverlay,
                            color = OnAirRedContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OnAirRed.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Stop, contentDescription = "Parar voz", tint = OnAirRed)
                            }
                        }
                    }
                }
            }
        }

        // DJ AUTOMATION RULES & TUNING
        item {
            StudioCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Regras de Apresentação", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Alternar entre DJ Masculino e Feminino", style = MaterialTheme.typography.bodyMedium, color = TextIvory)
                            Text("Troca automaticamente a cada locução.", style = MaterialTheme.typography.bodySmall, color = TextPewter)
                        }
                        Switch(
                            checked = prefs.autoAlternateDj,
                            onCheckedChange = onAutoAlternateChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = GoldPrimary)
                        )
                    }

                    Text("Origem da locução:", style = MaterialTheme.typography.labelMedium, color = TextPewter)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        DjVoiceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.djVoiceMode == mode,
                                onClick = { onVoiceModeChange(mode) },
                                label = { Text(mode.labelPt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = GoldBright
                                )
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Frequência das locuções", style = MaterialTheme.typography.bodyMedium, color = TextIvory)
                        Text(
                            text = "A cada ${prefs.djFrequencyTracks} música(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright
                        )
                    }
                    Slider(
                        value = prefs.djFrequencyTracks.toFloat(),
                        onValueChange = { onFrequencyChange(it.toInt()) },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = GoldPrimary)
                    )

                    // Pitch & Speed tuning for active DJ
                    val isMale = prefs.activeDj == DjGender.MALE
                    Text(
                        text = "Afinar voz (${prefs.activeDj.labelPt})",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldPrimary
                    )
                    Text(
                        text = "Tom: ${"%.2f".format(if (isMale) malePitch else femalePitch)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPewter
                    )
                    Slider(
                        value = if (isMale) malePitch else femalePitch,
                        onValueChange = { v -> if (isMale) malePitch = v else femalePitch = v },
                        onValueChangeFinished = {
                            onSaveTuning(
                                prefs.activeDj,
                                if (isMale) malePitch else femalePitch,
                                if (isMale) maleRate else femaleRate,
                                if (isMale) prefs.maleVoiceName else prefs.femaleVoiceName
                            )
                        },
                        valueRange = 0.65f..1.4f,
                        colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = GoldPrimary)
                    )
                    Text(
                        text = "Velocidade: ${"%.2f".format(if (isMale) maleRate else femaleRate)}x",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPewter
                    )
                    Slider(
                        value = if (isMale) maleRate else femaleRate,
                        onValueChange = { v -> if (isMale) maleRate = v else femaleRate = v },
                        onValueChangeFinished = {
                            onSaveTuning(
                                prefs.activeDj,
                                if (isMale) malePitch else femalePitch,
                                if (isMale) maleRate else femaleRate,
                                if (isMale) prefs.maleVoiceName else prefs.femaleVoiceName
                            )
                        },
                        valueRange = 0.8f..1.35f,
                        colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = GoldPrimary)
                    )

                    if (availableVoices.isNotEmpty()) {
                        Text("Vozes PT instaladas no aparelho:", style = MaterialTheme.typography.labelSmall, color = TextPewter)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            availableVoices.forEach { vInfo ->
                                val selectedName = if (isMale) prefs.maleVoiceName else prefs.femaleVoiceName
                                FilterChip(
                                    selected = selectedName == vInfo.name,
                                    onClick = {
                                        onSaveTuning(
                                            prefs.activeDj,
                                            if (isMale) malePitch else femalePitch,
                                            if (isMale) maleRate else femaleRate,
                                            vInfo.name
                                        )
                                    },
                                    label = { Text(vInfo.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldContainer,
                                        selectedLabelColor = GoldBright
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // EDITABLE DJ SCRIPTS
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Mensagens & Roteiros (${scripts.size})", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                TextButton(
                    onClick = { showNewScript = true },
                    modifier = Modifier.testTag("add_dj_script_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nova Mensagem", color = GoldBright)
                }
            }
        }

        items(scripts, key = { "sc_${it.id}" }) { sc ->
            val cat = runCatching { ClipCategory.valueOf(sc.category) }.getOrDefault(ClipCategory.MOTIVACIONAL)
            StudioCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sc.title, style = MaterialTheme.typography.titleSmall, color = TextIvory)
                            Text(
                                text = "${cat.labelPt} · ${
                                    when (sc.djGender) {
                                        "MALE" -> "DJ Masculino"
                                        "FEMALE" -> "DJ Feminino"
                                        else -> "Ambos os DJs"
                                    }
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldPrimary
                            )
                        }
                        Switch(
                            checked = sc.enabled,
                            onCheckedChange = { onToggleScript(sc) },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = GoldPrimary)
                        )
                    }
                    Text("\"${sc.text}\"", style = MaterialTheme.typography.bodySmall, color = TextPewter)
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = {
                            val gender = when (sc.djGender) {
                                "MALE" -> DjGender.MALE
                                "FEMALE" -> DjGender.FEMALE
                                else -> prefs.activeDj
                            }
                            onSpeakNow(sc.text, gender, cat)
                        }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Ouvir locução", tint = GoldBright)
                        }
                        IconButton(onClick = { editingScript = sc }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar roteiro", tint = TextPewter, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDeleteScript(sc.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Excluir roteiro", tint = OnAirRed, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showNewScript) {
        DjScriptDialog(
            existing = null,
            onDismiss = { showNewScript = false },
            onSave = { title, text, gender, cat ->
                onSaveScript(0L, title, text, gender, cat, true)
                showNewScript = false
            }
        )
    }
    editingScript?.let { sc ->
        DjScriptDialog(
            existing = sc,
            onDismiss = { editingScript = null },
            onSave = { title, text, gender, cat ->
                onSaveScript(sc.id, title, text, gender, cat, sc.enabled)
                editingScript = null
            }
        )
    }
}

@Composable
private fun DjProfileCard(
    dj: DjGender,
    selected: Boolean,
    imageRes: Int,
    zoomFemale: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) GoldContainer else SurfaceCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) GoldPrimary else GoldPrimary.copy(alpha = 0.2f)),
        modifier = modifier.testTag("select_dj_${dj.name.lowercase()}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (selected) GoldBrush() else androidx.compose.ui.graphics.SolidColor(GoldPrimary.copy(alpha = 0.25f)), CircleShape)
            ) {
                AsyncImage(
                    model = imageRes,
                    contentDescription = stringResource(
                        if (dj == DjGender.MALE) R.string.cd_dj_male else R.string.cd_dj_female
                    ),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (zoomFemale) {
                                scaleX = 1.45f
                                scaleY = 1.45f
                                translationY = 14f
                            }
                        }
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(dj.labelPt, style = MaterialTheme.typography.titleSmall, color = if (selected) GoldBright else TextIvory)
            Text(dj.stageName, style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                text = dj.styleDesc,
                style = MaterialTheme.typography.bodySmall,
                color = TextPewter,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecordingStudioTab(
    voiceClips: List<VoiceClipEntity>,
    isRecording: Boolean,
    recordingElapsedMs: Long,
    recordingWaveform: List<Float>,
    onStartRecording: () -> Boolean,
    onStopAndSaveRecording: (String, ClipCategory, String) -> Unit,
    onCancelRecording: () -> Unit,
    onImportVoiceClip: (Uri, String?, ClipCategory) -> Unit,
    onPlayClip: (VoiceClipEntity) -> Unit,
    onRenameClip: (VoiceClipEntity, String, ClipCategory) -> Unit,
    onDeleteClip: (VoiceClipEntity) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var clipName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ClipCategory.VINHETA) }
    var editClipTarget by remember { mutableStateOf<VoiceClipEntity?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            onNotify("Permissão de microfone negada. Ative nas configurações para gravar locuções.")
        }
    }

    val importClipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportVoiceClip(uri, clipName.takeIf { it.isNotBlank() }, selectedCategory)
            clipName = ""
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // RECORDER DECK
        item {
            StudioCard(
                borderColor = if (isRecording) OnAirRed else GoldPrimary.copy(alpha = 0.35f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isRecording) "GRAVANDO NO MICROFONE" else "Estúdio de Gravação",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isRecording) OnAirRed else GoldBright
                        )
                        Text(
                            text = formatDuration(recordingElapsedMs),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                            color = if (isRecording) OnAirRed else TextIvory
                        )
                    }

                    WaveformMeter(
                        samples = recordingWaveform,
                        isRecording = isRecording,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(ObsidianBg, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )

                    OutlinedTextField(
                        value = clipName,
                        onValueChange = { clipName = it },
                        label = { Text("Nome da chamada, vinheta ou comercial") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        ClipCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.labelPt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = GoldBright
                                )
                            )
                        }
                    }

                    if (!isRecording) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            GoldPrimaryButton(
                                text = "Gravar Agora",
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) onStartRecording()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                testTag = "start_recording_button",
                                icon = { Icon(Icons.Filled.Mic, contentDescription = null, tint = ObsidianBg) },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { importClipLauncher.launch(arrayOf("audio/*")) },
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("import_voice_clip_button")
                            ) {
                                Icon(Icons.Filled.AudioFile, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Importar Áudio", color = GoldBright, maxLines = 1)
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                onClick = {
                                    onStopAndSaveRecording(
                                        clipName.ifBlank { "${selectedCategory.labelPt} ${voiceClips.size + 1}" },
                                        selectedCategory,
                                        ""
                                    )
                                    clipName = ""
                                },
                                color = BroadcastGreen,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("stop_save_recording_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = null, tint = ObsidianBg)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Parar e Salvar", color = ObsidianBg, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = onCancelRecording,
                                border = BorderStroke(1.dp, OnAirRed.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(54.dp)
                            ) {
                                Text("Descartar", color = OnAirRed)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Áudios Salvos (${voiceClips.size})", style = MaterialTheme.typography.titleMedium, color = GoldBright)
        }

        if (voiceClips.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = GoldPrimary.copy(alpha = 0.6f), modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Nenhuma vinheta ou locução gravada ainda", style = MaterialTheme.typography.titleSmall, color = TextIvory)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Grave pelo microfone ou importe arquivos prontos para disparar na academia.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPewter
                        )
                    }
                }
            }
        } else {
            items(voiceClips, key = { "vc_${it.id}" }) { clip ->
                val cat = runCatching { ClipCategory.valueOf(clip.category) }.getOrDefault(ClipCategory.VINHETA)
                StudioCard(contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .background(GoldContainer, RoundedCornerShape(10.dp))
                        ) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = GoldBright)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(clip.name, style = MaterialTheme.typography.titleSmall, color = TextIvory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${cat.labelPt} · ${if (clip.isRecordedInApp) "Gravado" else "Importado"} · ${formatDuration(clip.durationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPewter
                            )
                        }
                        IconButton(onClick = { onPlayClip(clip) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Tocar no ar", tint = GoldBright)
                        }
                        IconButton(onClick = { editClipTarget = clip }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Renomear chamada", tint = TextPewter, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDeleteClip(clip) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Excluir chamada", tint = OnAirRed, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    editClipTarget?.let { clip ->
        var newName by remember { mutableStateOf(clip.name) }
        var newCat by remember {
            mutableStateOf(runCatching { ClipCategory.valueOf(clip.category) }.getOrDefault(ClipCategory.VINHETA))
        }
        AlertDialog(
            onDismissRequest = { editClipTarget = null },
            containerColor = SurfaceCard,
            title = { Text("Editar Chamada", color = GoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Nome") }, singleLine = true)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        ClipCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = newCat == cat,
                                onClick = { newCat = cat },
                                label = { Text(cat.labelPt) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameClip(clip, newName, newCat)
                    editClipTarget = null
                }) {
                    Text("Salvar", color = GoldBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editClipTarget = null }) { Text("Cancelar", color = TextPewter) }
            }
        )
    }
}

@Composable
private fun DjScriptDialog(
    existing: DjScriptEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, ClipCategory) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var text by remember { mutableStateOf(existing?.text.orEmpty()) }
    var gender by remember { mutableStateOf(existing?.djGender ?: "BOTH") }
    var category by remember {
        mutableStateOf(
            existing?.let { runCatching { ClipCategory.valueOf(it.category) }.getOrNull() }
                ?: ClipCategory.MOTIVACIONAL
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = { Text(if (existing == null) "Nova Mensagem do DJ" else "Editar Mensagem", color = GoldBright) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Texto falado pelo DJ") }, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
                Text("Categoria:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ClipCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelPt) }
                        )
                    }
                }
                Text("Apresentador:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BOTH" to "Ambos", "MALE" to "Masc.", "FEMALE" to "Fem.").forEach { (code, lbl) ->
                        FilterChip(
                            selected = gender == code,
                            onClick = { gender = code },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank() && text.isNotBlank()) onSave(title, text, gender, category) }) {
                Text("Salvar", color = GoldBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = TextPewter) }
        }
    )
}
