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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RemoteCommand
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceBorder
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonYellow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.rgbAmbientGlow
import com.example.localization.AppLanguage
import com.example.localization.AppStrings

@Composable
fun NumpadGrid(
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
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // The 4 Iconic Android TV Color Buttons (Red, Green, Yellow, Blue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColorActionButton(
                    label = strings.redColor,
                    color = NeonCrimson,
                    testTag = "btn_color_red",
                    modifier = Modifier.weight(1f),
                    onClick = { onCommand(RemoteCommand.ColorRed) }
                )
                ColorActionButton(
                    label = strings.greenColor,
                    color = NeonEmerald,
                    testTag = "btn_color_green",
                    modifier = Modifier.weight(1f),
                    onClick = { onCommand(RemoteCommand.ColorGreen) }
                )
                ColorActionButton(
                    label = strings.yellowColor,
                    color = NeonYellow,
                    testTag = "btn_color_yellow",
                    modifier = Modifier.weight(1f),
                    onClick = { onCommand(RemoteCommand.ColorYellow) }
                )
                ColorActionButton(
                    label = strings.blueColor,
                    color = NeonBlue,
                    testTag = "btn_color_blue",
                    modifier = Modifier.weight(1f),
                    onClick = { onCommand(RemoteCommand.ColorBlue) }
                )
            }

            // Numeric Keypad 3x4
            val numberRows = listOf(
                listOf(1, 2, 3),
                listOf(4, 5, 6),
                listOf(7, 8, 9)
            )

            numberRows.forEach { rowNums ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowNums.forEach { num ->
                        NumericKey(
                            label = "$num",
                            testTag = "btn_num_$num",
                            onClick = { onCommand(RemoteCommand.Number(num)) }
                        )
                    }
                }
            }

            // Bottom numeric row: dot (.), 0, backspace / guide
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NumericKey(
                    label = ".",
                    testTag = "btn_num_dot",
                    onClick = { onCommand(RemoteCommand.Dot) }
                )
                NumericKey(
                    label = "0",
                    testTag = "btn_num_0",
                    onClick = { onCommand(RemoteCommand.Number(0)) }
                )
                // Backspace / Clear
                NumericSpecialKey(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    testTag = "btn_num_backspace",
                    onClick = { onCommand(RemoteCommand.Back) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Direct TV Guide (EPG) Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberSurfaceElevated)
                    .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(12.dp))
                    .clickable { onCommand(RemoteCommand.Guide) }
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ListAlt,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = strings.openTvGuide,
                    color = TextWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NumericKey(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(if (isPressed) accentColor.copy(alpha = 0.3f) else CyberSurfaceElevated)
            .rgbAmbientGlow(CircleShape, 1.2.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isPressed) accentColor else TextWhite,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun NumericSpecialKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(if (isPressed) accentColor.copy(alpha = 0.3f) else CyberSurfaceElevated)
            .rgbAmbientGlow(CircleShape, 1.2.dp)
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
            contentDescription = "Backspace",
            tint = if (isPressed) accentColor else TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ColorActionButton(
    label: String,
    color: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isPressed) color else color.copy(alpha = 0.25f))
                .border(1.5.dp, color, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label.split(" ").first(),
            color = color,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
