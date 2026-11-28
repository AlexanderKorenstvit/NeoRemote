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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RemoteCommand
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceBorder
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.TextMuted
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.theme.TextWhite

@Composable
fun VolumeChannelRocker(
    volumeLevel: Int,
    isMuted: Boolean,
    channelNumber: Int,
    onCommand: (RemoteCommand) -> Unit,
    modifier: Modifier = Modifier,
    strings: AppStrings = AppStrings.get(AppLanguage.HEBREW)
) {
    val accentColor = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Column: Volume Rocker Capsule
        RockerCapsule(
            title = strings.volume,
            subtitle = if (isMuted) strings.muted else "$volumeLevel%",
            subtitleColor = if (isMuted) NeonCrimson else accentColor,
            topIcon = Icons.Default.Add,
            topTag = "btn_vol_up",
            onTopClick = { onCommand(RemoteCommand.VolumeUp) },
            middleContent = {
                RockerCenterButton(
                    icon = Icons.Default.VolumeMute,
                    contentDesc = "Mute",
                    testTag = "btn_mute",
                    tint = if (isMuted) NeonCrimson else TextMuted,
                    onClick = { onCommand(RemoteCommand.Mute) }
                )
            },
            bottomIcon = Icons.Default.Remove,
            bottomTag = "btn_vol_down",
            onBottomClick = { onCommand(RemoteCommand.VolumeDown) }
        )

        // Middle Status Pill (Quick TV Channel recall)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(CyberSurface.copy(alpha = 0.6f))
                .border(1.dp, CyberSurfaceBorder.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = strings.currentCh,
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$channelNumber",
                color = NeonAmber,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(CyberSurfaceElevated)
                    .clickable { onCommand(RemoteCommand.ChannelRecall) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = strings.recall,
                    tint = TextMuted,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = strings.recall,
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Right Column: Channel Rocker Capsule
        RockerCapsule(
            title = strings.channel,
            subtitle = "CH $channelNumber",
            subtitleColor = NeonAmber,
            topIcon = Icons.Default.KeyboardArrowUp,
            topTag = "btn_ch_up",
            onTopClick = { onCommand(RemoteCommand.ChannelUp) },
            middleContent = {
                RockerCenterButton(
                    icon = Icons.Default.History,
                    contentDesc = strings.recall,
                    testTag = "btn_ch_recall",
                    tint = TextMuted,
                    onClick = { onCommand(RemoteCommand.ChannelRecall) }
                )
            },
            bottomIcon = Icons.Default.KeyboardArrowDown,
            bottomTag = "btn_ch_down",
            onBottomClick = { onCommand(RemoteCommand.ChannelDown) }
        )
    }
}

@Composable
private fun RockerCapsule(
    title: String,
    subtitle: String,
    subtitleColor: Color,
    topIcon: ImageVector,
    topTag: String,
    onTopClick: () -> Unit,
    middleContent: @Composable () -> Unit,
    bottomIcon: ImageVector,
    bottomTag: String,
    onBottomClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Text(
            text = subtitle,
            color = subtitleColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Capsule Body
        Column(
            modifier = Modifier
                .width(58.dp)
                .height(144.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CyberSurfaceElevated,
                            CyberSurface,
                            CyberSurfaceElevated
                        )
                    )
                )
                .border(1.5.dp, CyberSurfaceBorder, RoundedCornerShape(32.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Rocker Half
            RockerHalfButton(
                icon = topIcon,
                contentDesc = "Rocker Up",
                testTag = topTag,
                isTop = true,
                onClick = onTopClick
            )

            // Middle Separator / Button
            middleContent()

            // Bottom Rocker Half
            RockerHalfButton(
                icon = bottomIcon,
                contentDesc = "Rocker Down",
                testTag = bottomTag,
                isTop = false,
                onClick = onBottomClick
            )
        }
    }
}

@Composable
private fun RockerHalfButton(
    icon: ImageVector,
    contentDesc: String,
    testTag: String,
    isTop: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(
                if (isTop) RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                else RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
            )
            .background(if (isPressed) accentColor.copy(alpha = 0.3f) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (isPressed) accentColor else TextWhite,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun RockerCenterButton(
    icon: ImageVector,
    contentDesc: String,
    testTag: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(CyberSurfaceBorder.copy(alpha = 0.5f))
            .clickable { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}
