package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.localization.AppStrings
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceBorder
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun HelpAndExplanationDialog(
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    var activeTab by remember { mutableStateOf(0) } // 0: Connection, 1: Remote Controls, 2: FAQ

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(CyberSurface)
                .border(1.5.dp, CyberSurfaceBorder, RoundedCornerShape(22.dp))
                .padding(18.dp)
                .testTag("help_explanation_dialog")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.helpDialogTitle,
                        color = TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tab Selector Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberSurfaceElevated)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HelpTabPill(
                    title = strings.helpTabConnection,
                    isSelected = activeTab == 0,
                    accentColor = accentColor,
                    onClick = { activeTab = 0 }
                )
                HelpTabPill(
                    title = strings.helpTabControls,
                    isSelected = activeTab == 1,
                    accentColor = accentColor,
                    onClick = { activeTab = 1 }
                )
                HelpTabPill(
                    title = strings.helpTabTrouble,
                    isSelected = activeTab == 2,
                    accentColor = accentColor,
                    onClick = { activeTab = 2 }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                when (activeTab) {
                    0 -> ConnectionGuideContent(strings, accentColor)
                    1 -> RemoteControlsGuideContent(strings, accentColor)
                    2 -> TroubleshootingContent(strings, accentColor)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dismiss Button
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("btn_close_help_dialog"),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(strings.closeHelpGuide, color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HelpTabPill(
    title: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) accentColor.copy(alpha = 0.25f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) accentColor else TextMuted,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun ConnectionGuideContent(strings: AppStrings, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HelpSectionCard(
            num = "1",
            title = strings.step1Title,
            desc = strings.step1Desc
        )
        HelpSectionCard(
            num = "2",
            title = strings.step2Title,
            desc = strings.step2Desc
        )
        HelpSectionCard(
            num = "3",
            title = strings.step3Title,
            desc = strings.step3Desc
        )
        HelpTipBox(
            title = "💡 תואם לכל סוגי הטלוויזיות",
            desc = strings.universalCompat
        )
    }
}

@Composable
private fun RemoteControlsGuideContent(strings: AppStrings, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ControlFeatureRow(
            icon = Icons.Default.Tune,
            title = strings.tabNav,
            desc = strings.hintNavTab
        )
        ControlFeatureRow(
            icon = Icons.Default.Mouse,
            title = strings.tabMouse,
            desc = strings.hintMouseTab
        )
        ControlFeatureRow(
            icon = Icons.Default.Tv,
            title = strings.tabApps,
            desc = strings.hintAppsTab
        )
    }
}

@Composable
private fun TroubleshootingContent(strings: AppStrings, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HelpTipBox(
            title = "❓ מה לעשות אם הטלוויזיה לא מגיבה?",
            desc = "1. וודא שהבלוטוס בטלפון ובטלוויזיה פועל.\n2. לחץ 'הפוך לגלוי' ונסה לנקות צימוד ישן ולהוסיף מחדש.\n3. ניתן להשתמש בחיבור ישיר דרך Wi-Fi לפי כתובת IP בהגדרות השלט."
        )
        HelpTipBox(
            title = "🔒 האם הצימוד בטוח?",
            desc = "כן, הצימוד מתבצע ישירות מול הטלוויזיה שלכם בבית באמצעות תקן Bluetooth HID המאובטח של אנדרואיד."
        )
    }
}

@Composable
private fun HelpSectionCard(num: String, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CyberSurfaceElevated)
            .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(NeonCyan.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(num, color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(title, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(desc, color = TextMuted, fontSize = 11.sp, lineHeight = 14.sp)
        }
    }
}

@Composable
private fun ControlFeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CyberSurfaceElevated)
            .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(title, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = TextMuted, fontSize = 10.sp, lineHeight = 13.sp)
        }
    }
}

@Composable
private fun HelpTipBox(title: String, desc: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NeonAmber.copy(alpha = 0.15f))
            .border(1.dp, NeonAmber.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Text(title, color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(desc, color = TextWhite, fontSize = 10.sp, lineHeight = 14.sp)
    }
}
