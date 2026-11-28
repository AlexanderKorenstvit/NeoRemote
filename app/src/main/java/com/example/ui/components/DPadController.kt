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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.model.RemoteCommand
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceBorder
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.DpadButtonNormal
import com.example.ui.theme.DpadButtonPressed
import com.example.ui.theme.DpadRimBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.rgbAmbientGlow

import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VolumeMute
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson

@Composable
fun DPadController(
    onCommand: (RemoteCommand) -> Unit,
    modifier: Modifier = Modifier,
    strings: AppStrings = AppStrings.get(AppLanguage.HEBREW),
    volumeLevel: Int = 32,
    isMuted: Boolean = false,
    channelNumber: Int = 12
) {
    val accentColor = MaterialTheme.colorScheme.primary

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Essential TV navigation row (Back, Home, Menu, Exit)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickNavButton(
                    icon = Icons.Default.ArrowBack,
                    label = strings.back,
                    testTag = "btn_nav_back",
                    onClick = { onCommand(RemoteCommand.Back) }
                )
                QuickNavButton(
                    icon = Icons.Default.Home,
                    label = strings.home,
                    accentTint = accentColor,
                    testTag = "btn_nav_home",
                    onClick = { onCommand(RemoteCommand.Home) }
                )
                QuickNavButton(
                    icon = Icons.Default.Menu,
                    label = strings.menu,
                    testTag = "btn_nav_menu",
                    onClick = { onCommand(RemoteCommand.Menu) }
                )
                QuickNavButton(
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    label = strings.exit,
                    testTag = "btn_nav_exit",
                    onClick = { onCommand(RemoteCommand.Exit) }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Central Cockpit Row: [Volume Capsule] [Circular D-Pad Dial] [Channel Capsule]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Volume Rocker Capsule
                FlankingRockerCapsule(
                    label = strings.volume,
                    indicator = if (isMuted) strings.muted else "$volumeLevel%",
                    indicatorColor = if (isMuted) NeonCrimson else accentColor,
                    topIcon = Icons.Default.Add,
                    topTag = "btn_vol_up",
                    onTopClick = { onCommand(RemoteCommand.VolumeUp) },
                    middleIcon = Icons.Default.VolumeMute,
                    middleTag = "btn_mute",
                    middleTint = if (isMuted) NeonCrimson else TextMuted,
                    onMiddleClick = { onCommand(RemoteCommand.Mute) },
                    bottomIcon = Icons.Default.Remove,
                    bottomTag = "btn_vol_down",
                    onBottomClick = { onCommand(RemoteCommand.VolumeDown) }
                )

                // Center: Circular Master D-Pad Dial
                Box(
                    modifier = Modifier
                        .size(192.dp)
                        .shadow(14.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    DpadRimBg,
                                    CyberSurfaceVariant,
                                    CyberSurface
                                )
                            )
                        )
                        .rgbAmbientGlow(CircleShape, 2.dp)
                        .testTag("dpad_controller"),
                    contentAlignment = Alignment.Center
                ) {
                    // Top Direction: UP
                    DirectionalButton(
                        icon = Icons.Default.KeyboardArrowUp,
                        contentDescription = strings.navUp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = 8.dp)
                            .testTag("dpad_up"),
                        onClick = { onCommand(RemoteCommand.Up) }
                    )

                    // Bottom Direction: DOWN
                    DirectionalButton(
                        icon = Icons.Default.KeyboardArrowDown,
                        contentDescription = strings.navDown,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = (-8).dp)
                            .testTag("dpad_down"),
                        onClick = { onCommand(RemoteCommand.Down) }
                    )

                    // Left Direction: LEFT
                    DirectionalButton(
                        icon = Icons.Default.KeyboardArrowLeft,
                        contentDescription = strings.navLeft,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = 8.dp)
                            .testTag("dpad_left"),
                        onClick = { onCommand(RemoteCommand.Left) }
                    )

                    // Right Direction: RIGHT
                    DirectionalButton(
                        icon = Icons.Default.KeyboardArrowRight,
                        contentDescription = strings.navRight,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = (-8).dp)
                            .testTag("dpad_right"),
                        onClick = { onCommand(RemoteCommand.Right) }
                    )

                    // Center Disc: OK / SELECT
                    val centerInteraction = remember { MutableInteractionSource() }
                    val isCenterPressed by centerInteraction.collectIsPressedAsState()

                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .shadow(8.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
                            .clip(CircleShape)
                            .background(
                                if (isCenterPressed)
                                    Brush.radialGradient(listOf(accentColor, DpadButtonPressed))
                                else
                                    Brush.radialGradient(listOf(DpadButtonNormal, CyberSurfaceElevated))
                            )
                            .rgbAmbientGlow(CircleShape, if (isCenterPressed) 2.5.dp else 1.5.dp)
                            .clickable(
                                interactionSource = centerInteraction,
                                indication = null
                            ) { onCommand(RemoteCommand.Center) }
                            .testTag("dpad_ok"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.ok,
                            color = if (isCenterPressed) Color.White else accentColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }
                }

                // Right: Channel Rocker Capsule
                FlankingRockerCapsule(
                    label = strings.channel,
                    indicator = "CH $channelNumber",
                    indicatorColor = NeonAmber,
                    topIcon = Icons.Default.KeyboardArrowUp,
                    topTag = "btn_ch_up",
                    onTopClick = { onCommand(RemoteCommand.ChannelUp) },
                    middleIcon = Icons.Default.History,
                    middleTag = "btn_ch_recall",
                    middleTint = TextMuted,
                    onMiddleClick = { onCommand(RemoteCommand.ChannelRecall) },
                    bottomIcon = Icons.Default.KeyboardArrowDown,
                    bottomTag = "btn_ch_down",
                    onBottomClick = { onCommand(RemoteCommand.ChannelDown) }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary Utility Bar (Voice Search, TV Guide, TV Info) — Equal width, uncrowded
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberSurfaceElevated)
                        .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(12.dp))
                        .clickable { onCommand(RemoteCommand.Assistant) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("btn_voice_assistant"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = strings.googleAssistant,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.googleAssistant,
                        color = TextWhite,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberSurfaceElevated)
                        .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(12.dp))
                        .clickable { onCommand(RemoteCommand.Guide) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("btn_tv_guide"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ListAlt,
                        contentDescription = strings.openTvGuide,
                        tint = NeonAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.tabKeypad,
                        color = TextWhite,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberSurfaceElevated)
                        .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(12.dp))
                        .clickable { onCommand(RemoteCommand.Info) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("btn_tv_info"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = strings.info,
                        tint = TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.info,
                        color = TextMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FlankingRockerCapsule(
    label: String,
    indicator: String,
    indicatorColor: Color,
    topIcon: ImageVector,
    topTag: String,
    onTopClick: () -> Unit,
    middleIcon: ImageVector,
    middleTag: String,
    middleTint: Color,
    onMiddleClick: () -> Unit,
    bottomIcon: ImageVector,
    bottomTag: String,
    onBottomClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(52.dp)
    ) {
        Text(
            text = label,
            color = TextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = indicator,
            color = indicatorColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Column(
            modifier = Modifier
                .width(48.dp)
                .height(154.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(CyberSurfaceElevated, CyberSurface, CyberSurfaceElevated)
                    )
                )
                .rgbAmbientGlow(RoundedCornerShape(26.dp), 1.5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Half
            RockerButton(
                icon = topIcon,
                contentDesc = "Up",
                testTag = topTag,
                onClick = onTopClick
            )

            // Middle Action
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(CyberSurfaceBorder.copy(alpha = 0.5f))
                    .clickable { onMiddleClick() }
                    .testTag(middleTag),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = middleIcon,
                    contentDescription = null,
                    tint = middleTint,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Bottom Half
            RockerButton(
                icon = bottomIcon,
                contentDesc = "Down",
                testTag = bottomTag,
                onClick = onBottomClick
            )
        }
    }
}

@Composable
private fun RockerButton(
    icon: ImageVector,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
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
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DirectionalButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (isPressed) accentColor.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isPressed) accentColor else TextWhite,
            modifier = Modifier.size(36.dp)
        )
    }
}

@Composable
private fun QuickNavButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    accentTint: Color? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(6.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    if (isPressed)
                        (accentTint ?: CyberSurfaceElevated).copy(alpha = 0.4f)
                    else
                        CyberSurface
                )
                .rgbAmbientGlow(CircleShape, 1.2.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentTint ?: (if (isPressed) TextWhite else TextMuted),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (isPressed) TextWhite else TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
