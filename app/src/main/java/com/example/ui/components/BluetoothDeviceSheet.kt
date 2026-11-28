package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.bluetooth.VerificationState
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.BluetoothDeviceItem
import com.example.model.ConnectionStatus
import com.example.ui.theme.CyberBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothDeviceSheet(
    connectionStatus: ConnectionStatus,
    connectedDevice: BluetoothDeviceItem?,
    pairedDevices: List<BluetoothDeviceItem>,
    discoveredDevices: List<BluetoothDeviceItem>,
    connectingDeviceAddress: String? = null,
    verificationState: VerificationState = VerificationState.Idle,
    isDiscoverable: Boolean,
    isBluetoothEnabled: Boolean,
    hasPermissions: Boolean,
    isWifiEnabled: Boolean = true,
    isScanningWifi: Boolean = false,
    isPhoneConnectedToWifi: Boolean = true,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onMakeDiscoverable: () -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onConnect: (BluetoothDeviceItem) -> Unit,
    onCancelConnecting: () -> Unit = {},
    onDisconnect: () -> Unit,
    onSetTvIp: (String) -> Unit = {},
    onSetTvIpPort: (String, Int) -> Unit = { ip, _ -> onSetTvIp(ip) },
    onToggleWifiEnabled: () -> Unit = {},
    onScanWifiSubnet: () -> Unit = {},
    onTestWifiPing: suspend (String, Int) -> Result<Int> = { _, _ -> Result.success(12) },
    onDismiss: () -> Unit,
    strings: AppStrings = AppStrings.get(AppLanguage.HEBREW)
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CyberBackground,
        dragHandle = null,
        modifier = Modifier.fillMaxHeight(0.95f)
    ) {
        TvScanningScreen(
            connectionStatus = connectionStatus,
            connectedDevice = connectedDevice,
            pairedDevices = pairedDevices,
            discoveredDevices = discoveredDevices,
            connectingDeviceAddress = connectingDeviceAddress,
            verificationState = verificationState,
            isDiscoverable = isDiscoverable,
            isBluetoothEnabled = isBluetoothEnabled,
            hasPermissions = hasPermissions,
            isWifiEnabled = isWifiEnabled,
            isScanningWifi = isScanningWifi,
            isPhoneConnectedToWifi = isPhoneConnectedToWifi,
            strings = strings,
            onStartScan = onStartScan,
            onStopScan = onStopScan,
            onMakeDiscoverable = onMakeDiscoverable,
            onRequestPermissions = onRequestPermissions,
            onEnableBluetooth = onEnableBluetooth,
            onConnect = onConnect,
            onCancelConnecting = onCancelConnecting,
            onDisconnect = onDisconnect,
            onSetTvIp = onSetTvIp,
            onSetTvIpPort = onSetTvIpPort,
            onToggleWifiEnabled = onToggleWifiEnabled,
            onScanWifiSubnet = onScanWifiSubnet,
            onTestWifiPing = onTestWifiPing,
            onDismiss = onDismiss
        )
    }
}
