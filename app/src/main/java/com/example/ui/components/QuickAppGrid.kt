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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.VideoLibrary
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RemoteCommand
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceBorder
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.rgbAmbientGlow
import com.example.localization.AppLanguage
import com.example.localization.AppStrings

data class TvAppShortcut(
    val name: String,
    val icon: ImageVector,
    val brandColor: Color,
    val category: String,
    val packageName: String
)

@Composable
fun QuickAppGrid(
    onCommand: (RemoteCommand) -> Unit,
    modifier: Modifier = Modifier,
    strings: AppStrings = AppStrings.get(AppLanguage.HEBREW)
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val settingsIconColor = TextMuted

    val appList = remember(strings, settingsIconColor) {
        listOf(
            TvAppShortcut("YouTube", Icons.Default.PlayCircle, NeonCrimson, strings.categoryVideo, "com.google.android.youtube.tv"),
            TvAppShortcut("Netflix", Icons.Default.Movie, Color(0xFFE50914), strings.categoryMovies, "com.netflix.ninja"),
            TvAppShortcut("Disney+", Icons.Default.RocketLaunch, Color(0xFF113CCF), strings.categorySeries, "com.disney.disneyplus"),
            TvAppShortcut("Prime Video", Icons.Default.VideoLibrary, NeonCyan, strings.categoryStreaming, "com.amazon.amazonvideo.livingroom"),
            TvAppShortcut("Spotify", Icons.Default.MusicNote, NeonEmerald, strings.categoryMusic, "com.spotify.tv.android"),
            TvAppShortcut("Twitch", Icons.Default.LiveTv, Color(0xFF9146FF), strings.categoryLiveStreams, "tv.twitch.android.app"),
            TvAppShortcut("Google Play", Icons.Default.Shop, NeonAmber, strings.categoryStore, "com.android.vending"),
            TvAppShortcut(strings.webBrowser, Icons.Default.Language, Color(0xFF00B0FF), strings.categoryInternet, "com.android.chrome"),
            TvAppShortcut(strings.tvSettings, Icons.Default.Settings, settingsIconColor, strings.categorySystem, "com.android.tv.settings")
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Apps,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = strings.quickAppsTitle,
                color = TextWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_app_grid"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            appList.chunked(3).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowApps.forEach { app ->
                        Box(modifier = Modifier.weight(1f)) {
                            AppLauncherCard(
                                app = app,
                                onClick = {
                                    onCommand(RemoteCommand.LaunchApp(app.name, app.packageName))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLauncherCard(
    app: TvAppShortcut,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                brush = if (isPressed)
                    Brush.verticalGradient(listOf(app.brandColor.copy(alpha = 0.35f), app.brandColor.copy(alpha = 0.15f)))
                else
                    Brush.verticalGradient(listOf(CyberSurfaceElevated, CyberSurface))
            )
            .rgbAmbientGlow(RoundedCornerShape(14.dp), 1.2.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .testTag("app_${app.name.lowercase().replace(" ", "_")}")
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(app.brandColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = app.icon,
                contentDescription = app.name,
                tint = app.brandColor,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = app.name,
            color = TextWhite,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
