package com.example.model

enum class DeviceCategory {
    ANDROID_TV,
    GOOGLE_TV,
    FIRE_TV,
    SMART_PROJECTOR,
    ANDROID_TABLET,
    BLUETOOTH_SCREEN,
    GENERIC_HID
}

data class BluetoothDeviceItem(
    val name: String,
    val address: String,
    val category: DeviceCategory,
    val rssi: Int = -60,
    val isPaired: Boolean = false,
    val isConnected: Boolean = false,
    val isSimulated: Boolean = false
)

enum class ConnectionStatus {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    CONNECTED
}

enum class RemoteTab(val title: String) {
    NAVIGATION("Navigation"),
    TRACKPAD("Trackpad"),
    MEDIA("Media"),
    NUMPAD("Keypad"),
    APPS("Apps"),
    SETTINGS("Settings")
}

data class TvScreenSimulationState(
    val isPoweredOn: Boolean = true,
    val currentApp: String = "Google TV Home",
    val volumeLevel: Int = 32,
    val isMuted: Boolean = false,
    val channelNumber: Int = 12,
    val currentInput: String = "HDMI 1",
    val lastAction: String = "Ready to connect",
    val mouseX: Float = 50f, // 0..100 percentage
    val mouseY: Float = 50f
)
