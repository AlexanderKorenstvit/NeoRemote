package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceBorder
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.rgbAmbientGlow
import com.example.ui.theme.TextMuted
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.theme.TextWhite

@Composable
fun TrackpadSurface(
    sensitivity: Float,
    onSensitivityChange: (Float) -> Unit,
    onMouseMove: (Float, Float) -> Unit,
    onMouseClick: (Boolean) -> Unit,
    onMouseScroll: (Float) -> Unit,
    modifier: Modifier = Modifier,
    strings: AppStrings = AppStrings.get(AppLanguage.HEBREW)
) {
    val accentColor = MaterialTheme.colorScheme.primary
    var touchPos by remember { mutableStateOf<Offset?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Sensitivity Selector Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Mouse,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.airMouseTitle,
                    color = TextWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = strings.speed,
                    color = TextMuted,
                    fontSize = 11.sp
                )
                listOf(1.0f to "1x", 1.5f to "1.5x", 2.2f to "2x").forEach { (valSpeed, label) ->
                    val isSelected = sensitivity == valSpeed
                    Box(
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) accentColor else CyberSurfaceElevated)
                            .clickable { onSensitivityChange(valSpeed) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Color.Black else TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Main Touchpad Area with Scroll strip on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(192.dp)
        ) {
            // Touchpad Main Surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(192.dp)
                    .shadow(12.dp, RoundedCornerShape(20.dp), ambientColor = accentColor, spotColor = accentColor)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                CyberSurfaceElevated,
                                CyberSurface,
                                CyberSurfaceElevated
                            )
                        )
                    )
                    .rgbAmbientGlow(RoundedCornerShape(20.dp), 1.5.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { offset ->
                                touchPos = offset
                                onMouseClick(true)
                            },
                            onLongPress = { offset ->
                                touchPos = offset
                                onMouseClick(false) // Right Click
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset -> touchPos = offset },
                            onDragEnd = { touchPos = null },
                            onDragCancel = { touchPos = null },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                touchPos = change.position
                                onMouseMove(dragAmount.x, dragAmount.y)
                            }
                        )
                    }
                    .testTag("trackpad_touch_area"),
                contentAlignment = Alignment.Center
            ) {
                // Subtle Grid/Crosshair markings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Center subtle cross
                    drawLine(
                        color = Color.White.copy(alpha = 0.05f),
                        start = Offset(w / 2, h / 2 - 20),
                        end = Offset(w / 2, h / 2 + 20),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.05f),
                        start = Offset(w / 2 - 20, h / 2),
                        end = Offset(w / 2 + 20, h / 2),
                        strokeWidth = 1f
                    )

                    // Touch ripple particle
                    touchPos?.let { pos ->
                        drawCircle(
                            color = accentColor.copy(alpha = 0.25f),
                            radius = 42f,
                            center = pos
                        )
                        drawCircle(
                            color = accentColor,
                            radius = 6f,
                            center = pos
                        )
                    }
                }

                if (touchPos == null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdsClick,
                            contentDescription = null,
                            tint = TextMuted.copy(alpha = 0.5f),
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.slideToMove,
                            color = TextMuted.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = strings.tapHoldInstructions,
                            color = TextMuted.copy(alpha = 0.4f),
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Dedicated Vertical Scroll Strip
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(192.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CyberSurfaceElevated)
                    .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onMouseScroll(-dragAmount.y)
                        }
                    }
                    .testTag("trackpad_scroll_strip"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize().padding(vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.UnfoldMore,
                        contentDescription = "Scroll Wheel",
                        tint = NeonAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.scroll,
                        color = TextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(NeonAmber.copy(alpha = 0.7f))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Dedicated Bottom Mouse Click Bar (Left Click & Right Click) — Equal width, spacious
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Click (Select)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CyberSurfaceElevated)
                    .border(1.5.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .clickable { onMouseClick(true) }
                    .padding(horizontal = 8.dp)
                    .testTag("btn_mouse_left"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.leftClick,
                        color = TextWhite,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // Right Click (Back / Menu)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CyberSurfaceElevated)
                    .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(14.dp))
                    .clickable { onMouseClick(false) }
                    .padding(horizontal = 8.dp)
                    .testTag("btn_mouse_right"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.rightClick,
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
}
