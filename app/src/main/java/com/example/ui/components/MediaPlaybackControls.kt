package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import com.example.model.RemoteCommand
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceBorder
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.rgbAmbientGlow
import com.example.localization.AppLanguage
import com.example.localization.AppStrings

@Composable
fun MediaPlaybackControls(
    volumeLevel: Int,
    isMuted: Boolean,
    onCommand: (RemoteCommand) -> Unit,
    modifier: Modifier = Modifier,
    strings: AppStrings = AppStrings.get(AppLanguage.HEBREW)
) {
    val accentColor = MaterialTheme.colorScheme.primary

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quick Seek Row: -10s (Left), Play/Pause Master (Center), +10s (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaActionButton(
                    icon = Icons.Default.FastRewind,
                    label = strings.rewind10,
                    testTag = "btn_media_rewind",
                    size = 52.dp,
                    onClick = { onCommand(RemoteCommand.Rewind) }
                )

                // Center Giant Play/Pause Ring
                val centerInteraction = remember { MutableInteractionSource() }
                val isCenterPressed by centerInteraction.collectIsPressedAsState()

                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .shadow(16.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    if (isCenterPressed) accentColor else accentColor.copy(alpha = 0.85f),
                                    CyberSurface
                                )
                            )
                        )
                        .rgbAmbientGlow(CircleShape, 2.5.dp)
                        .clickable(
                            interactionSource = centerInteraction,
                            indication = null
                        ) { onCommand(RemoteCommand.PlayPause) }
                        .testTag("btn_media_play_pause"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = "Pause",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                MediaActionButton(
                    icon = Icons.Default.FastForward,
                    label = strings.fastForward10,
                    testTag = "btn_media_fast_forward",
                    size = 52.dp,
                    onClick = { onCommand(RemoteCommand.FastForward) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Secondary Track Transport: Prev (Left), Stop (Center), Next (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaActionButton(
                    icon = Icons.Default.SkipPrevious,
                    label = strings.previous,
                    testTag = "btn_media_prev",
                    size = 44.dp,
                    onClick = { onCommand(RemoteCommand.PrevTrack) }
                )

                MediaActionButton(
                    icon = Icons.Default.Stop,
                    label = strings.stop,
                    testTag = "btn_media_stop",
                    size = 44.dp,
                    accent = NeonCrimson,
                    onClick = { onCommand(RemoteCommand.Stop) }
                )

                MediaActionButton(
                    icon = Icons.Default.SkipNext,
                    label = strings.next,
                    testTag = "btn_media_next",
                    size = 44.dp,
                    onClick = { onCommand(RemoteCommand.NextTrack) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Live Volume Fader Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CyberSurface)
                    .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                            contentDescription = null,
                            tint = if (isMuted) NeonCrimson else accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tvVolume,
                            color = TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = if (isMuted) strings.muted else "$volumeLevel%",
                        color = if (isMuted) NeonCrimson else accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Slider(
                    value = volumeLevel.toFloat(),
                    onValueChange = { newVol ->
                        val diff = newVol.toInt() - volumeLevel
                        if (diff > 0) onCommand(RemoteCommand.VolumeUp)
                        else if (diff < 0) onCommand(RemoteCommand.VolumeDown)
                    },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = CyberSurfaceElevated
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("media_volume_slider")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Cinema Quick Controls (Subtitles, Audio Language, Aspect Ratio)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CinemaChip(
                    icon = Icons.Default.ClosedCaption,
                    label = strings.subtitles,
                    testTag = "btn_media_subtitles",
                    modifier = Modifier.weight(1f),
                    onClick = { onCommand(RemoteCommand.Subtitles) }
                )
                CinemaChip(
                    icon = Icons.Default.GraphicEq,
                    label = strings.audio,
                    testTag = "btn_media_audio",
                    modifier = Modifier.weight(1f),
                    onClick = { onCommand(RemoteCommand.AudioTrack) }
                )
                CinemaChip(
                    icon = Icons.Default.AspectRatio,
                    label = strings.aspectRatio,
                    testTag = "btn_media_aspect",
                    modifier = Modifier.weight(1f),
                    onClick = { onCommand(RemoteCommand.AspectRatio) }
                )
            }
        }
    }
}

@Composable
private fun MediaActionButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    size: androidx.compose.ui.unit.Dp,
    accent: Color? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val activeColor = accent ?: MaterialTheme.colorScheme.primary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (isPressed) activeColor.copy(alpha = 0.3f) else CyberSurfaceElevated)
                .rgbAmbientGlow(CircleShape, 1.2.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isPressed) activeColor else (accent ?: TextWhite),
                modifier = Modifier.size(size * 0.45f)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CinemaChip(
    icon: ImageVector,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CyberSurfaceElevated)
            .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = NeonAmber,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = TextWhite,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
