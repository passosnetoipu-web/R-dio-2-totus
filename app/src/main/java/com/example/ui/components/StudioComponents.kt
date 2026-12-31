package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BroadcastRuntimeState
import com.example.data.model.BroadcastStatus
import com.example.ui.theme.BroadcastGreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAirRed
import com.example.ui.theme.OnAirRedContainer
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextPewter
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import kotlin.math.sin

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}

@Composable
fun GoldBrush(): Brush = Brush.linearGradient(
    colors = listOf(GoldBright, GoldPrimary, GoldDeep)
)

@Composable
fun StationLogoImage(
    logoUri: String?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_radio_logo_1798733525437)
    } else null

    val model: Any = if (!logoUri.isNullOrBlank()) Uri.parse(logoUri) else R.drawable.img_radio_logo_1798733525437

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, GoldBrush(), CircleShape)
            .background(SurfaceCard)
    ) {
        AsyncImage(
            model = model,
            contentDescription = stringResource(R.string.cd_station_logo),
            placeholder = previewPainter,
            error = painterResource(R.drawable.img_radio_logo_1798733525437),
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size)
        )
    }
}

@Composable
fun OnAirBadge(
    status: BroadcastStatus,
    modifier: Modifier = Modifier
) {
    val isLive = status == BroadcastStatus.PLAYING || status == BroadcastStatus.ANNOUNCING
    val infinite = rememberInfiniteTransition(label = "on_air_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = if (isLive) 0.35f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val bgColor by animateColorAsState(
        targetValue = when (status) {
            BroadcastStatus.PLAYING, BroadcastStatus.ANNOUNCING -> OnAirRedContainer
            BroadcastStatus.PAUSED, BroadcastStatus.BUFFERING -> WarningAmberContainer
            BroadcastStatus.ERROR -> OnAirRedContainer
            BroadcastStatus.STOPPED -> SurfaceElevated
        },
        label = "badge_bg"
    )
    val dotColor = when (status) {
        BroadcastStatus.PLAYING, BroadcastStatus.ANNOUNCING -> OnAirRed
        BroadcastStatus.PAUSED, BroadcastStatus.BUFFERING -> WarningAmber
        BroadcastStatus.ERROR -> OnAirRed
        BroadcastStatus.STOPPED -> TextPewter
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(if (isLive) pulseAlpha else 1f)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = status.labelPt,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isLive) TextIvory else dotColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StudioEqualizerBars(
    isActive: Boolean,
    barCount: Int = 20,
    activeColor: Color = GoldPrimary,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "eq_anim")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    Canvas(modifier = modifier) {
        val gap = 4.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(2f)
        val maxBarH = size.height

        for (i in 0 until barCount) {
            val wave = if (isActive) {
                val s1 = sin(phase + i * 0.55f)
                val s2 = sin(phase * 1.7f + i * 0.9f)
                (((s1 + s2) * 0.25f) + 0.55f).coerceIn(0.18f, 1f)
            } else {
                0.12f + (i % 3) * 0.03f
            }
            val barH = maxBarH * wave
            val x = i * (barWidth + gap)
            val y = maxBarH - barH
            val color = when {
                !isActive -> activeColor.copy(alpha = 0.25f)
                wave > 0.82f -> GoldBright
                else -> activeColor
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun WaveformMeter(
    samples: List<Float>,
    isRecording: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = samples.size.coerceAtLeast(1)
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val centerY = size.height / 2f
        samples.forEachIndexed { idx, amp ->
            val h = (amp.coerceIn(0.06f, 1f) * size.height * 0.9f).coerceAtLeast(4.dp.toPx())
            val x = idx * (barWidth + gap)
            drawRoundRect(
                color = if (isRecording) OnAirRed else GoldPrimary.copy(alpha = 0.45f),
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    testTag: String = ""
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = modifier
            .height(height)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .background(
                    brush = if (enabled) GoldBrush() else Brush.linearGradient(
                        listOf(SurfaceElevated, SurfaceElevated)
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    icon()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) ObsidianBg else TextPewter,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GoldPrimary.copy(alpha = 0.24f),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    Surface(
        color = SurfaceCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun MiniBroadcastBar(
    runtime: BroadcastRuntimeState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying = runtime.status == BroadcastStatus.PLAYING ||
        runtime.status == BroadcastStatus.ANNOUNCING ||
        runtime.status == BroadcastStatus.BUFFERING

    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (isPlaying) GoldPrimary.copy(alpha = 0.5f) else GoldPrimary.copy(alpha = 0.2f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenConsole)
            .testTag("mini_broadcast_bar")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when (runtime.status) {
                            BroadcastStatus.PLAYING, BroadcastStatus.ANNOUNCING -> BroadcastGreen
                            BroadcastStatus.BUFFERING, BroadcastStatus.PAUSED -> WarningAmber
                            BroadcastStatus.ERROR -> OnAirRed
                            BroadcastStatus.STOPPED -> TextPewter.copy(alpha = 0.5f)
                        }
                    )
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = runtime.currentTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (runtime.isDjSpeaking) runtime.activeDjText else runtime.currentSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (runtime.isDjSpeaking) GoldBright else TextPewter,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("mini_bar_play_pause")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Iniciar rádio",
                    tint = GoldBright,
                    modifier = Modifier.size(26.dp)
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("mini_bar_next")
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "Próxima música",
                    tint = TextIvory,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = GoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPewter
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}
