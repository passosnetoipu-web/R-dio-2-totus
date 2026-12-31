package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestorePage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.RadioPreferencesState
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StationLogoImage
import com.example.ui.components.StudioCard
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPewter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    prefs: RadioPreferencesState,
    onDismiss: () -> Unit,
    onSaveStationName: (String) -> Unit,
    onPickStationLogo: (Uri?) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameDraft by remember(prefs.stationName) { mutableStateOf(prefs.stationName) }

    // Zero-permission Photo Picker for custom radio logo
    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickStationLogo(uri)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCard
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Identidade, Backup & Guia",
                style = MaterialTheme.typography.headlineMedium,
                color = GoldBright
            )

            // CUSTOM LOGO & STATION NAME
            StudioCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Identidade Visual da Estação", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StationLogoImage(logoUri = prefs.stationLogoUri, size = 64.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pick_custom_logo_button")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Trocar Logotipo", color = GoldBright)
                            }
                            if (!prefs.stationLogoUri.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { onPickStationLogo(null) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Restaurar Padrão", color = TextPewter)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("Nome da Rádio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GoldPrimaryButton(
                        text = "Salvar Nome da Estação",
                        onClick = { onSaveStationName(nameDraft) },
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // BACKUP & RESTORE
            StudioCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Backup & Restauração Local (JSON)", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                    Text(
                        text = "Exporte suas playlists, fontes externas, roteiros dos DJs, grade de programação e volumes da mesa de som para um arquivo JSON seguro.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPewter
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("radio_totus_tuus_backup.json") },
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_backup_button")
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar", color = GoldBright)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_backup_button")
                        ) {
                            Icon(Icons.Filled.RestorePage, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restaurar", color = GoldBright)
                        }
                    }
                }
            }

            // QUICK USER GUIDE
            StudioCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Guia Rápido de Operação", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                    GuideStep("1. Importe suas músicas", "Abra a aba Músicas e selecione arquivos MP3, WAV, AAC ou FLAC do celular.")
                    GuideStep("2. Configure os DJs e Vinhetas", "Na aba DJs & Voz, ajuste os dois apresentadores PT-BR e grave chamadas no microfone.")
                    GuideStep("3. Programe os horários", "Na aba Agenda, defina locuções diárias e semanais que rodam mesmo com a tela bloqueada.")
                    GuideStep("4. Conecte ao som da academia", "Use Bluetooth, cabo P2 ou USB na aba Mixer e ajuste os volumes independentes.")
                    GuideStep("5. Dê o Play no Estúdio", "Toque em INICIAR RÁDIO. Os controles continuam visíveis na notificação do Android.")
                    Text(
                        text = "Dica: desative a otimização de bateria do Android para este aplicativo garantir transmissão contínua 24h.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideStep(title: String, detail: String) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = TextIvory)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = TextPewter)
    }
}
