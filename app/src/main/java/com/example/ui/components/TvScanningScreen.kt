package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.BroadcastOnPersonal
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.VerificationState
import com.example.localization.AppStrings
import com.example.model.BluetoothDeviceItem
import com.example.model.ConnectionStatus
import com.example.model.DeviceCategory
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceBorder
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.rgbAmbientGlow

private enum class DeviceFilter {
    ALL,
    ANDROID_TV,
    PAIRED
}

@Composable
fun TvScanningScreen(
    connectionStatus: ConnectionStatus,
    connectedDevice: BluetoothDeviceItem?,
    pairedDevices: List<BluetoothDeviceItem>,
    discoveredDevices: List<BluetoothDeviceItem>,
    connectingDeviceAddress: String?,
    verificationState: VerificationState,
    isDiscoverable: Boolean,
    isBluetoothEnabled: Boolean,
    hasPermissions: Boolean,
    isWifiEnabled: Boolean = true,
    isScanningWifi: Boolean = false,
    isPhoneConnectedToWifi: Boolean = true,
    strings: AppStrings,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onMakeDiscoverable: () -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onConnect: (BluetoothDeviceItem) -> Unit,
    onCancelConnecting: () -> Unit,
    onDisconnect: () -> Unit,
    onSetTvIp: (String) -> Unit,
    onSetTvIpPort: (String, Int) -> Unit = { ip, _ -> onSetTvIp(ip) },
    onToggleWifiEnabled: () -> Unit = {},
    onScanWifiSubnet: () -> Unit = {},
    onTestWifiPing: suspend (String, Int) -> Result<Int> = { _, _ -> Result.success(12) },
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val isScanning = connectionStatus == ConnectionStatus.SCANNING
    val isConnecting = connectionStatus == ConnectionStatus.CONNECTING

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(DeviceFilter.ALL) }
    var isHelpGuideExpanded by remember { mutableStateOf(false) }
    var isWifiDirectExpanded by remember { mutableStateOf(false) }
    var ipInputText by remember { mutableStateOf("192.168.1.") }

    // Combine discovered + paired devices into unified list, avoiding duplicate MAC addresses
    val allDevices = remember(discoveredDevices, pairedDevices) {
        val map = linkedMapOf<String, BluetoothDeviceItem>()
        // Put paired devices first
        pairedDevices.forEach { map[it.address] = it }
        // Update/add discovered devices
        discoveredDevices.forEach { dev ->
            val existing = map[dev.address]
            if (existing != null) {
                map[dev.address] = existing.copy(rssi = dev.rssi, category = dev.category)
            } else {
                map[dev.address] = dev
            }
        }
        map.values.toList()
    }

    // Filter devices based on user selection & search query
    val filteredDevices = remember(allDevices, selectedFilter, searchQuery) {
        allDevices.filter { dev ->
            val matchesSearch = searchQuery.isBlank() ||
                dev.name.contains(searchQuery, ignoreCase = true) ||
                dev.address.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedFilter) {
                DeviceFilter.ALL -> true
                DeviceFilter.ANDROID_TV -> dev.category == DeviceCategory.ANDROID_TV ||
                    dev.category == DeviceCategory.GOOGLE_TV ||
                    dev.category == DeviceCategory.FIRE_TV ||
                    dev.name.contains("TV", ignoreCase = true) ||
                    dev.name.contains("Bravia", ignoreCase = true) ||
                    dev.name.contains("Chromecast", ignoreCase = true)
                DeviceFilter.PAIRED -> dev.isPaired
            }

            matchesSearch && matchesFilter
        }.sortedByDescending { it.rssi }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .testTag("tv_scanning_screen")
    ) {
        // 1. Top Action Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberSurfaceElevated.copy(alpha = 0.95f),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CyberSurface)
                            .testTag("btn_close_scanner")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back,
                            tint = TextWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = strings.scanningTitle,
                            color = TextWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isScanning) strings.scanningRadarActive
                            else if (filteredDevices.isNotEmpty()) "${filteredDevices.size} ${strings.tabApps}"
                            else strings.scanningSubtitle,
                            color = if (isScanning) NeonCyan else TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Help toggle
                    IconButton(
                        onClick = { isHelpGuideExpanded = !isHelpGuideExpanded },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Help Guide",
                            tint = if (isHelpGuideExpanded) accentColor else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Direct Wi-Fi IP Toggle
                    IconButton(
                        onClick = { isWifiDirectExpanded = !isWifiDirectExpanded },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isWifiEnabled) Icons.Default.Wifi else Icons.Default.WifiOff,
                            contentDescription = "Wi-Fi Mode & IP Link",
                            tint = if (isWifiEnabled) NeonEmerald else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Hardware / Permission Warnings if needed
        if (!hasPermissions) {
            PermissionWarningBanner(strings = strings, onGrant = onRequestPermissions)
        } else if (!isBluetoothEnabled) {
            BluetoothOffBanner(strings = strings, onEnable = onEnableBluetooth)
        }

        // 3. Wi-Fi Mode Quick Toggle Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CyberSurfaceElevated)
                .border(
                    width = 1.dp,
                    color = if (isWifiEnabled && isPhoneConnectedToWifi) NeonEmerald.copy(alpha = 0.5f) else if (isWifiEnabled) NeonAmber.copy(alpha = 0.5f) else CyberSurfaceBorder,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { isWifiDirectExpanded = !isWifiDirectExpanded }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isWifiEnabled && isPhoneConnectedToWifi) Icons.Default.Wifi else Icons.Default.WifiOff,
                    contentDescription = null,
                    tint = if (isWifiEnabled && isPhoneConnectedToWifi) NeonEmerald else if (isWifiEnabled) NeonAmber else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = strings.wifiModeTitle,
                        color = TextWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (!isWifiEnabled) strings.wifiModeDisabledLabel
                               else if (isPhoneConnectedToWifi) strings.wifiModeEnabledLabel
                               else strings.phoneNotConnectedToWifiTitle,
                        color = if (isWifiEnabled && isPhoneConnectedToWifi) NeonEmerald else if (isWifiEnabled) NeonAmber else TextMuted,
                        fontSize = 9.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = isWifiEnabled,
                    onCheckedChange = { onToggleWifiEnabled() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = NeonEmerald,
                        uncheckedThumbColor = TextMuted,
                        uncheckedTrackColor = CyberSurface
                    )
                )
            }
        }

        // 4. Expandable Help & Instructions Card
        AnimatedVisibility(
            visible = isHelpGuideExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            ScanningHelpGuideCard(
                strings = strings,
                isDiscoverable = isDiscoverable,
                onMakeDiscoverable = onMakeDiscoverable,
                accentColor = accentColor
            )
        }

        // 5. Expandable Wi-Fi Direct Controls & Subnet Scanner Card
        AnimatedVisibility(
            visible = isWifiDirectExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            WifiDirectIpCard(
                isWifiEnabled = isWifiEnabled,
                isScanningWifi = isScanningWifi,
                isPhoneConnectedToWifi = isPhoneConnectedToWifi,
                onToggleWifi = onToggleWifiEnabled,
                onScanSubnet = onScanWifiSubnet,
                onTestPing = onTestWifiPing,
                onConnectIp = { ip, port -> onSetTvIpPort(ip, port) },
                strings = strings,
                accentColor = accentColor
            )
        }

        // 5. Hero Radar & Scanning Loading Indicator
        HeroRadarCard(
            isScanning = isScanning,
            deviceCount = filteredDevices.size,
            accentColor = accentColor,
            strings = strings,
            onRescan = onStartScan,
            onStopScan = onStopScan,
            isDiscoverable = isDiscoverable,
            onMakeDiscoverable = onMakeDiscoverable
        )

        // 6. In-Flight Pairing Step Banner (Ensures user feels in total control during connection)
        AnimatedVisibility(
            visible = isConnecting,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            ConnectingControlBanner(
                connectingDeviceName = allDevices.firstOrNull { it.address == connectingDeviceAddress }?.name ?: strings.connectedTv,
                verificationState = verificationState,
                strings = strings,
                onCancel = onCancelConnecting,
                accentColor = accentColor
            )
        }

        // 7. Filter Chips & Quick Search (Horizontally Scrollable so labels never get cut off)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Filter: All
            FilterChip(
                selected = selectedFilter == DeviceFilter.ALL,
                onClick = { selectedFilter = DeviceFilter.ALL },
                label = {
                    Text(
                        text = "${strings.filterAll} (${allDevices.size})",
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accentColor.copy(alpha = 0.25f),
                    selectedLabelColor = accentColor,
                    containerColor = CyberSurfaceElevated,
                    labelColor = TextMuted
                ),
                shape = RoundedCornerShape(12.dp)
            )

            // Filter: Android TVs
            FilterChip(
                selected = selectedFilter == DeviceFilter.ANDROID_TV,
                onClick = { selectedFilter = DeviceFilter.ANDROID_TV },
                label = {
                    Text(
                        text = strings.filterAndroidTv,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(14.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                    selectedLabelColor = NeonCyan,
                    containerColor = CyberSurfaceElevated,
                    labelColor = TextMuted
                ),
                shape = RoundedCornerShape(12.dp)
            )

            // Filter: Paired / App History
            FilterChip(
                selected = selectedFilter == DeviceFilter.PAIRED,
                onClick = { selectedFilter = DeviceFilter.PAIRED },
                label = {
                    Text(
                        text = "${strings.filterPaired} (${pairedDevices.size})",
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NeonEmerald.copy(alpha = 0.25f),
                    selectedLabelColor = NeonEmerald,
                    containerColor = CyberSurfaceElevated,
                    labelColor = TextMuted
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Search text field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp)
                .height(48.dp),
            placeholder = { Text(strings.searchTvPlaceholder, color = TextMuted, fontSize = 12.sp) },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(14.dp))
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CyberSurface,
                unfocusedContainerColor = CyberSurface,
                focusedBorderColor = accentColor,
                unfocusedBorderColor = CyberSurfaceBorder,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // 8. Device Sections:
        // Distinguish between:
        // 1) Actively broadcasting devices in range right now (live discovery)
        // 2) Previously connected TV devices in this app (paired / app history)
        val activeNearbyDevices = remember(filteredDevices, discoveredDevices) {
            val discoveredAddrs = discoveredDevices.map { it.address }.toSet()
            filteredDevices.filter { it.address in discoveredAddrs && !it.isConnected }
        }

        val appHistoryDevices = remember(filteredDevices, discoveredDevices, connectedDevice) {
            val discoveredAddrs = discoveredDevices.map { it.address }.toSet()
            filteredDevices.filter { it.isConnected || it.address !in discoveredAddrs || it.isPaired }
        }

        if (filteredDevices.isEmpty()) {
            EmptyDevicesPlaceholder(
                isScanning = isScanning,
                strings = strings,
                accentColor = accentColor,
                onRescan = onStartScan,
                onMakeDiscoverable = onMakeDiscoverable
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Section 1: Live nearby devices (broadcasting airwaves right now)
                if (selectedFilter != DeviceFilter.PAIRED && activeNearbyDevices.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.sectionNearbyReal,
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(${activeNearbyDevices.size})",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }

                    items(activeNearbyDevices, key = { "nearby_${it.address}" }) { device ->
                        val isCurrentConnected = connectedDevice?.address == device.address
                        val isCurrentConnecting = isConnecting && connectingDeviceAddress == device.address

                        DiscoveredDeviceCard(
                            device = device,
                            isConnecting = isCurrentConnecting,
                            isConnected = isCurrentConnected,
                            strings = strings,
                            accentColor = accentColor,
                            onConnect = { onConnect(device) },
                            onCancelConnecting = onCancelConnecting,
                            onDisconnect = onDisconnect
                        )
                    }
                }

                // Section 2: Previously Connected in App (History)
                if (selectedFilter != DeviceFilter.ANDROID_TV && appHistoryDevices.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(NeonEmerald)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.sectionAppHistory,
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(${appHistoryDevices.size})",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }

                    items(appHistoryDevices, key = { "history_${it.address}" }) { device ->
                        val isCurrentConnected = connectedDevice?.address == device.address
                        val isCurrentConnecting = isConnecting && connectingDeviceAddress == device.address

                        DiscoveredDeviceCard(
                            device = device,
                            isConnecting = isCurrentConnecting,
                            isConnected = isCurrentConnected,
                            strings = strings,
                            accentColor = accentColor,
                            onConnect = { onConnect(device) },
                            onCancelConnecting = onCancelConnecting,
                            onDisconnect = onDisconnect
                        )
                    }
                }

                // Bottom spacer for comfortable scrolling
                item {
                    Spacer(modifier = Modifier.height(30.dp))
                }
            }
        }
    }
}

/**
 * Animated Hero Radar Card showing live scanning waves & controls
 */
@Composable
private fun HeroRadarCard(
    isScanning: Boolean,
    deviceCount: Int,
    accentColor: Color,
    strings: AppStrings,
    onRescan: () -> Unit,
    onStopScan: () -> Unit,
    isDiscoverable: Boolean,
    onMakeDiscoverable: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar_anim")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulsePhase"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp), ambientColor = accentColor.copy(alpha = 0.25f))
            .rgbAmbientGlow(RoundedCornerShape(20.dp), 1.dp),
        color = CyberSurfaceElevated.copy(alpha = 0.95f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val radarBorderColor = CyberSurfaceBorder

            // Radar Visualizer
            Box(
                modifier = Modifier
                    .size(68.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.width / 2f

                    // Static radar circles
                    drawCircle(color = radarBorderColor, radius = maxRadius * 0.4f, style = Stroke(1.dp.toPx()))
                    drawCircle(color = radarBorderColor, radius = maxRadius * 0.75f, style = Stroke(1.dp.toPx()))
                    drawCircle(color = radarBorderColor, radius = maxRadius, style = Stroke(1.dp.toPx()))

                    if (isScanning) {
                        // Expanding wave 1
                        val wave1Radius = maxRadius * pulsePhase
                        val wave1Alpha = (1f - pulsePhase).coerceIn(0f, 1f)
                        drawCircle(
                            color = NeonCyan.copy(alpha = wave1Alpha * 0.6f),
                            radius = wave1Radius,
                            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Expanding wave 2 (offset phase)
                        val phase2 = (pulsePhase + 0.5f) % 1f
                        val wave2Radius = maxRadius * phase2
                        val wave2Alpha = (1f - phase2).coerceIn(0f, 1f)
                        drawCircle(
                            color = accentColor.copy(alpha = wave2Alpha * 0.5f),
                            radius = wave2Radius,
                            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Center TV Beacon Icon
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isScanning) Brush.radialGradient(listOf(NeonCyan.copy(alpha = 0.4f), CyberSurface))
                            else Brush.radialGradient(listOf(accentColor.copy(alpha = 0.3f), CyberSurface))
                        )
                        .border(1.5.dp, if (isScanning) NeonCyan else CyberSurfaceBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isScanning) Icons.Default.BluetoothSearching else Icons.Default.Tv,
                        contentDescription = null,
                        tint = if (isScanning) NeonCyan else accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Radar Status & Device Counter
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            color = NeonCyan,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.scanningAirwaves,
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.scanFinished,
                            color = NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${deviceCount} ${strings.discoveredNearby.lowercase()}",
                    color = TextWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (isDiscoverable) strings.visibleBroadcastActive else strings.scanOrMakeDiscoverable,
                    color = if (isDiscoverable) NeonAmber else TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // In-Control Toggle Buttons
            Column(horizontalAlignment = Alignment.End) {
                Button(
                    onClick = {
                        if (isScanning) onStopScan() else onRescan()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isScanning) NeonCrimson.copy(alpha = 0.85f) else accentColor
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .testTag("btn_toggle_scan")
                ) {
                    if (isScanning) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.stopScan, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.rescan, color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Make visible button
                OutlinedButton(
                    onClick = onMakeDiscoverable,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isDiscoverable) NeonCyan else TextWhite
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    Icon(
                        imageVector = if (isDiscoverable) Icons.Default.BroadcastOnPersonal else Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isDiscoverable) strings.visibleToTvActive else strings.makeVisible,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Connecting In-Flight Control Banner
 * Guarantees the user is informed of every stage of pairing and can cancel anytime!
 */
@Composable
private fun ConnectingControlBanner(
    connectingDeviceName: String,
    verificationState: VerificationState,
    strings: AppStrings,
    onCancel: () -> Unit,
    accentColor: Color
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = NeonAmber)
            .border(1.5.dp, NeonAmber, RoundedCornerShape(16.dp))
            .testTag("connecting_control_banner"),
        color = CyberSurfaceElevated,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = NeonAmber,
                    strokeWidth = 2.5.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "${strings.connectingNow} $connectingDeviceName",
                        color = TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (verificationState) {
                            is VerificationState.Testing -> "${strings.pairingStageStep}${verificationState.testKey}"
                            else -> strings.step3Desc
                        },
                        color = NeonAmber,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // In-Control Cancel Button
            Button(
                onClick = onCancel,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCrimson),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(32.dp)
                    .testTag("btn_cancel_pairing")
            ) {
                Text(strings.cancelPairing, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Individual Discovered Device Card with Signal visualizer and connection buttons
 */
@Composable
private fun DiscoveredDeviceCard(
    device: BluetoothDeviceItem,
    isConnecting: Boolean,
    isConnected: Boolean,
    strings: AppStrings,
    accentColor: Color,
    onConnect: () -> Unit,
    onCancelConnecting: () -> Unit,
    onDisconnect: () -> Unit
) {
    val isWifi = device.address.contains(".") && !device.address.matches(Regex("([0-9A-Fa-f]{2}[:-]){5}([0-9A-Fa-f]{2})"))
    val deviceIcon = when {
        isWifi -> Icons.Default.Wifi
        device.category == DeviceCategory.GOOGLE_TV -> Icons.Default.Cast
        device.category == DeviceCategory.SMART_PROJECTOR -> Icons.Default.Videocam
        device.category == DeviceCategory.ANDROID_TABLET -> Icons.Default.TabletAndroid
        else -> Icons.Default.Tv
    }

    val borderColor = when {
        isConnected -> NeonEmerald
        isConnecting -> NeonAmber
        isWifi -> NeonEmerald.copy(alpha = 0.6f)
        device.isPaired -> NeonCyan.copy(alpha = 0.5f)
        else -> CyberSurfaceBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.2.dp, borderColor, RoundedCornerShape(16.dp))
            .testTag("discovered_card_${device.address.replace(":", "")}"),
        color = CyberSurfaceElevated,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Category Icon
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isConnected -> NeonEmerald.copy(alpha = 0.2f)
                                    isConnecting -> NeonAmber.copy(alpha = 0.2f)
                                    isWifi -> NeonEmerald.copy(alpha = 0.2f)
                                    device.category == DeviceCategory.GOOGLE_TV -> NeonCyan.copy(alpha = 0.2f)
                                    else -> accentColor.copy(alpha = 0.15f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = deviceIcon,
                            contentDescription = null,
                            tint = when {
                                isConnected -> NeonEmerald
                                isConnecting -> NeonAmber
                                isWifi -> NeonEmerald
                                device.category == DeviceCategory.GOOGLE_TV -> NeonCyan
                                else -> accentColor
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = device.name,
                                color = TextWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (isWifi) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(NeonEmerald.copy(alpha = 0.2f))
                                        .border(1.dp, NeonEmerald.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text("Wi-Fi IP", color = NeonEmerald, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(NeonCyan.copy(alpha = 0.15f))
                                        .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text("Bluetooth", color = NeonCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = device.category.name.replace("_", " "),
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "•",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = device.address,
                                color = TextMuted.copy(alpha = 0.8f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Signal Bars Visualizer
                RssiSignalBars(rssi = device.rssi, strings = strings)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                isConnected -> NeonEmerald.copy(alpha = 0.2f)
                                isConnecting -> NeonAmber.copy(alpha = 0.2f)
                                device.isPaired -> NeonCyan.copy(alpha = 0.15f)
                                else -> CyberSurface
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when {
                            isConnected -> strings.connectedPill
                            isConnecting -> strings.connectingNow
                            device.isPaired -> strings.pairedStatus
                            else -> strings.readyToPair
                        },
                        color = when {
                            isConnected -> NeonEmerald
                            isConnecting -> NeonAmber
                            device.isPaired -> NeonCyan
                            else -> TextMuted
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Control Action Button
                when {
                    isConnecting -> {
                        Button(
                            onClick = onCancelConnecting,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCrimson),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 34.dp)
                        ) {
                            Text(strings.cancelPairing, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    isConnected -> {
                        OutlinedButton(
                            onClick = onDisconnect,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCrimson),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 34.dp)
                        ) {
                            Text(strings.disconnect, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onConnect,
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .testTag("btn_connect_${device.address.replace(":", "")}")
                        ) {
                            Text(
                                text = if (device.isPaired) strings.connect else strings.pairAndConnect,
                                color = Color.Black,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Visual Signal Strength (RSSI) 4-bar indicator
 */
@Composable
private fun RssiSignalBars(rssi: Int, strings: AppStrings) {
    val barColor = when {
        rssi >= -55 -> NeonEmerald
        rssi >= -70 -> NeonCyan
        rssi >= -85 -> NeonAmber
        else -> TextMuted
    }

    val activeBars = when {
        rssi >= -55 -> 4
        rssi >= -70 -> 3
        rssi >= -85 -> 2
        else -> 1
    }

    val signalLabel = when {
        rssi >= -55 -> strings.signalStrong
        rssi >= -70 -> strings.signalGood
        else -> strings.signalFair
    }

    Column(horizontalAlignment = Alignment.End) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (activeBars >= 1) barColor else CyberSurfaceBorder)
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(9.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (activeBars >= 2) barColor else CyberSurfaceBorder)
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(13.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (activeBars >= 3) barColor else CyberSurfaceBorder)
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(17.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (activeBars >= 4) barColor else CyberSurfaceBorder)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "$rssi dBm",
            color = barColor,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Empty Discovered State with empowering tips and actions
 */
@Composable
private fun EmptyDevicesPlaceholder(
    isScanning: Boolean,
    strings: AppStrings,
    accentColor: Color,
    onRescan: () -> Unit,
    onMakeDiscoverable: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(CyberSurfaceElevated)
                .border(1.dp, CyberSurfaceBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    color = NeonCyan,
                    strokeWidth = 3.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Sensors,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (isScanning) strings.scanningAirwaves else strings.noDevicesDetected,
            color = TextWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = strings.tipTvCheck,
            color = TextMuted,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onRescan,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.scanNow, color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onMakeDiscoverable,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(38.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
            ) {
                Icon(Icons.Default.BroadcastOnPersonal, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.makeVisible, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Expandable Pairing Guide Card
 */
@Composable
private fun ScanningHelpGuideCard(
    strings: AppStrings,
    isDiscoverable: Boolean,
    onMakeDiscoverable: () -> Unit,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CyberSurfaceElevated)
            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.HelpOutline, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.troubleFindingTv,
                color = TextWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(strings.troubleTip1, color = TextMuted, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(strings.troubleTip2, color = TextMuted, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(strings.troubleTip3, color = TextMuted, fontSize = 11.sp)

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onMakeDiscoverable,
            colors = ButtonDefaults.buttonColors(containerColor = if (isDiscoverable) NeonCyan else accentColor),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            Text(
                text = if (isDiscoverable) strings.visibleToTvActive else strings.makeVisible,
                color = Color.Black,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Wi-Fi Smart TV & Direct Network Controls Card
 */
@Composable
private fun WifiDirectIpCard(
    isWifiEnabled: Boolean,
    isScanningWifi: Boolean,
    isPhoneConnectedToWifi: Boolean = true,
    onToggleWifi: () -> Unit,
    onScanSubnet: () -> Unit,
    onTestPing: suspend (String, Int) -> Result<Int>,
    onConnectIp: (String, Int) -> Unit,
    strings: AppStrings,
    accentColor: Color
) {
    val coroutineScope = rememberCoroutineScope()
    var ipInput by remember { mutableStateOf("192.168.1.100") }
    var portInput by remember { mutableStateOf("5555") }
    var isTestingPing by remember { mutableStateOf(false) }
    var pingResultMsg by remember { mutableStateOf<String?>(null) }
    var pingSuccess by remember { mutableStateOf<Boolean?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CyberSurfaceElevated)
            .border(
                width = 1.dp,
                color = if (isWifiEnabled && isPhoneConnectedToWifi) NeonEmerald.copy(alpha = 0.5f) else CyberSurfaceBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(14.dp)
    ) {
        // 1. Wi-Fi Mode On/Off Toggle Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isWifiEnabled && isPhoneConnectedToWifi) NeonEmerald.copy(alpha = 0.2f) else CyberSurfaceBorder.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isWifiEnabled && isPhoneConnectedToWifi) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = if (isWifiEnabled && isPhoneConnectedToWifi) NeonEmerald else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.wifiModeTitle,
                        color = TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (!isWifiEnabled) strings.wifiModeDisabledLabel
                               else if (isPhoneConnectedToWifi) strings.wifiModeEnabledLabel
                               else strings.phoneNotConnectedToWifiTitle,
                        color = if (isWifiEnabled && isPhoneConnectedToWifi) NeonEmerald else NeonAmber,
                        fontSize = 10.sp
                    )
                }
            }

            Switch(
                checked = isWifiEnabled,
                onCheckedChange = { onToggleWifi() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = NeonEmerald,
                    uncheckedThumbColor = TextMuted,
                    uncheckedTrackColor = CyberSurface
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!isWifiEnabled) {
            Text(
                text = strings.toggleWifiPrompt,
                color = TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        } else {
            // Wi-Fi is Enabled
            if (!isPhoneConnectedToWifi) {
                // Phone is not connected to a local Wi-Fi network warning
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(NeonAmber.copy(alpha = 0.18f))
                        .border(1.dp, NeonAmber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(text = strings.phoneNotConnectedToWifiTitle, color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(text = strings.phoneNotConnectedToWifiDesc, color = TextMuted, fontSize = 9.sp, lineHeight = 13.sp)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Subnet Scanner Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyberSurface)
                    .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(10.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.scanSubnetNow,
                        color = TextWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isScanningWifi) strings.scanningSubnet else strings.wifiModeSubtitle,
                        color = if (isScanningWifi) NeonCyan else TextMuted,
                        fontSize = 9.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onScanSubnet,
                    enabled = !isScanningWifi,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    if (isScanningWifi) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.scanNow, color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Manual IP and Port Inputs
            Text(
                text = strings.connectByLocalIp,
                color = TextWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = ipInput,
                    onValueChange = {
                        ipInput = it
                        pingResultMsg = null
                    },
                    modifier = Modifier.weight(1.8f),
                    label = { Text(strings.tvIpLabel, fontSize = 9.sp) },
                    placeholder = { Text("192.168.1.xxx", color = TextMuted, fontSize = 10.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonEmerald,
                        unfocusedBorderColor = CyberSurfaceBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = portInput,
                    onValueChange = { portInput = it.filter { ch -> ch.isDigit() } },
                    modifier = Modifier.weight(1.0f),
                    label = { Text(strings.tvPortLabel, fontSize = 9.sp) },
                    placeholder = { Text("5555", color = TextMuted, fontSize = 10.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonEmerald,
                        unfocusedBorderColor = CyberSurfaceBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
            }

            // Ping Result feedback (if tested)
            pingResultMsg?.let { msg ->
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (pingSuccess == true) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (pingSuccess == true) NeonEmerald else NeonCrimson,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = msg,
                        color = if (pingSuccess == true) NeonEmerald else NeonCrimson,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons: Ping Test + Connect
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val port = portInput.toIntOrNull() ?: 5555
                        isTestingPing = true
                        pingResultMsg = null
                        coroutineScope.launch {
                            val res = onTestPing(ipInput, port)
                            isTestingPing = false
                            if (res.isSuccess) {
                                pingSuccess = true
                                val ms = res.getOrDefault(10)
                                pingResultMsg = java.lang.String.format(strings.pingSuccess, ms)
                            } else {
                                pingSuccess = false
                                pingResultMsg = strings.pingFailed
                            }
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonEmerald)
                ) {
                    if (isTestingPing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = NeonEmerald, strokeWidth = 2.dp)
                    } else {
                        Text(strings.testPingButton, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        val port = portInput.toIntOrNull() ?: 5555
                        onConnectIp(ipInput, port)
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                ) {
                    Text(strings.link, color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Bluetooth Off Banner
 */
@Composable
private fun BluetoothOffBanner(strings: AppStrings, onEnable: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NeonAmber.copy(alpha = 0.2f))
            .border(1.dp, NeonAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.btDisabledBannerText, color = TextWhite, fontSize = 11.sp)
        }

        Spacer(modifier = Modifier.width(8.dp))

        Button(
            onClick = onEnable,
            colors = ButtonDefaults.buttonColors(containerColor = NeonAmber),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(30.dp)
        ) {
            Text(strings.turnOn, color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Permissions Needed Banner
 */
@Composable
private fun PermissionWarningBanner(strings: AppStrings, onGrant: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NeonCrimson.copy(alpha = 0.2f))
            .border(1.dp, NeonCrimson.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Security, contentDescription = null, tint = NeonCrimson, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.permBannerText, color = TextWhite, fontSize = 11.sp)
        }

        Spacer(modifier = Modifier.width(8.dp))

        Button(
            onClick = onGrant,
            colors = ButtonDefaults.buttonColors(containerColor = NeonCrimson),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(30.dp)
        ) {
            Text(strings.grant, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}
