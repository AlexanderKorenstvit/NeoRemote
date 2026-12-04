package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.bluetooth.ActiveProtocol
import com.example.bluetooth.BluetoothRemoteManager
import com.example.bluetooth.VerificationState
import com.example.model.BluetoothDeviceItem
import com.example.model.ConnectionStatus
import com.example.model.RemoteCommand
import com.example.model.RemoteTab
import com.example.model.TvScreenSimulationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import android.content.Context
import com.example.localization.AppLanguage
import com.example.model.ThemeMode

class RemoteViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("neoremote_settings", Context.MODE_PRIVATE)

    private val _currentLanguage = MutableStateFlow(
        AppLanguage.fromCode(
            try {
                prefs.getString("pref_language", AppLanguage.HEBREW.code)
            } catch (_: Exception) {
                AppLanguage.HEBREW.code
            }
        )
    )
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        _currentLanguage.value = language
        try {
            prefs.edit().putString("pref_language", language.code).apply()
        } catch (_: Exception) {}
        bluetoothManager.triggerHaptic(BluetoothRemoteManager.VibrationType.LIGHT)
    }

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromCode(
            try {
                prefs.getString("pref_theme_mode", ThemeMode.SYSTEM.code)
            } catch (_: Exception) {
                ThemeMode.SYSTEM.code
            }
        )
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        try {
            prefs.edit().putString("pref_theme_mode", mode.code).apply()
        } catch (_: Exception) {}
        bluetoothManager.triggerHaptic(BluetoothRemoteManager.VibrationType.LIGHT)
    }

    val bluetoothManager = BluetoothRemoteManager(application.applicationContext)

    val connectionStatus: StateFlow<ConnectionStatus> = bluetoothManager.connectionStatus
    val activeProtocol: StateFlow<ActiveProtocol> = bluetoothManager.activeProtocol
    val verificationState: StateFlow<VerificationState> = bluetoothManager.verificationState
    val connectedDevice: StateFlow<BluetoothDeviceItem?> = bluetoothManager.connectedDevice
    val pairedDevices: StateFlow<List<BluetoothDeviceItem>> = bluetoothManager.pairedDevices
    val discoveredDevices: StateFlow<List<BluetoothDeviceItem>> = bluetoothManager.discoveredDevices
    val lastSentCommand: StateFlow<String?> = bluetoothManager.lastSentCommand
    val latencyMs: StateFlow<Int> = bluetoothManager.latencyMs
    val tvSimulationState: StateFlow<TvScreenSimulationState> = bluetoothManager.tvSimulationState
    val commandHistory: StateFlow<List<String>> = bluetoothManager.commandHistory
    val hapticEnabled: StateFlow<Boolean> = bluetoothManager.hapticEnabled
    val isDiscoverable: StateFlow<Boolean> = bluetoothManager.isDiscoverable
    val isBleAdvertising: StateFlow<Boolean> = bluetoothManager.isBleAdvertising

    // Wi-Fi Smart TV & Direct Network Controls
    val isWifiEnabled: StateFlow<Boolean> = bluetoothManager.wifiTvManager.isWifiEnabled
    val isScanningWifi: StateFlow<Boolean> = bluetoothManager.wifiTvManager.isScanningWifi
    val savedTvIp: StateFlow<String> = bluetoothManager.wifiTvManager.savedTvIp
    val savedTvPort: StateFlow<Int> = bluetoothManager.wifiTvManager.savedTvPort

    private val _currentTab = MutableStateFlow(RemoteTab.NAVIGATION)
    val currentTab: StateFlow<RemoteTab> = _currentTab.asStateFlow()

    private val _isDeviceSheetVisible = MutableStateFlow(false)
    val isDeviceSheetVisible: StateFlow<Boolean> = _isDeviceSheetVisible.asStateFlow()

    private val _isVerificationDialogVisible = MutableStateFlow(false)
    val isVerificationDialogVisible: StateFlow<Boolean> = _isVerificationDialogVisible.asStateFlow()

    private val _isKeyboardDialogVisible = MutableStateFlow(false)
    val isKeyboardDialogVisible: StateFlow<Boolean> = _isKeyboardDialogVisible.asStateFlow()

    private val _isHelpDialogVisible = MutableStateFlow(false)
    val isHelpDialogVisible: StateFlow<Boolean> = _isHelpDialogVisible.asStateFlow()

    private val _isOnboardingCardDismissed = MutableStateFlow(false)
    val isOnboardingCardDismissed: StateFlow<Boolean> = _isOnboardingCardDismissed.asStateFlow()

    private val _isTvHudVisible = MutableStateFlow(false)
    val isTvHudVisible: StateFlow<Boolean> = _isTvHudVisible.asStateFlow()

    fun setHelpDialogVisible(visible: Boolean) {
        _isHelpDialogVisible.value = visible
        if (visible) {
            bluetoothManager.triggerHaptic(BluetoothRemoteManager.VibrationType.LIGHT)
        }
    }

    fun dismissOnboardingCard() {
        _isOnboardingCardDismissed.value = true
        bluetoothManager.triggerHaptic(BluetoothRemoteManager.VibrationType.LIGHT)
    }

    fun resetOnboardingCard() {
        _isOnboardingCardDismissed.value = false
    }

    private val _accentColorIndex = MutableStateFlow(0) // 0: Cyan, 1: Amber, 2: Emerald, 3: Violet
    val accentColorIndex: StateFlow<Int> = _accentColorIndex.asStateFlow()

    private val _pointerSensitivity = MutableStateFlow(1.5f)
    val pointerSensitivity: StateFlow<Float> = _pointerSensitivity.asStateFlow()

    fun selectTab(tab: RemoteTab) {
        _currentTab.value = tab
        bluetoothManager.triggerHaptic(BluetoothRemoteManager.VibrationType.LIGHT)
    }

    fun setDeviceSheetVisible(visible: Boolean) {
        _isDeviceSheetVisible.value = visible
        if (visible) {
            bluetoothManager.loadPairedDevices()
            bluetoothManager.startDiscovery()
        } else {
            bluetoothManager.stopDiscovery()
            _connectingDeviceAddress.value = null
        }
    }

    fun setVerificationDialogVisible(visible: Boolean) {
        _isVerificationDialogVisible.value = visible
    }

    fun setKeyboardDialogVisible(visible: Boolean) {
        _isKeyboardDialogVisible.value = visible
    }

    fun toggleTvHud() {
        _isTvHudVisible.value = !_isTvHudVisible.value
        bluetoothManager.triggerHaptic(BluetoothRemoteManager.VibrationType.LIGHT)
    }

    fun setAccentColorIndex(index: Int) {
        _accentColorIndex.value = index
    }

    fun setPointerSensitivity(sens: Float) {
        _pointerSensitivity.value = sens
    }

    fun toggleHaptic() {
        bluetoothManager.setHapticEnabled(!hapticEnabled.value)
    }

    fun sendCommand(command: RemoteCommand) {
        bluetoothManager.sendCommand(command)
    }

    fun sendVerificationPing(testCommand: RemoteCommand = RemoteCommand.VolumeUp) {
        bluetoothManager.sendVerificationPing(testCommand)
    }

    fun confirmUserVerifiedConnection() {
        bluetoothManager.confirmUserVerifiedConnection()
        _isVerificationDialogVisible.value = false
    }

    fun setWifiEnabled(enabled: Boolean) {
        bluetoothManager.wifiTvManager.setWifiEnabled(enabled)
        bluetoothManager.triggerHaptic(BluetoothRemoteManager.VibrationType.LIGHT)
    }

    fun toggleWifiEnabled() {
        setWifiEnabled(!isWifiEnabled.value)
    }

    fun startWifiSubnetScan() {
        if (isWifiEnabled.value) {
            bluetoothManager.wifiTvManager.startWifiSubnetScan()
        }
    }

    suspend fun testWifiConnection(ip: String, port: Int = 5555): Result<Int> {
        return bluetoothManager.wifiTvManager.testConnection(ip, port)
    }

    fun setTvIpAddress(ip: String, port: Int = 5555) {
        bluetoothManager.setTvIpAddress(ip, port)
    }

    fun sendText(text: String) {
        if (text.isNotBlank()) {
            bluetoothManager.sendCommand(RemoteCommand.SendText(text))
        }
    }

    fun sendMouseMove(dx: Float, dy: Float) {
        val sens = _pointerSensitivity.value
        bluetoothManager.sendCommand(RemoteCommand.MouseMove(dx * sens, dy * sens))
    }

    fun sendMouseClick(isLeft: Boolean) {
        bluetoothManager.sendCommand(RemoteCommand.MouseClick(isLeft))
    }

    fun sendMouseScroll(dy: Float) {
        bluetoothManager.sendCommand(RemoteCommand.MouseScroll(dy))
    }

    fun startBluetoothScan() {
        bluetoothManager.startDiscovery()
    }

    fun stopBluetoothScan() {
        bluetoothManager.stopDiscovery()
    }

    private val _connectingDeviceAddress = MutableStateFlow<String?>(null)
    val connectingDeviceAddress: StateFlow<String?> = _connectingDeviceAddress.asStateFlow()

    fun cancelConnecting() {
        _connectingDeviceAddress.value = null
        bluetoothManager.cancelConnecting()
    }

    fun connectDevice(device: BluetoothDeviceItem) {
        _connectingDeviceAddress.value = device.address
        bluetoothManager.connectToDevice(device)
    }

    fun dismissDeviceSheet() {
        _isDeviceSheetVisible.value = false
        _connectingDeviceAddress.value = null
    }

    fun resetConnection() {
        bluetoothManager.resetConnection()
        _connectingDeviceAddress.value = null
        _isVerificationDialogVisible.value = false
    }

    fun disconnect() {
        bluetoothManager.disconnect()
        _connectingDeviceAddress.value = null
        _isVerificationDialogVisible.value = false
    }

    fun hasPermissions(): Boolean = bluetoothManager.hasBluetoothPermissions()

    fun onPermissionsResult() {
        if (bluetoothManager.hasBluetoothPermissions()) bluetoothManager.onPermissionsGranted()
        bluetoothManager.loadPairedDevices()
    }

    fun isBluetoothEnabled(): Boolean = bluetoothManager.isBluetoothEnabled()

    fun isPhoneConnectedToWifi(): Boolean = bluetoothManager.wifiTvManager.isDeviceConnectedToWifi()

    fun refreshPairedDevices() {
        bluetoothManager.loadPairedDevices()
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothManager.unregister()
    }
}
