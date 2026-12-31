package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.graphics.vector.ImageVector

enum class RadioDestination(
    val route: String,
    val labelPt: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CONSOLE("console", "Estúdio", Icons.Filled.Radio, Icons.Outlined.Radio),
    LIBRARY("library", "Músicas", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    DJ_VOICE("dj_voice", "DJs & Voz", Icons.Filled.Mic, Icons.Outlined.Mic),
    SCHEDULE("schedule", "Agenda", Icons.Filled.Schedule, Icons.Outlined.Schedule),
    MIXER("mixer", "Mixer", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq)
}
