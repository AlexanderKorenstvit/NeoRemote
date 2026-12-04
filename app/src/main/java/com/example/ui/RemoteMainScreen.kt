package com.example.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BroadcastOnPersonal
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.ConnectionStatus
import com.example.model.RemoteCommand
import com.example.model.RemoteTab
import com.example.model.ThemeMode
import com.example.ui.components.BluetoothDeviceSheet
import com.example.ui.components.DPadController
import com.example.ui.components.GuidedOnboardingCard
import com.example.ui.components.HelpAndExplanationDialog
import com.example.ui.components.MediaPlaybackControls
import com.example.ui.components.NumpadGrid
import com.example.ui.components.QuickAppGrid
import com.example.ui.components.RemoteSettingsView
import com.example.ui.components.TrackpadSurface
import com.example.ui.components.TvConnectionVerificationDialog
import com.example.ui.components.TvKeyboardDialog
import com.example.ui.components.UserActionToast
import com.example.ui.components.VirtualTvHud
import com.example.ui.components.VolumeChannelRocker
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lightbulb
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceBorder
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RemoteChassis
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.rgbAmbientGlow
import com.example.viewmodel.RemoteViewModel

@Composable
fun RemoteMainScreen(
    viewModel: RemoteViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val strings = remember(currentLanguage) { AppStrings.get(currentLanguage) }

    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val connectedDevice by viewModel.connectedDevice.collectAsState()
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()
    val latencyMs by viewModel.latencyMs.collectAsState()
    val tvSimulationState by viewModel.tvSimulationState.collectAsState()
    val commandHistory by viewModel.commandHistory.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()
    val isDiscoverable by viewModel.isDiscoverable.collectAsState()

    val currentTab by viewModel.currentTab.collectAsState()
    val isDeviceSheetVisible by viewModel.isDeviceSheetVisible.collectAsState()
    val isVerificationDialogVisible by viewModel.isVerificationDialogVisible.collectAsState()
    val isKeyboardDialogVisible by viewModel.isKeyboardDialogVisible.collectAsState()
    val isTvHudVisible by viewModel.isTvHudVisible.collectAsState()
    val accentColorIndex by viewModel.accentColorIndex.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val pointerSensitivity by viewModel.pointerSensitivity.collectAsState()
    val activeProtocol by viewModel.activeProtocol.collectAsState()
    val verificationState by viewModel.verificationState.collectAsState()

    val isHelpDialogVisible by viewModel.isHelpDialogVisible.collectAsState()
    val isOnboardingCardDismissed by viewModel.isOnboardingCardDismissed.collectAsState()
    val lastSentCommand by viewModel.lastSentCommand.collectAsState()
    val connectingDeviceAddress by viewModel.connectingDeviceAddress.collectAsState()
    val isWifiEnabled by viewModel.isWifiEnabled.collectAsState()
    val isScanningWifi by viewModel.isScanningWifi.collectAsState()

    var isSourceMenuOpen by remember { mutableStateOf(false) }

    // Bluetooth Permissions Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionsResult()
        viewModel.refreshPairedDevices()
    }

    fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionLauncher.launch(
                arrayOf(
                    android.Manifest.permission.BLUETOOTH_SCAN,
                    android.Manifest.permission.BLUETOOTH_CONNECT,
                    android.Manifest.permission.BLUETOOTH_ADVERTISE
                )
            )
        } else {
            permissionLauncher.launch(
                arrayOf(
                    android.Manifest.permission.BLUETOOTH,
                    android.Manifest.permission.BLUETOOTH_ADMIN,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    // Discoverable Mode Launcher
    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPairedDevices()
    }

    fun launchDiscoverable() {
        if (!viewModel.hasPermissions()) {
            requestPermissions()
            return
        }
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
        }
        discoverableLauncher.launch(intent)
    }

    // Enable Bluetooth Launcher
    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPairedDevices()
    }

    fun launchEnableBt() {
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
        enableBtLauncher.launch(intent)
    }

    fun toggleLanguage() {
        val nextLanguage = when (currentLanguage) {
            AppLanguage.HEBREW -> AppLanguage.RUSSIAN
            AppLanguage.RUSSIAN -> AppLanguage.ENGLISH
            AppLanguage.ENGLISH -> AppLanguage.HEBREW
        }
        viewModel.setLanguage(nextLanguage)
    }

    // Adaptive Layout: BoxWithConstraints inspects available width and orientation
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
    ) {
        val isWideScreen = maxWidth >= 600.dp || maxWidth > maxHeight

        if (isWideScreen) {
            // Tablet / Landscape Adaptive Layout with NavigationRail
            Row(modifier = Modifier.fillMaxSize()) {
                RemoteNavRail(
                    currentTab = currentTab,
                    onTabSelect = { viewModel.selectTab(it) },
                    currentLanguage = currentLanguage,
                    onToggleLanguage = { toggleLanguage() },
                    strings = strings,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                )

                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    containerColor = CyberBackground,
                    topBar = {
                        RemoteHeader(
                            strings = strings,
                            currentLanguage = currentLanguage,
                            onToggleLanguage = { toggleLanguage() },
                            connectionStatus = connectionStatus,
                            connectedDeviceName = connectedDevice?.name,
                            isDiscoverable = isDiscoverable,
                            isSourceMenuOpen = isSourceMenuOpen,
                            onToggleSourceMenu = { isSourceMenuOpen = it },
                            onSelectSource = { sourceCmd ->
                                isSourceMenuOpen = false
                                viewModel.sendCommand(sourceCmd)
                            },
                            onPowerClick = { viewModel.sendCommand(RemoteCommand.Power) },
                            onBluetoothClick = { viewModel.setDeviceSheetVisible(true) },
                            onKeyboardClick = { viewModel.setKeyboardDialogVisible(true) },
                            onHelpClick = { viewModel.setHelpDialogVisible(true) },
                            modifier = Modifier.statusBarsPadding()
                        )
                    }
                ) { innerPadding ->
                    RemoteMainContent(
                        innerPadding = innerPadding,
                        strings = strings,
                        currentTab = currentTab,
                        viewModel = viewModel,
                        tvSimulationState = tvSimulationState,
                        connectedDevice = connectedDevice,
                        connectionStatus = connectionStatus,
                        latencyMs = latencyMs,
                        isTvHudVisible = isTvHudVisible,
                        pointerSensitivity = pointerSensitivity,
                        hapticEnabled = hapticEnabled,
                        accentColorIndex = accentColorIndex,
                        themeMode = themeMode,
                        activeProtocol = activeProtocol,
                        commandHistory = commandHistory,
                        currentLanguage = currentLanguage,
                        isDiscoverable = isDiscoverable,
                        isOnboardingCardDismissed = isOnboardingCardDismissed,
                        lastSentCommand = lastSentCommand,
                        isWifiEnabled = isWifiEnabled,
                        onToggleWifi = { viewModel.toggleWifiEnabled() },
                        onMakeDiscoverable = { launchDiscoverable() }
                    )
                }
            }
        } else {
            // Portrait / Handheld Adaptive Layout with Responsive Bottom Navigation
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = CyberBackground,
                topBar = {
                    RemoteHeader(
                        strings = strings,
                        currentLanguage = currentLanguage,
                        onToggleLanguage = { toggleLanguage() },
                        connectionStatus = connectionStatus,
                        connectedDeviceName = connectedDevice?.name,
                        isDiscoverable = isDiscoverable,
                        isSourceMenuOpen = isSourceMenuOpen,
                        onToggleSourceMenu = { isSourceMenuOpen = it },
                        onSelectSource = { sourceCmd ->
                            isSourceMenuOpen = false
                            viewModel.sendCommand(sourceCmd)
                        },
                        onPowerClick = { viewModel.sendCommand(RemoteCommand.Power) },
                        onBluetoothClick = { viewModel.setDeviceSheetVisible(true) },
                        onKeyboardClick = { viewModel.setKeyboardDialogVisible(true) },
                        onHelpClick = { viewModel.setHelpDialogVisible(true) },
                        modifier = Modifier.statusBarsPadding()
                    )
                },
                bottomBar = {
                    RemoteBottomNav(
                        currentTab = currentTab,
                        onTabSelect = { viewModel.selectTab(it) },
                        strings = strings,
                        modifier = Modifier.navigationBarsPadding()
                    )
                }
            ) { innerPadding ->
                RemoteMainContent(
                    innerPadding = innerPadding,
                    strings = strings,
                    currentTab = currentTab,
                    viewModel = viewModel,
                    tvSimulationState = tvSimulationState,
                    connectedDevice = connectedDevice,
                    connectionStatus = connectionStatus,
                    latencyMs = latencyMs,
                    isTvHudVisible = isTvHudVisible,
                    pointerSensitivity = pointerSensitivity,
                    hapticEnabled = hapticEnabled,
                    accentColorIndex = accentColorIndex,
                    themeMode = themeMode,
                    activeProtocol = activeProtocol,
                    commandHistory = commandHistory,
                    currentLanguage = currentLanguage,
                    isDiscoverable = isDiscoverable,
                    isOnboardingCardDismissed = isOnboardingCardDismissed,
                    lastSentCommand = lastSentCommand,
                    isWifiEnabled = isWifiEnabled,
                    onToggleWifi = { viewModel.toggleWifiEnabled() },
                    onMakeDiscoverable = { launchDiscoverable() }
                )
            }
        }
    }

    // Help & Explanation Guide Dialog
    if (isHelpDialogVisible) {
        HelpAndExplanationDialog(
            strings = strings,
            onDismiss = { viewModel.setHelpDialogVisible(false) }
        )
    }

    // Bluetooth Connection & Scanning Screen
    if (isDeviceSheetVisible) {
        BluetoothDeviceSheet(
            connectionStatus = connectionStatus,
            connectedDevice = connectedDevice,
            pairedDevices = pairedDevices,
            discoveredDevices = discoveredDevices,
            connectingDeviceAddress = connectingDeviceAddress,
            verificationState = verificationState,
            isDiscoverable = isDiscoverable,
            isBluetoothEnabled = viewModel.isBluetoothEnabled(),
            hasPermissions = viewModel.hasPermissions(),
            isWifiEnabled = isWifiEnabled,
            isScanningWifi = isScanningWifi,
            isPhoneConnectedToWifi = viewModel.isPhoneConnectedToWifi(),
            strings = strings,
            onStartScan = {
                if (!viewModel.hasPermissions()) {
                    requestPermissions()
                } else if (!viewModel.isBluetoothEnabled()) {
                    launchEnableBt()
                } else {
                    viewModel.startBluetoothScan()
                }
            },
            onStopScan = { viewModel.stopBluetoothScan() },
            onMakeDiscoverable = { launchDiscoverable() },
            onRequestPermissions = { requestPermissions() },
            onEnableBluetooth = { launchEnableBt() },
            onConnect = { viewModel.connectDevice(it) },
            onCancelConnecting = { viewModel.cancelConnecting() },
            onDisconnect = { viewModel.disconnect() },
            onSetTvIp = { viewModel.setTvIpAddress(it) },
            onSetTvIpPort = { ip, port -> viewModel.setTvIpAddress(ip, port) },
            onToggleWifiEnabled = { viewModel.toggleWifiEnabled() },
            onScanWifiSubnet = { viewModel.startWifiSubnetScan() },
            onTestWifiPing = { ip, port -> viewModel.testWifiConnection(ip, port) },
            onDismiss = { viewModel.dismissDeviceSheet() }
        )
    }

    // TV Keyboard Dialog
    if (isKeyboardDialogVisible) {
        TvKeyboardDialog(
            strings = strings,
            onDismiss = { viewModel.setKeyboardDialogVisible(false) },
            onSendText = { viewModel.sendText(it) }
        )
    }

    // TV Connection Verification Prompt
    if (isVerificationDialogVisible) {
        TvConnectionVerificationDialog(
            connectedDevice = connectedDevice,
            activeProtocol = activeProtocol,
            verificationState = verificationState,
            strings = strings,
            onTestPing = { viewModel.sendVerificationPing(it) },
            onConfirmWorking = { viewModel.confirmUserVerifiedConnection() },
            onSetTvIp = { viewModel.setTvIpAddress(it) },
            onDismiss = { viewModel.setVerificationDialogVisible(false) }
        )
    }
}

@Composable
private fun RemoteMainContent(
    innerPadding: androidx.compose.foundation.layout.PaddingValues,
    strings: AppStrings,
    currentTab: RemoteTab,
    viewModel: RemoteViewModel,
    tvSimulationState: com.example.model.TvScreenSimulationState,
    connectedDevice: com.example.model.BluetoothDeviceItem?,
    connectionStatus: ConnectionStatus,
    latencyMs: Int,
    isTvHudVisible: Boolean,
    pointerSensitivity: Float,
    hapticEnabled: Boolean,
    accentColorIndex: Int,
    themeMode: ThemeMode,
    activeProtocol: com.example.bluetooth.ActiveProtocol,
    commandHistory: List<String>,
    currentLanguage: AppLanguage,
    isDiscoverable: Boolean,
    isOnboardingCardDismissed: Boolean,
    lastSentCommand: String?,
    isWifiEnabled: Boolean = true,
    onToggleWifi: () -> Unit = {},
    onMakeDiscoverable: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        CyberBackground,
                        RemoteChassis,
                        CyberBackground
                    )
                )
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Live TV HUD (Compact by default, expandable on tap)
        VirtualTvHud(
            state = tvSimulationState,
            connectedDevice = connectedDevice,
            connectionStatus = connectionStatus,
            latencyMs = latencyMs,
            isExpanded = isTvHudVisible,
            strings = strings,
            onToggleExpand = { viewModel.toggleTvHud() },
            onOpenVerification = { viewModel.setVerificationDialogVisible(true) }
        )

        // Compact Onboarding Bar (when not connected and not dismissed)
        if (connectedDevice == null && !isOnboardingCardDismissed) {
            GuidedOnboardingCard(
                strings = strings,
                isDiscoverable = isDiscoverable,
                connectionStatus = connectionStatus,
                onMakeDiscoverable = onMakeDiscoverable,
                onOpenPairSheet = { viewModel.setDeviceSheetVisible(true) },
                onTestPing = { viewModel.sendCommand(RemoteCommand.VolumeUp) },
                onDismiss = { viewModel.dismissOnboardingCard() }
            )
        }

        // Single-Page Viewport Area with generous vertical space for all tabs
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    val isRtl = strings.isHe
                    val isForward = if (isRtl) targetState.ordinal < initialState.ordinal else targetState.ordinal > initialState.ordinal
                    val slideDistance = if (isForward) 320 else -320
                    (slideInHorizontally(animationSpec = tween(280, easing = FastOutSlowInEasing)) { slideDistance } +
                     fadeIn(animationSpec = tween(220)) +
                     scaleIn(initialScale = 0.95f, animationSpec = tween(220)))
                    .togetherWith(
                        slideOutHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing)) { -slideDistance / 2 } +
                        fadeOut(animationSpec = tween(180)) +
                        scaleOut(targetScale = 0.95f, animationSpec = tween(180))
                    )
                },
                label = "tab_smooth_transition"
            ) { tab ->
                when (tab) {
                    RemoteTab.NAVIGATION -> {
                        DPadController(
                            strings = strings,
                            volumeLevel = tvSimulationState.volumeLevel,
                            isMuted = tvSimulationState.isMuted,
                            channelNumber = tvSimulationState.channelNumber,
                            onCommand = { viewModel.sendCommand(it) }
                        )
                    }

                    RemoteTab.TRACKPAD -> {
                        TrackpadSurface(
                            strings = strings,
                            sensitivity = pointerSensitivity,
                            onSensitivityChange = { viewModel.setPointerSensitivity(it) },
                            onMouseMove = { dx, dy -> viewModel.sendMouseMove(dx, dy) },
                            onMouseClick = { isLeft -> viewModel.sendMouseClick(isLeft) },
                            onMouseScroll = { dy -> viewModel.sendMouseScroll(dy) }
                        )
                    }

                    RemoteTab.MEDIA -> {
                        MediaPlaybackControls(
                            strings = strings,
                            volumeLevel = tvSimulationState.volumeLevel,
                            isMuted = tvSimulationState.isMuted,
                            onCommand = { viewModel.sendCommand(it) }
                        )
                    }

                    RemoteTab.NUMPAD -> {
                        NumpadGrid(
                            strings = strings,
                            onCommand = { viewModel.sendCommand(it) }
                        )
                    }

                    RemoteTab.APPS -> {
                        QuickAppGrid(
                            strings = strings,
                            onCommand = { viewModel.sendCommand(it) }
                        )
                    }

                    RemoteTab.SETTINGS -> {
                        RemoteSettingsView(
                            strings = strings,
                            currentLanguage = currentLanguage,
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            hapticEnabled = hapticEnabled,
                            onToggleHaptic = { viewModel.toggleHaptic() },
                            accentColorIndex = accentColorIndex,
                            onSelectAccent = { viewModel.setAccentColorIndex(it) },
                            themeMode = themeMode,
                            onSelectThemeMode = { viewModel.setThemeMode(it) },
                            activeProtocol = activeProtocol,
                            onOpenVerification = { viewModel.setVerificationDialogVisible(true) },
                            onResetConnection = { viewModel.resetConnection() },
                            commandHistory = commandHistory,
                            isWifiEnabled = isWifiEnabled,
                            onToggleWifi = onToggleWifi
                        )
                    }
                }
            }

            // Floating Realtime Action Confirmation Toast Overlay (does not push layout down)
            UserActionToast(
                lastActionText = if (lastSentCommand != null) "${strings.actionSent}$lastSentCommand" else null,
                connectionStatus = connectionStatus,
                strings = strings,
                onOpenPairSheet = { viewModel.setDeviceSheetVisible(true) },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun RemoteHeader(
    strings: AppStrings,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    connectionStatus: ConnectionStatus,
    connectedDeviceName: String?,
    isDiscoverable: Boolean,
    isSourceMenuOpen: Boolean,
    onToggleSourceMenu: (Boolean) -> Unit,
    onSelectSource: (RemoteCommand) -> Unit,
    onPowerClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onKeyboardClick: () -> Unit,
    onHelpClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Power Button with glowing ruby rim
        Box(
            modifier = Modifier
                .size(40.dp)
                .shadow(8.dp, CircleShape, ambientColor = NeonCrimson, spotColor = NeonCrimson)
                .clip(CircleShape)
                .background(NeonCrimson.copy(alpha = 0.2f))
                .rgbAmbientGlow(CircleShape, 1.5.dp)
                .clickable { onPowerClick() }
                .testTag("btn_power"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PowerSettingsNew,
                contentDescription = strings.powerTooltip,
                tint = NeonCrimson,
                modifier = Modifier.size(20.dp)
            )
        }

        // Bluetooth Screen Status Pill (Click opens sheet)
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(horizontal = 6.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(CyberSurfaceElevated)
                .border(
                    width = 1.dp,
                    color = if (isDiscoverable) NeonCyan else CyberSurfaceBorder,
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable { onBluetoothClick() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("btn_bt_status"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when {
                    isDiscoverable -> Icons.Default.BroadcastOnPersonal
                    connectionStatus == ConnectionStatus.CONNECTED -> Icons.Default.BluetoothConnected
                    else -> Icons.Default.Bluetooth
                },
                contentDescription = strings.bluetoothPrefix,
                tint = when {
                    isDiscoverable -> NeonCyan
                    connectionStatus == ConnectionStatus.CONNECTED -> NeonEmerald
                    connectionStatus == ConnectionStatus.SCANNING -> NeonAmber
                    else -> TextMuted
                },
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = when {
                    isDiscoverable -> strings.visibleToTv
                    connectedDeviceName != null -> connectedDeviceName
                    else -> strings.pairScreen
                },
                color = TextWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Right Action Group: Language Switcher, Source Picker & Keyboard
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Quick 1-tap Language Switcher Badge ("🇮🇱 עב" / "🇺🇸 EN")
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyberSurfaceElevated)
                    .border(1.dp, CyberSurfaceBorder, RoundedCornerShape(10.dp))
                    .clickable { onToggleLanguage() }
                    .padding(horizontal = 7.dp, vertical = 5.dp)
                    .testTag("btn_quick_language_switch"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when (currentLanguage) {
                        AppLanguage.HEBREW -> "🇮🇱 עב"
                        AppLanguage.RUSSIAN -> "🇷🇺 РУ"
                        AppLanguage.ENGLISH -> "🇺🇸 EN"
                    },
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }

            // Source Menu
            Box {
                IconButton(
                    onClick = { onToggleSourceMenu(true) },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("btn_source_picker")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = strings.inputSource,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }

                DropdownMenu(
                    expanded = isSourceMenuOpen,
                    onDismissRequest = { onToggleSourceMenu(false) },
                    modifier = Modifier.background(CyberSurface)
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.hdmi1Current, color = TextWhite) },
                        onClick = { onSelectSource(RemoteCommand.Hdmi1) }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.hdmi2, color = TextWhite) },
                        onClick = { onSelectSource(RemoteCommand.Hdmi2) }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.cycleNextSource, color = accentColor) },
                        onClick = { onSelectSource(RemoteCommand.Source) }
                    )
                }
            }

            // Keyboard Dialog Opener
            IconButton(
                onClick = onKeyboardClick,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("btn_open_keyboard")
            ) {
                Icon(
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = strings.openTvKeyboard,
                    tint = TextWhite,
                    modifier = Modifier.size(19.dp)
                )
            }

            // Interactive Help & Guide Button
            IconButton(
                onClick = onHelpClick,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("btn_open_help_guide")
            ) {
                Icon(
                    imageVector = Icons.Default.HelpOutline,
                    contentDescription = strings.openHelpGuide,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun RemoteBottomNav(
    currentTab: RemoteTab,
    onTabSelect: (RemoteTab) -> Unit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val accentColor = MaterialTheme.colorScheme.primary

    val items = listOf(
        RemoteTab.NAVIGATION to (Icons.Default.Tune to strings.tabNav),
        RemoteTab.TRACKPAD to (Icons.Default.Mouse to strings.tabMouse),
        RemoteTab.MEDIA to (Icons.Default.PlayCircleOutline to strings.tabMedia),
        RemoteTab.NUMPAD to (Icons.Default.Dialpad to strings.tabKeypad),
        RemoteTab.APPS to (Icons.Default.Apps to strings.tabApps),
        RemoteTab.SETTINGS to (Icons.Default.Settings to strings.tabSetup)
    )

    // Floating Pill Dock Container
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = accentColor.copy(alpha = 0.35f), spotColor = accentColor.copy(alpha = 0.5f))
                .rgbAmbientGlow(RoundedCornerShape(24.dp), 1.5.dp),
            color = CyberSurfaceElevated.copy(alpha = 0.96f),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (tab, pair) ->
                    val (icon, label) = pair
                    val isSelected = currentTab == tab

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onTabSelect(tab) }
                            .padding(vertical = 3.dp, horizontal = 2.dp)
                            .testTag("tab_${tab.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) accentColor.copy(alpha = 0.22f) else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected) accentColor else TextMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = label,
                            color = if (isSelected) accentColor else TextMuted,
                            fontSize = 9.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteNavRail(
    currentTab: RemoteTab,
    onTabSelect: (RemoteTab) -> Unit,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val accentColor = MaterialTheme.colorScheme.primary

    val items = listOf(
        RemoteTab.NAVIGATION to (Icons.Default.Tune to strings.tabNav),
        RemoteTab.TRACKPAD to (Icons.Default.Mouse to strings.tabMouse),
        RemoteTab.MEDIA to (Icons.Default.PlayCircleOutline to strings.tabMedia),
        RemoteTab.NUMPAD to (Icons.Default.Dialpad to strings.tabKeypad),
        RemoteTab.APPS to (Icons.Default.Apps to strings.tabApps),
        RemoteTab.SETTINGS to (Icons.Default.Settings to strings.tabSetup)
    )

    // Floating Capsule Side Rail
    Box(
        modifier = modifier
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
            .fillMaxHeight(),
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            modifier = Modifier
                .width(82.dp)
                .fillMaxHeight()
                .shadow(16.dp, RoundedCornerShape(26.dp), ambientColor = accentColor.copy(alpha = 0.3f), spotColor = accentColor.copy(alpha = 0.5f))
                .rgbAmbientGlow(RoundedCornerShape(26.dp), 1.5.dp),
            color = CyberSurfaceElevated.copy(alpha = 0.95f),
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top: App Icon / Language Quick Toggle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CyberSurface)
                            .border(1.dp, CyberSurfaceBorder, CircleShape)
                            .clickable { onToggleLanguage() }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (currentLanguage) {
                                AppLanguage.HEBREW -> "🇮🇱 עב"
                                AppLanguage.RUSSIAN -> "🇷🇺 РУ"
                                AppLanguage.ENGLISH -> "🇺🇸 EN"
                            },
                            color = accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Middle: Tab items
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items.forEach { (tab, pair) ->
                        val (icon, label) = pair
                        val isSelected = currentTab == tab

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onTabSelect(tab) }
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                .testTag("rail_tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) accentColor.copy(alpha = 0.22f) else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isSelected) accentColor else TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = label,
                                color = if (isSelected) accentColor else TextMuted,
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Bottom Spacer
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
