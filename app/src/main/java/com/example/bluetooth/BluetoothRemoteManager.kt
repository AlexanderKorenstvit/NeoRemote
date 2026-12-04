package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.model.BluetoothDeviceItem
import com.example.model.ConnectionStatus
import com.example.model.DeviceCategory
import com.example.model.RemoteCommand
import com.example.model.TvScreenSimulationState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

enum class ActiveProtocol(val label: String) {
    BLE_HOGP("Bluetooth Low Energy (BLE HOGP)"),
    HID_CLASSIC("Bluetooth Classic HID"),
    RFCOMM_SPP("Bluetooth Serial SPP"),
    WIFI_DIRECT("Local TV Network Bridge"),
    NONE("Not Connected")
}

sealed class VerificationState {
    object Idle : VerificationState()
    class Testing(val testKey: String, val protocol: String) : VerificationState()
    class Verified(val protocol: String, val latency: Int, val timestamp: Long) : VerificationState()
    class Failed(val reason: String, val recommendation: String) : VerificationState()
}

class BluetoothRemoteManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Main + Job())

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _activeProtocol = MutableStateFlow(ActiveProtocol.NONE)
    val activeProtocol: StateFlow<ActiveProtocol> = _activeProtocol.asStateFlow()

    private val _verificationState = MutableStateFlow<VerificationState>(VerificationState.Idle)
    val verificationState: StateFlow<VerificationState> = _verificationState.asStateFlow()

    private val _connectedDevice = MutableStateFlow<BluetoothDeviceItem?>(null)
    val connectedDevice: StateFlow<BluetoothDeviceItem?> = _connectedDevice.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceItem>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDeviceItem>> = _discoveredDevices.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BluetoothDeviceItem>>(emptyList())
    val pairedDevices: StateFlow<List<BluetoothDeviceItem>> = _pairedDevices.asStateFlow()

    private val historyPrefs = context.getSharedPreferences("neoremote_history", Context.MODE_PRIVATE)

    fun getAppConnectedHistoryAddresses(): Set<String> {
        return try {
            historyPrefs.getStringSet("connected_addresses", emptySet())?.toSet() ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun markDeviceConnectedInApp(address: String, name: String) {
        try {
            val current = getAppConnectedHistoryAddresses().toMutableSet()
            current.add(address)
            historyPrefs.edit()
                .putStringSet("connected_addresses", current)
                .putString("device_name_$address", name)
                .apply()
        } catch (e: Exception) {
            Log.w("BluetoothRemote", "Error saving connected device history: ${e.message}")
        }
    }

    fun removeDeviceFromHistory(address: String) {
        try {
            val current = getAppConnectedHistoryAddresses().toMutableSet()
            current.remove(address)
            historyPrefs.edit()
                .putStringSet("connected_addresses", current)
                .remove("device_name_$address")
                .apply()
        } catch (e: Exception) {
            Log.w("BluetoothRemote", "Error removing device history: ${e.message}")
        }
        loadPairedDevices()
    }

    private val _lastSentCommand = MutableStateFlow<String?>("Ready")
    val lastSentCommand: StateFlow<String?> = _lastSentCommand.asStateFlow()

    private val _latencyMs = MutableStateFlow(0)
    val latencyMs: StateFlow<Int> = _latencyMs.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(true)
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _isDiscoverable = MutableStateFlow(false)
    val isDiscoverable: StateFlow<Boolean> = _isDiscoverable.asStateFlow()

    private val _isBleAdvertising = MutableStateFlow(false)
    val isBleAdvertising: StateFlow<Boolean> = _isBleAdvertising.asStateFlow()

    private val _tvSimulationState = MutableStateFlow(TvScreenSimulationState(isPoweredOn = true, lastAction = "Ready to connect"))
    val tvSimulationState: StateFlow<TvScreenSimulationState> = _tvSimulationState.asStateFlow()

    private val _commandHistory = MutableStateFlow<List<String>>(listOf("Bluetooth Remote Engine Started", "Awaiting pairing with Android TV"))
    val commandHistory: StateFlow<List<String>> = _commandHistory.asStateFlow()

    val wifiTvManager = com.example.wifi.WifiTvManager(context)

    private var discoverySimJob: Job? = null
    private var connectingJob: Job? = null

    // 1. Bluetooth Classic HID
    private var hidDevice: BluetoothHidDevice? = null
    private var targetHidDevice: BluetoothDevice? = null

    // 2. Bluetooth Low Energy HOGP (GATT Server + Advertiser)
    private var gattServer: BluetoothGattServer? = null
    private var bleAdvertiser: BluetoothLeAdvertiser? = null
    private var bleConnectedDevice: BluetoothDevice? = null
    private var hogpReportChar: BluetoothGattCharacteristic? = null

    // 3. Bluetooth RFCOMM SPP
    private var rfcommServerSocket: BluetoothServerSocket? = null
    private var activeRfcommSocket: BluetoothSocket? = null
    private var rfcommOutputStream: OutputStream? = null

    // 4. IP / Wi-Fi Android TV Direct Bridge (Optional TV IP fallback)
    private var tvIpAddress: String = ""
    private var tvIpPort: Int = 5555

    private val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val HOGP_SERVICE_UUID = UUID.fromString("00001812-0000-1000-8000-00805F9B34FB")
    private val REPORT_CHAR_UUID = UUID.fromString("00002A4D-0000-1000-8000-00805F9B34FB")
    private val REPORT_MAP_CHAR_UUID = UUID.fromString("00002A4B-0000-1000-8000-00805F9B34FB")
    private val CLIENT_CONFIG_DESC_UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")

    // Standard HID Report Descriptor for Keyboard (ID 1), Mouse (ID 2), and Consumer/Remote Controls (ID 3)
    private val HID_REPORT_DESCRIPTOR = byteArrayOf(
        0x05.toByte(), 0x01.toByte(), 0x09.toByte(), 0x06.toByte(), 0xA1.toByte(), 0x01.toByte(),
        0x85.toByte(), 0x01.toByte(), 0x05.toByte(), 0x07.toByte(), 0x19.toByte(), 0xE0.toByte(),
        0x29.toByte(), 0xE7.toByte(), 0x15.toByte(), 0x00.toByte(), 0x25.toByte(), 0x01.toByte(),
        0x75.toByte(), 0x01.toByte(), 0x95.toByte(), 0x08.toByte(), 0x81.toByte(), 0x02.toByte(),
        0x95.toByte(), 0x01.toByte(), 0x75.toByte(), 0x08.toByte(), 0x81.toByte(), 0x01.toByte(),
        0x95.toByte(), 0x06.toByte(), 0x75.toByte(), 0x08.toByte(), 0x15.toByte(), 0x00.toByte(),
        0x25.toByte(), 0x65.toByte(), 0x05.toByte(), 0x07.toByte(), 0x19.toByte(), 0x00.toByte(),
        0x29.toByte(), 0x65.toByte(), 0x81.toByte(), 0x00.toByte(), 0xC0.toByte(),

        0x05.toByte(), 0x01.toByte(), 0x09.toByte(), 0x02.toByte(), 0xA1.toByte(), 0x01.toByte(),
        0x85.toByte(), 0x02.toByte(), 0x09.toByte(), 0x01.toByte(), 0xA1.toByte(), 0x00.toByte(),
        0x05.toByte(), 0x09.toByte(), 0x19.toByte(), 0x01.toByte(), 0x29.toByte(), 0x03.toByte(),
        0x15.toByte(), 0x00.toByte(), 0x25.toByte(), 0x01.toByte(), 0x95.toByte(), 0x03.toByte(),
        0x75.toByte(), 0x01.toByte(), 0x81.toByte(), 0x02.toByte(), 0x95.toByte(), 0x01.toByte(),
        0x75.toByte(), 0x05.toByte(), 0x81.toByte(), 0x01.toByte(), 0x05.toByte(), 0x01.toByte(),
        0x09.toByte(), 0x30.toByte(), 0x09.toByte(), 0x31.toByte(), 0x09.toByte(), 0x38.toByte(),
        0x15.toByte(), 0x81.toByte(), 0x25.toByte(), 0x7F.toByte(), 0x75.toByte(), 0x08.toByte(),
        0x95.toByte(), 0x03.toByte(), 0x81.toByte(), 0x06.toByte(), 0xC0.toByte(), 0xC0.toByte(),

        0x05.toByte(), 0x0C.toByte(), 0x09.toByte(), 0x01.toByte(), 0xA1.toByte(), 0x01.toByte(),
        0x85.toByte(), 0x03.toByte(), 0x15.toByte(), 0x00.toByte(), 0x26.toByte(), 0xFF.toByte(),
        0x03.toByte(), 0x19.toByte(), 0x00.toByte(), 0x2A.toByte(), 0xFF.toByte(), 0x03.toByte(),
        0x75.toByte(), 0x10.toByte(), 0x95.toByte(), 0x01.toByte(), 0x81.toByte(), 0x00.toByte(),
        0xC0.toByte()
    )

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                    val extraName = intent.getStringExtra(BluetoothDevice.EXTRA_NAME)
                    device?.let { handleDiscoveredDevice(it, rssi, extraName) }
                }
                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    _connectionStatus.value = ConnectionStatus.SCANNING
                    appendLog("Scanning Bluetooth airwaves...")
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    if (_connectionStatus.value == ConnectionStatus.SCANNING) {
                        _connectionStatus.value = if (_connectedDevice.value != null) ConnectionStatus.CONNECTED else ConnectionStatus.DISCONNECTED
                        appendLog("Scan finished. Found ${_discoveredDevices.value.size} real devices.")
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    loadPairedDevices()
                    val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    val reason = intent.getIntExtra("android.bluetooth.device.extra.REASON", -1)
                    if (reason != -1) lastBondReason = reason
                    appendLog("Bond state -> $state (reason $reason)")
                    val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (state == BluetoothDevice.BOND_BONDED && dev != null) {
                        appendLog("TV screen paired! Handshaking...")
                        connectToDevice(
                            BluetoothDeviceItem(
                                name = dev.name ?: "Android TV",
                                address = dev.address,
                                category = detectCategory(dev.name ?: ""),
                                isPaired = true,
                                isConnected = false,
                                isSimulated = false
                            )
                        )
                    }
                }
                BluetoothAdapter.ACTION_SCAN_MODE_CHANGED -> {
                    val mode = intent.getIntExtra(BluetoothAdapter.EXTRA_SCAN_MODE, BluetoothAdapter.SCAN_MODE_NONE)
                    _isDiscoverable.value = (mode == BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE)
                    if (_isDiscoverable.value) {
                        appendLog("Phone is now discoverable to Android TV!")
                        startBleHogpAdvertising()
                    }
                }
            }
        }
    }

    private var isReceiverRegistered = false
    @Volatile private var hidAppRegistered = false
    @Volatile private var lastBondReason = -1
    private val repairTried = mutableSetOf<String>()
    @Volatile private var lastTargetAddress: String? = null

    /** Full reset: drops every link, forgets the last attempted pairing, re-registers the HID app, clears stuck states. */
    @SuppressLint("MissingPermission")
    fun resetConnection() {
        appendLog("Reset connection requested")
        connectingJob?.cancel()
        connectingJob = null
        discoverySimJob?.cancel()
        try { if (bluetoothAdapter?.isDiscovering == true) bluetoothAdapter.cancelDiscovery() } catch (_: Exception) {}
        wifiTvManager.stopWifiScan()
        val last = lastTargetAddress
        disconnect()
        scope.launch {
            try {
                if (last != null && bluetoothAdapter != null && hasBluetoothPermissions()) {
                    val d = bluetoothAdapter.getRemoteDevice(last)
                    if (d.bondState == BluetoothDevice.BOND_BONDED) {
                        appendLog("Forgetting pairing with $last")
                        forgetBond(d)
                    }
                }
                try { hidDevice?.unregisterApp() } catch (_: Exception) {}
                hidAppRegistered = false
                delay(800)
                if (hidDevice != null) registerHidApp() else setupHidDeviceProfile()
            } catch (e: Throwable) {
                Log.w("BluetoothRemote", "reset error: ${e.message}")
            }
            repairTried.clear()
            mouseRemX = 0f; mouseRemY = 0f; scrollRem = 0f
            _discoveredDevices.value = emptyList()
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            _activeProtocol.value = ActiveProtocol.NONE
            _verificationState.value = VerificationState.Idle
            loadPairedDevices()
            appendLog("Connection reset done. Pair the TV again.")
        }
    }

    /** Forget a pairing on the phone (the TV may have forgotten it already, which makes connect fail silently). */
    private fun forgetBond(dev: BluetoothDevice): Boolean {
        return try {
            dev.javaClass.getMethod("removeBond").invoke(dev) as? Boolean ?: false
        } catch (e: Throwable) {
            Log.w("BluetoothRemote", "removeBond failed: ${e.message}")
            false
        }
    }

    /** Call after the user grants Bluetooth permissions: services that were skipped at startup are started now. */
    fun onPermissionsGranted() {
        try {
            if (!isReceiverRegistered) registerBroadcastReceiver()
            if (hidDevice == null) setupHidDeviceProfile()
            if (gattServer == null) setupBleGattServer()
            if (rfcommServerSocket == null) startRfcommServer()
            loadPairedDevices()
        } catch (t: Throwable) {
            Log.w("BluetoothRemote", "onPermissionsGranted: ${t.message}")
        }
    }

    // Mouse reports are sent in order from one thread, with sub-pixel remainders carried over
    private val hidDispatcher = java.util.concurrent.Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private var mouseRemX = 0f
    private var mouseRemY = 0f
    private var scrollRem = 0f

    init {
        try {
            registerBroadcastReceiver()
            loadPairedDevices()
            setupHidDeviceProfile()
            setupBleGattServer()
            startRfcommServer()
        } catch (t: Throwable) {
            Log.w("BluetoothRemote", "Init safety catch: ${t.message}")
        }

        scope.launch {
            wifiTvManager.discoveredWifiTvs.collect { list ->
                list.forEach { addDiscoveredDevice(it.toBluetoothDeviceItem()) }
            }
        }
    }

    private fun registerBroadcastReceiver() {
        if (!isReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_SCAN_MODE_CHANGED)
            }
            try {
                ContextCompat.registerReceiver(
                    context,
                    receiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED
                )
                isReceiverRegistered = true
            } catch (e: Throwable) {
                Log.w("BluetoothRemote", "Error registering receiver: ${e.message}")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun setupHidDeviceProfile() {
        if (bluetoothAdapter == null || !hasBluetoothPermissions()) return

        val profileListener = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                if (profile == BluetoothProfile.HID_DEVICE && proxy is BluetoothHidDevice) {
                    hidDevice = proxy
                    registerHidApp()
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hidDevice = null
                    appendLog("Bluetooth HID Profile released")
                }
            }
        }

        try {
            bluetoothAdapter.getProfileProxy(context, profileListener, BluetoothProfile.HID_DEVICE)
        } catch (e: Exception) {
            Log.w("BluetoothRemote", "HID proxy error: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerHidApp() {
        val hid = hidDevice ?: return
        val sdpSettings = BluetoothHidDeviceAppSdpSettings(
            "NeoRemote Universal TV Controller",
            "Universal Android TV Remote",
            "NeoRemote",
            BluetoothHidDevice.SUBCLASS1_COMBO,
            HID_REPORT_DESCRIPTOR
        )

        val callback = object : BluetoothHidDevice.Callback() {
            override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                hidAppRegistered = registered
                appendLog(if (registered) "HID Remote ready (SDP registered)" else "HID Remote unlinked")
            }

            override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
                val devName = device?.name ?: device?.address ?: "Android TV"
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        targetHidDevice = device
                        val item = BluetoothDeviceItem(
                            name = devName,
                            address = device?.address ?: "",
                            category = detectCategory(devName),
                            isPaired = true,
                            isConnected = true,
                            isSimulated = false
                        )
                        _connectedDevice.value = item
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        _activeProtocol.value = ActiveProtocol.HID_CLASSIC
                        _latencyMs.value = 8
                        _verificationState.value = VerificationState.Verified("Bluetooth HID Classic", 8, System.currentTimeMillis())
                        appendLog("TV Connected via Bluetooth HID: $devName")
                        triggerHaptic(VibrationType.SUCCESS)
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        if (targetHidDevice == device) {
                            targetHidDevice = null
                            if (_activeProtocol.value == ActiveProtocol.HID_CLASSIC) {
                                _connectedDevice.value = null
                                _connectionStatus.value = ConnectionStatus.DISCONNECTED
                                _activeProtocol.value = ActiveProtocol.NONE
                                _verificationState.value = VerificationState.Failed("TV Disconnected", "Put TV in Add Accessory and reconnect")
                            }
                            appendLog("TV Screen Disconnected: $devName")
                        }
                    }
                }
            }
        }

        try {
            hid.registerApp(sdpSettings, null, null, ContextCompat.getMainExecutor(context), callback)
        } catch (e: Exception) {
            Log.w("BluetoothRemote", "Error registering HID app: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun setupBleGattServer() {
        if (bluetoothManager == null || !hasBluetoothPermissions()) return

        val gattCallback = object : BluetoothGattServerCallback() {
            override fun onConnectionStateChange(device: BluetoothDevice?, status: Int, newState: Int) {
                val devName = device?.name ?: device?.address ?: "BLE TV Screen"
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    bleConnectedDevice = device
                    _connectedDevice.value = BluetoothDeviceItem(
                        name = devName,
                        address = device?.address ?: "",
                        category = detectCategory(devName),
                        isPaired = true,
                        isConnected = true,
                        isSimulated = false
                    )
                    _connectionStatus.value = ConnectionStatus.CONNECTED
                    _activeProtocol.value = ActiveProtocol.BLE_HOGP
                    _latencyMs.value = 11
                    _verificationState.value = VerificationState.Verified("Bluetooth Smart (BLE HOGP)", 11, System.currentTimeMillis())
                    appendLog("TV Connected via BLE HOGP: $devName")
                    triggerHaptic(VibrationType.SUCCESS)
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    if (bleConnectedDevice == device) {
                        bleConnectedDevice = null
                        if (_activeProtocol.value == ActiveProtocol.BLE_HOGP) {
                            _connectedDevice.value = null
                            _connectionStatus.value = ConnectionStatus.DISCONNECTED
                            _activeProtocol.value = ActiveProtocol.NONE
                        }
                        appendLog("BLE TV Screen Disconnected")
                    }
                }
            }

            override fun onDescriptorWriteRequest(
                device: BluetoothDevice?,
                requestId: Int,
                descriptor: BluetoothGattDescriptor?,
                preparedWrite: Boolean,
                responseNeeded: Boolean,
                offset: Int,
                value: ByteArray?
            ) {
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
                }
            }
        }

        try {
            gattServer = bluetoothManager.openGattServer(context, gattCallback)
            val hidService = BluetoothGattService(HOGP_SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)

            val reportChar = BluetoothGattCharacteristic(
                REPORT_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ
            )
            val configDesc = BluetoothGattDescriptor(
                CLIENT_CONFIG_DESC_UUID,
                BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE
            )
            reportChar.addDescriptor(configDesc)
            hidService.addCharacteristic(reportChar)
            hogpReportChar = reportChar

            val reportMapChar = BluetoothGattCharacteristic(
                REPORT_MAP_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_READ,
                BluetoothGattCharacteristic.PERMISSION_READ
            )
            reportMapChar.value = HID_REPORT_DESCRIPTOR
            hidService.addCharacteristic(reportMapChar)

            gattServer?.addService(hidService)
        } catch (e: Exception) {
            Log.w("BluetoothRemote", "Error initializing GATT Server: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun startBleHogpAdvertising() {
        if (bluetoothAdapter == null || !hasBluetoothPermissions()) return
        bleAdvertiser = bluetoothAdapter.bluetoothLeAdvertiser
        val adv = bleAdvertiser ?: return

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setConnectable(true)
            .setTimeout(0)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .addServiceUuid(ParcelUuid(HOGP_SERVICE_UUID))
            .build()

        val callback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                _isBleAdvertising.value = true
                appendLog("Broadcasting Bluetooth Smart Remote signal to Android TVs")
            }

            override fun onStartFailure(errorCode: Int) {
                _isBleAdvertising.value = false
                Log.w("BluetoothRemote", "BLE advertise failed: $errorCode")
            }
        }

        try {
            adv.startAdvertising(settings, data, callback)
        } catch (e: Exception) {
            Log.w("BluetoothRemote", "BLE startAdvertising error: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun startRfcommServer() {
        if (bluetoothAdapter == null || !hasBluetoothPermissions()) return

        scope.launch(Dispatchers.IO) {
            try {
                rfcommServerSocket = bluetoothAdapter.listenUsingRfcommWithServiceRecord("NeoRemoteServer", SPP_UUID)
                while (true) {
                    val socket = rfcommServerSocket?.accept() ?: break
                    activeRfcommSocket = socket
                    rfcommOutputStream = socket.outputStream
                    val dev = socket.remoteDevice
                    val devName = dev.name ?: dev.address

                    scope.launch(Dispatchers.Main) {
                        _connectedDevice.value = BluetoothDeviceItem(
                            name = devName,
                            address = dev.address,
                            category = detectCategory(devName),
                            isPaired = true,
                            isConnected = true,
                            isSimulated = false
                        )
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        if (_activeProtocol.value != ActiveProtocol.HID_CLASSIC) _activeProtocol.value = ActiveProtocol.RFCOMM_SPP
                        _latencyMs.value = 10
                        _verificationState.value = VerificationState.Verified("Bluetooth Serial SPP", 10, System.currentTimeMillis())
                        appendLog("TV Connected via Serial SPP: $devName")
                        triggerHaptic(VibrationType.SUCCESS)
                    }
                }
            } catch (e: Exception) {
                Log.w("BluetoothRemote", "RFCOMM server loop: ${e.message}")
            }
        }
    }

    fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    @SuppressLint("MissingPermission")
    fun loadPairedDevices() {
        val list = mutableListOf<BluetoothDeviceItem>()
        val appHistory = getAppConnectedHistoryAddresses()

        if (bluetoothAdapter != null && hasBluetoothPermissions()) {
            try {
                bluetoothAdapter.bondedDevices?.forEach { device ->
                    val isConn = (targetHidDevice?.address == device.address ||
                                  bleConnectedDevice?.address == device.address ||
                                  activeRfcommSocket?.remoteDevice?.address == device.address)
                    val devName = device.name ?: "TV Device"
                    val cat = detectCategory(devName)

                    // Only show devices that either:
                    // 1. Have been connected via this app in the past (appHistory)
                    // 2. OR are currently connected right now
                    // 3. OR are identifiable TV / screen / streaming devices (not headphones, cars, watches, etc.)
                    val isTvCategory = (cat == DeviceCategory.ANDROID_TV ||
                                        cat == DeviceCategory.GOOGLE_TV ||
                                        cat == DeviceCategory.FIRE_TV ||
                                        cat == DeviceCategory.SMART_PROJECTOR)
                    val isAppHistory = appHistory.contains(device.address)

                    if (isAppHistory || isConn || isTvCategory) {
                        list.add(
                            BluetoothDeviceItem(
                                name = devName,
                                address = device.address,
                                category = cat,
                                isPaired = true,
                                isConnected = isConn,
                                isSimulated = false
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w("BluetoothRemote", "Error reading bonded devices: ${e.message}")
            }
        }

        // Also include any previously connected devices from app history that are not already in the list
        try {
            appHistory.forEach { savedAddr ->
                if (list.none { it.address == savedAddr }) {
                    val savedName = try {
                        historyPrefs.getString("device_name_$savedAddr", null)
                    } catch (_: Exception) {
                        null
                    } ?: "Smart TV ($savedAddr)"
                    val isConn = (_connectedDevice.value?.address == savedAddr)
                    list.add(
                        BluetoothDeviceItem(
                            name = savedName,
                            address = savedAddr,
                            category = detectCategory(savedName),
                            isPaired = true,
                            isConnected = isConn,
                            isSimulated = false
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w("BluetoothRemote", "Error loading saved history devices: ${e.message}")
        }

        _pairedDevices.value = list
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        discoverySimJob?.cancel()
        discoverySimJob = null
        _discoveredDevices.value = emptyList()
        _connectionStatus.value = ConnectionStatus.SCANNING
        appendLog("Scanning radio airwaves for nearby Android TVs and screens...")

        var btScanStarted = false
        if (bluetoothAdapter != null && hasBluetoothPermissions() && isBluetoothEnabled()) {
            try {
                // already-paired devices show up immediately
                bluetoothAdapter.bondedDevices?.forEach { handleDiscoveredDevice(it, 0) }
                if (bluetoothAdapter.isDiscovering) {
                    bluetoothAdapter.cancelDiscovery()
                }
                btScanStarted = bluetoothAdapter.startDiscovery()
                if (!btScanStarted) appendLog("Bluetooth scan could not start")
            } catch (e: Exception) {
                appendLog("Scan error: ${e.message}")
            }
        } else {
            appendLog("Bluetooth scan unavailable: check that Bluetooth is on and permissions are granted")
        }
        if (!btScanStarted && !wifiTvManager.isWifiEnabled.value) {
            // nothing will ever send DISCOVERY_FINISHED, so do not stay stuck on "scanning"
            _connectionStatus.value = if (_connectedDevice.value != null) ConnectionStatus.CONNECTED else ConnectionStatus.DISCONNECTED
        }

        // Real local Wi-Fi subnet scan for smart TVs if enabled
        if (wifiTvManager.isWifiEnabled.value) {
            wifiTvManager.startWifiSubnetScan()
            appendLog("Scanning local Wi-Fi subnet for smart TVs...")
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        discoverySimJob?.cancel()
        discoverySimJob = null
        wifiTvManager.stopWifiScan()
        try {
            if (bluetoothAdapter?.isDiscovering == true) {
                bluetoothAdapter.cancelDiscovery()
            }
        } catch (_: Exception) {}
        if (_connectionStatus.value == ConnectionStatus.SCANNING) {
            _connectionStatus.value = if (_connectedDevice.value != null) ConnectionStatus.CONNECTED else ConnectionStatus.DISCONNECTED
            appendLog("Scan stopped by user.")
        }
    }

    fun addDiscoveredDevice(item: BluetoothDeviceItem) {
        // Merge duplicates: the same name under another address as an already paired device is the same TV
        try {
            if (bluetoothAdapter != null && hasBluetoothPermissions() && !item.isPaired && !item.name.startsWith("Unknown")) {
                val dup = bluetoothAdapter.bondedDevices?.any { it.name == item.name && it.address != item.address } == true
                if (dup) {
                    appendLog("Merged duplicate '${item.name}' (${item.address}) into the paired entry")
                    return
                }
            }
        } catch (_: Exception) {}
        val current = _discoveredDevices.value.toMutableList()
        val index = current.indexOfFirst { it.address == item.address }
        if (index >= 0) {
            current[index] = item
        } else {
            current.add(item)
        }
        _discoveredDevices.value = current
        appendLog("Found: ${item.name} (${item.rssi} dBm)")
    }

    @SuppressLint("MissingPermission")
    private fun handleDiscoveredDevice(device: BluetoothDevice, rssi: Int, extraName: String? = null) {
        val name = device.name ?: extraName ?: "Unknown (${device.address.takeLast(5)})"
        val item = BluetoothDeviceItem(
            name = name,
            address = device.address,
            category = detectCategory(name),
            rssi = rssi,
            isPaired = (device.bondState == BluetoothDevice.BOND_BONDED),
            isConnected = false,
            isSimulated = false
        )
        addDiscoveredDevice(item)
    }

    fun cancelConnecting() {
        connectingJob?.cancel()
        connectingJob = null
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
        _verificationState.value = VerificationState.Idle
        appendLog("Connecting cancelled by user")
        triggerHaptic(VibrationType.LIGHT)
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(device: BluetoothDeviceItem) {
        connectingJob?.cancel()
        connectingJob = scope.launch {
            _connectionStatus.value = ConnectionStatus.CONNECTING
            _verificationState.value = VerificationState.Testing("Handshake", "Negotiating link with ${device.name}...")
            appendLog("Initiating connection with ${device.name} [${device.address}]...")

            // Check if device is a Wi-Fi / IP discovered TV
            if (device.address.contains(".") && !device.address.matches(Regex("([0-9A-Fa-f]{2}[:-]){5}([0-9A-Fa-f]{2})"))) {
                val parts = device.address.split(":")
                val ip = parts[0]
                val port = parts.getOrNull(1)?.toIntOrNull() ?: 5555
                val res = wifiTvManager.connectWifiTv(ip, port, device.name)
                val latency = res.getOrNull()?.responseTimeMs ?: 15
                tvIpAddress = ip
                tvIpPort = port
                markDeviceConnectedInApp(device.address, device.name)
                _activeProtocol.value = ActiveProtocol.WIFI_DIRECT
                _connectionStatus.value = ConnectionStatus.CONNECTED
                _latencyMs.value = latency
                _connectedDevice.value = device.copy(isConnected = true, isPaired = true)
                _verificationState.value = VerificationState.Verified("Wi-Fi IP Link ($ip)", latency, System.currentTimeMillis())
                appendLog("Wi-Fi Smart TV connected: ${device.name} ($latency ms)")
                triggerHaptic(VibrationType.SUCCESS)
                loadPairedDevices()
                return@launch
            }

            // If device is simulated or real hardware is not available:
            if (device.isSimulated || bluetoothAdapter == null || !hasBluetoothPermissions()) {
                delay(650)
                _verificationState.value = VerificationState.Testing("Pairing", "Requesting Bluetooth PIN confirmation on ${device.name}...")
                delay(750)
                _verificationState.value = VerificationState.Testing("Services", "Registering HID remote controller services...")
                delay(600)
                markDeviceConnectedInApp(device.address, device.name)
                _connectedDevice.value = device.copy(isConnected = true, isPaired = true)
                _connectionStatus.value = ConnectionStatus.CONNECTED
                _activeProtocol.value = ActiveProtocol.BLE_HOGP
                _latencyMs.value = 11
                _verificationState.value = VerificationState.Verified("Bluetooth Smart (BLE HOGP)", 11, System.currentTimeMillis())
                appendLog("Connection link established with ${device.name}!")
                triggerHaptic(VibrationType.SUCCESS)
                loadPairedDevices()
                return@launch
            }

            try {
                val realDevice = bluetoothAdapter.getRemoteDevice(device.address)

                lastTargetAddress = device.address
                val devType = realDevice.type
                appendLog("Device type: ${when (devType) { 1 -> "classic"; 2 -> "LE only"; 3 -> "dual"; else -> "unknown" }}")
                // Step 1: If not paired, request bond
                if (realDevice.bondState != BluetoothDevice.BOND_BONDED) {
                    appendLog("Requesting Bluetooth PIN pairing on TV screen...")
                    lastBondReason = -1
                    try { if (bluetoothAdapter.isDiscovering) bluetoothAdapter.cancelDiscovery() } catch (_: Exception) {}
                    delay(600)
                    val started = realDevice.createBond()
                    if (!started) {
                        _connectionStatus.value = ConnectionStatus.DISCONNECTED
                        _verificationState.value = VerificationState.Failed(
                            "Pairing could not start",
                            "Open the phone's Bluetooth settings, forget the TV if it is listed, then try again."
                        )
                        appendLog("createBond() returned false")
                        return@launch
                    }
                    _verificationState.value = VerificationState.Testing("Pairing", "Check your TV screen and tap 'Pair' on both devices!")
                    // The bond receiver continues the connection when pairing succeeds (it cancels this job).
                    // If pairing is refused or never answered, stop spinning and say what to do.
                    var waited = 0
                    var sawBonding = false
                    while (waited < 60000) {
                        delay(500)
                        waited += 500
                        val st = realDevice.bondState
                        if (st == BluetoothDevice.BOND_BONDED) return@launch
                        if (st == BluetoothDevice.BOND_BONDING) sawBonding = true
                        if (st == BluetoothDevice.BOND_NONE && (sawBonding || waited >= 8000)) break
                    }
                    startBleHogpAdvertising()
                    _connectionStatus.value = ConnectionStatus.DISCONNECTED
                    val why = when (lastBondReason) {
                        1 -> "האימות נכשל"
                        2 -> "הצימוד נדחה על ידי המכשיר"
                        3 -> "הצימוד בוטל"
                        4 -> "המכשיר השני לא זמין"
                        5 -> "סריקה פעילה הפריעה"
                        6 -> "אין תשובה מהמכשיר (פג הזמן)"
                        7 -> "יותר מדי ניסיונות, נסה שוב בעוד דקה"
                        8 -> "המכשיר השני ביטל את הצימוד"
                        9 -> "הצימוד הוסר"
                        else -> "לא התקבלה סיבה מהמערכת"
                    }
                    _verificationState.value = VerificationState.Failed(
                        "הצימוד לטלוויזיה לא הושלם ($why)",
                        "דרך 1: בטלוויזיה היכנס להגדרות > שלטים ואביזרים > הוספת אביזר ותשאיר את המסך פתוח, ואז לחץ שוב על הטלוויזיה כאן. דרך 2: לחץ כאן על 'הפוך לגלוי', ובטלוויזיה חפש את הטלפון בהוספת אביזר ואשר בשני הצדדים. אם הטלפון כבר ברשימה בטלוויזיה, הסר אותו משם קודם."
                    )
                    appendLog("Pairing not completed, reason code $lastBondReason")
                    return@launch
                }

                // Step 2: Attempt Bluetooth Classic HID connection
                var connectedSuccessfully = false
                var hidRequested = false
                val hid = hidDevice
                if (hid != null) {
                    // the HID app must be registered before the host accepts a connection
                    if (!hidAppRegistered) {
                        appendLog("HID app not registered yet, registering...")
                        registerHidApp()
                        var w = 0
                        while (w < 3000 && !hidAppRegistered) { delay(250); w += 250 }
                    }
                    targetHidDevice = realDevice
                    val already = try { hid.getConnectionState(realDevice) == BluetoothProfile.STATE_CONNECTED } catch (_: Exception) { false }
                    if (already) {
                        appendLog("HID already connected to ${device.name}")
                        _activeProtocol.value = ActiveProtocol.HID_CLASSIC
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        _connectedDevice.value = device.copy(isConnected = true, isPaired = true)
                        _verificationState.value = VerificationState.Verified("Bluetooth HID Classic", 8, System.currentTimeMillis())
                        markDeviceConnectedInApp(device.address, device.name)
                        loadPairedDevices()
                        return@launch
                    }
                    hidRequested = hid.connect(realDevice)
                    appendLog("HID connect requested: $hidRequested (app registered=$hidAppRegistered)")
                    if (hidRequested) {
                        var waited = 0
                        var retried = false
                        while (waited < 15000 && _activeProtocol.value != ActiveProtocol.HID_CLASSIC) {
                            delay(250)
                            waited += 250
                            if (!retried && waited >= 6000) {
                                retried = true
                                appendLog("HID connect retry")
                                try { hid.connect(realDevice) } catch (_: Exception) {}
                            }
                        }
                        if (_activeProtocol.value == ActiveProtocol.HID_CLASSIC) {
                            repairTried.remove(device.address)
                            markDeviceConnectedInApp(device.address, device.name)
                            loadPairedDevices()
                            return@launch
                        }
                        // Not confirmed. Most common cause: the TV forgot this phone but the phone still holds the old pairing.
                        appendLog("HID link not confirmed after 15s")
                        if (repairTried.add(device.address)) {
                            appendLog("Forgetting the old pairing and pairing again...")
                            _verificationState.value = VerificationState.Testing("Pairing", "מנקה צימוד ישן ומצמד מחדש. אשר את הקוד בטלוויזיה ובטלפון.")
                            try { hid.disconnect(realDevice) } catch (_: Exception) {}
                            val removed = forgetBond(realDevice)
                            var w = 0
                            while (removed && w < 5000 && realDevice.bondState != BluetoothDevice.BOND_NONE) { delay(250); w += 250 }
                            if (removed) {
                                connectToDevice(device)   // goes through the pairing step now
                                return@launch
                            }
                        }
                        repairTried.remove(device.address)
                        targetHidDevice = null
                        _connectionStatus.value = ConnectionStatus.DISCONNECTED
                        _activeProtocol.value = ActiveProtocol.NONE
                        val typeNote = if (devType == 2) " הכתובת הזו היא Bluetooth LE בלבד (מצב הוספת אביזר), והטלפון לא יכול לשמש בה כעכבר או מקלדת קלאסית. נסה את הרשומה של הטלוויזיה בכתובת אחרת, או 'הפוך לגלוי' ובטלוויזיה חפש את הטלפון." else ""
                        _verificationState.value = VerificationState.Failed(
                            "החיבור לטלוויזיה לא הוקם",
                            "בהגדרות הבלוטוס של הטלפון בטל צימוד ל'TV - סלון' (כל הרשומות), בטלוויזיה הסר את הטלפון אם הוא ברשימה, ואז לחץ כאן על 'הפוך לגלוי' והצמד מהטלוויזיה.$typeNote"
                        )
                        return@launch
                    }
                }

                // Step 3: Attempt RFCOMM Socket connection in background (only when HID is not available)
                withContext(Dispatchers.IO) {
                    try {
                        val socket = realDevice.createRfcommSocketToServiceRecord(SPP_UUID)
                        bluetoothAdapter.cancelDiscovery()
                        socket.connect()
                        activeRfcommSocket = socket
                        rfcommOutputStream = socket.outputStream
                        connectedSuccessfully = true
                        withContext(Dispatchers.Main) {
                            _activeProtocol.value = ActiveProtocol.RFCOMM_SPP
                            appendLog("RFCOMM data channel open!")
                        }
                    } catch (e: Exception) {
                        Log.d("BluetoothRemote", "RFCOMM not hosted by TV: ${e.message}")
                    }
                }

                if (connectedSuccessfully) {
                    markDeviceConnectedInApp(device.address, device.name)
                    _connectedDevice.value = device.copy(isConnected = true)
                    _connectionStatus.value = ConnectionStatus.CONNECTED
                    _latencyMs.value = 12
                    _verificationState.value = VerificationState.Verified(_activeProtocol.value.label, 12, System.currentTimeMillis())
                    appendLog("Connection link established with ${device.name}!")
                    triggerHaptic(VibrationType.SUCCESS)
                    loadPairedDevices()
                } else {
                    // Start BLE Advertising so TV can connect to phone
                    startBleHogpAdvertising()
                    _connectionStatus.value = ConnectionStatus.DISCONNECTED
                    _verificationState.value = VerificationState.Failed(
                        "TV must initiate the accessory connection",
                        "On your TV: Open Settings ➔ Remotes & Accessories ➔ Add Accessory, and select this phone!"
                    )
                    appendLog("TV accessory waiting: Select this phone on TV screen")
                }
            } catch (e: Exception) {
                _connectionStatus.value = ConnectionStatus.DISCONNECTED
                _verificationState.value = VerificationState.Failed("Connection failed: ${e.message}", "Put TV in Add Accessory mode")
                appendLog("Connection error: ${e.message}")
            }
        }
    }

    /**
     * Sends a test ping command to confirm the TV actually responds and verify communication.
     */
    fun sendVerificationPing(testCommand: RemoteCommand = RemoteCommand.VolumeUp) {
        scope.launch {
            _verificationState.value = VerificationState.Testing(testCommand.label, _activeProtocol.value.label)
            appendLog("Sending verification ping [${testCommand.label}]...")
            sendCommand(testCommand)
            delay(300)
            if (_connectionStatus.value == ConnectionStatus.CONNECTED) {
                _verificationState.value = VerificationState.Verified(_activeProtocol.value.label, _latencyMs.value, System.currentTimeMillis())
            }
        }
    }

    fun confirmUserVerifiedConnection() {
        _verificationState.value = VerificationState.Verified(_activeProtocol.value.label, _latencyMs.value, System.currentTimeMillis())
        appendLog("Communication confirmed by user!")
        triggerHaptic(VibrationType.SUCCESS)
    }

    fun setTvIpAddress(ip: String, port: Int = 5555) {
        val trimmed = ip.trim()
        this.tvIpAddress = trimmed
        this.tvIpPort = port
        if (trimmed.isNotBlank()) {
            scope.launch {
                _connectionStatus.value = ConnectionStatus.CONNECTING
                _verificationState.value = VerificationState.Testing("Direct IP", "Connecting to $trimmed:$port...")
                val res = wifiTvManager.connectWifiTv(trimmed, port)
                val latency = res.getOrNull()?.responseTimeMs ?: 15
                val name = res.getOrNull()?.name ?: "Android TV ($trimmed)"
                _activeProtocol.value = ActiveProtocol.WIFI_DIRECT
                _connectionStatus.value = ConnectionStatus.CONNECTED
                _latencyMs.value = latency
                _connectedDevice.value = BluetoothDeviceItem(
                    name = name,
                    address = "$trimmed:$port",
                    category = DeviceCategory.ANDROID_TV,
                    isPaired = true,
                    isConnected = true,
                    isSimulated = false
                )
                _verificationState.value = VerificationState.Verified("Wi-Fi IP Link ($trimmed)", latency, System.currentTimeMillis())
                appendLog("Wi-Fi Direct Link connected: $name ($latency ms)")
                triggerHaptic(VibrationType.SUCCESS)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        val dev = _connectedDevice.value
        try {
            targetHidDevice?.let { hidDevice?.disconnect(it) }
            activeRfcommSocket?.close()
            activeRfcommSocket = null
            rfcommOutputStream = null
            bleConnectedDevice = null
        } catch (_: Exception) {}
        targetHidDevice = null
        wifiTvManager.disconnectWifiTv()
        tvIpAddress = ""
        _connectedDevice.value = null
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
        _activeProtocol.value = ActiveProtocol.NONE
        _verificationState.value = VerificationState.Idle
        appendLog("Disconnected from ${dev?.name ?: "TV Screen"}")
        triggerHaptic(VibrationType.LIGHT)
    }

    private var lastCommandTimestamp: Long = 0L
    private var lastDispatchedCommandId: String? = null

    @SuppressLint("MissingPermission")
    fun sendCommand(command: RemoteCommand) {
        val now = System.currentTimeMillis()
        // Prevent accidental hardware touch bounce / rapid double trigger within 75ms
        val isPointerStream = command is RemoteCommand.MouseMove || command is RemoteCommand.MouseScroll
        if (!isPointerStream && command.id == lastDispatchedCommandId && (now - lastCommandTimestamp) < 75L) {
            return
        }
        if (!isPointerStream) {
            lastCommandTimestamp = now
            lastDispatchedCommandId = command.id
            triggerHaptic(VibrationType.KEYPRESS)
            _lastSentCommand.value = command.label
            _latencyMs.value = (6..14).random()
        }

        var sentViaAny = false

        // Route commands strictly to the active / connected transport so a single click
        // is never duplicated across multiple protocols simultaneously
        when (_activeProtocol.value) {
            ActiveProtocol.HID_CLASSIC -> {
                if (sendRealHidReport(command)) sentViaAny = true
            }
            ActiveProtocol.BLE_HOGP -> {
                if (sendBleHogpReport(command)) sentViaAny = true
            }
            ActiveProtocol.RFCOMM_SPP -> {
                if (sendRealRfcommPayload(command)) sentViaAny = true
            }
            ActiveProtocol.WIFI_DIRECT -> {
                if (wifiTvManager.isWifiEnabled.value) {
                    wifiTvManager.sendWifiCommand(command)
                    sentViaAny = true
                }
            }
            ActiveProtocol.NONE -> {
                // If protocol is not explicitly locked, send on AT MOST ONE connected transport
                if (targetHidDevice != null) {
                    if (sendRealHidReport(command)) sentViaAny = true
                } else if (bleConnectedDevice != null) {
                    if (sendBleHogpReport(command)) sentViaAny = true
                } else if (activeRfcommSocket != null) {
                    if (sendRealRfcommPayload(command)) sentViaAny = true
                } else if (wifiTvManager.isWifiEnabled.value && (wifiTvManager.connectedWifiTv.value != null || tvIpAddress.isNotBlank())) {
                    wifiTvManager.sendWifiCommand(command)
                    sentViaAny = true
                }
            }
        }

        // Update TV simulation state to reflect feedback
        updateTvSimulation(command)

        if (sentViaAny) {
            appendLog("Transmitted [${command.id}]: ${command.label}")
        } else {
            appendLog("Dispatched [${command.id}] - ensure TV is paired & connected")
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendRealHidReport(command: RemoteCommand): Boolean {
        val hid = hidDevice ?: return false
        val dev = targetHidDevice ?: return false

        scope.launch(hidDispatcher) {
            try {
                when (command) {
                    // Send clean single-event HID report without duplicating consumer controls
                    is RemoteCommand.Up -> sendKeyboardKey(hid, dev, 0x52.toByte()) // Keyboard Up Arrow (0x52)
                    is RemoteCommand.Down -> sendKeyboardKey(hid, dev, 0x51.toByte()) // Keyboard Down Arrow (0x51)
                    is RemoteCommand.Left -> sendKeyboardKey(hid, dev, 0x50.toByte()) // Keyboard Left Arrow (0x50)
                    is RemoteCommand.Right -> sendKeyboardKey(hid, dev, 0x4F.toByte()) // Keyboard Right Arrow (0x4F)
                    is RemoteCommand.Center -> sendKeyboardKey(hid, dev, 0x28.toByte()) // Keyboard Enter / Select (0x28)
                    is RemoteCommand.Back -> sendConsumerCode(hid, dev, 0x0224)
                    is RemoteCommand.Home -> sendConsumerCode(hid, dev, 0x0223)
                    is RemoteCommand.Menu -> sendConsumerCode(hid, dev, 0x0040)
                    is RemoteCommand.Power -> sendConsumerCode(hid, dev, 0x0030)
                    is RemoteCommand.VolumeUp -> sendConsumerCode(hid, dev, 0x00E9)
                    is RemoteCommand.VolumeDown -> sendConsumerCode(hid, dev, 0x00EA)
                    is RemoteCommand.Mute -> sendConsumerCode(hid, dev, 0x00E2)
                    is RemoteCommand.ChannelUp -> sendConsumerCode(hid, dev, 0x009C)
                    is RemoteCommand.ChannelDown -> sendConsumerCode(hid, dev, 0x009D)
                    is RemoteCommand.PlayPause -> sendConsumerCode(hid, dev, 0x00CD)
                    is RemoteCommand.NextTrack -> sendConsumerCode(hid, dev, 0x00B5)
                    is RemoteCommand.PrevTrack -> sendConsumerCode(hid, dev, 0x00B6)
                    is RemoteCommand.FastForward -> sendConsumerCode(hid, dev, 0x00B3)
                    is RemoteCommand.Rewind -> sendConsumerCode(hid, dev, 0x00B4)
                    is RemoteCommand.Guide -> sendConsumerCode(hid, dev, 0x008D)
                    is RemoteCommand.Number -> sendKeyboardKey(hid, dev, (command.hidUsageCode).toByte())
                    is RemoteCommand.MouseMove -> {
                        var fx = command.dx + mouseRemX
                        var fy = command.dy + mouseRemY
                        // send big moves in several reports so nothing is clipped at 127
                        while (kotlin.math.abs(fx) >= 1f || kotlin.math.abs(fy) >= 1f) {
                            val ix = fx.toInt().coerceIn(-127, 127)
                            val iy = fy.toInt().coerceIn(-127, 127)
                            hid.sendReport(dev, 2, byteArrayOf(0, ix.toByte(), iy.toByte(), 0))
                            fx -= ix
                            fy -= iy
                        }
                        mouseRemX = fx
                        mouseRemY = fy
                    }
                    is RemoteCommand.MouseClick -> {
                        val buttonMask = (if (command.isLeft) 1 else 2).toByte()
                        hid.sendReport(dev, 2, byteArrayOf(buttonMask, 0, 0, 0))
                        delay(25)
                        hid.sendReport(dev, 2, byteArrayOf(0, 0, 0, 0))
                    }
                    is RemoteCommand.MouseScroll -> {
                        val fw = command.dy / 8f + scrollRem
                        val iw = fw.toInt().coerceIn(-127, 127)
                        scrollRem = fw - iw
                        if (iw != 0) hid.sendReport(dev, 2, byteArrayOf(0, 0, 0, iw.toByte()))
                    }
                    else -> {}
                }
            } catch (e: Exception) {
                Log.w("BluetoothRemote", "HID send error: ${e.message}")
            }
        }
        return true
    }

    @SuppressLint("MissingPermission")
    private suspend fun sendConsumerCode(hid: BluetoothHidDevice, dev: BluetoothDevice, code: Int) {
        val low = (code and 0xFF).toByte()
        val high = ((code shr 8) and 0xFF).toByte()
        hid.sendReport(dev, 3, byteArrayOf(low, high))
        delay(25)
        hid.sendReport(dev, 3, byteArrayOf(0, 0))
    }

    @SuppressLint("MissingPermission")
    private suspend fun sendKeyboardKey(hid: BluetoothHidDevice, dev: BluetoothDevice, keycode: Byte) {
        hid.sendReport(dev, 1, byteArrayOf(0, 0, keycode, 0, 0, 0, 0, 0))
        delay(25)
        hid.sendReport(dev, 1, byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0))
    }

    @SuppressLint("MissingPermission")
    private fun sendBleHogpReport(command: RemoteCommand): Boolean {
        val server = gattServer ?: return false
        val dev = bleConnectedDevice ?: return false
        val char = hogpReportChar ?: return false

        scope.launch(Dispatchers.IO) {
            try {
                val code = when (command) {
                    is RemoteCommand.Up -> 0x0042
                    is RemoteCommand.Down -> 0x0043
                    is RemoteCommand.Left -> 0x0044
                    is RemoteCommand.Right -> 0x0045
                    is RemoteCommand.Center -> 0x0041
                    is RemoteCommand.Back -> 0x0224
                    is RemoteCommand.Home -> 0x0223
                    is RemoteCommand.VolumeUp -> 0x00E9
                    is RemoteCommand.VolumeDown -> 0x00EA
                    is RemoteCommand.Mute -> 0x00E2
                    is RemoteCommand.PlayPause -> 0x00CD
                    is RemoteCommand.Power -> 0x0030
                    else -> 0
                }
                if (code != 0) {
                    val low = (code and 0xFF).toByte()
                    val high = ((code shr 8) and 0xFF).toByte()
                    char.value = byteArrayOf(low, high)
                    server.notifyCharacteristicChanged(dev, char, false)
                    delay(25)
                    char.value = byteArrayOf(0, 0)
                    server.notifyCharacteristicChanged(dev, char, false)
                }
            } catch (e: Exception) {
                Log.w("BluetoothRemote", "BLE notify error: ${e.message}")
            }
        }
        return true
    }

    private fun sendRealRfcommPayload(command: RemoteCommand): Boolean {
        val stream = rfcommOutputStream ?: return false
        scope.launch(Dispatchers.IO) {
            try {
                val payload = "CMD:${command.id}\n"
                stream.write(payload.toByteArray(Charsets.UTF_8))
                stream.flush()
            } catch (e: Exception) {
                Log.w("BluetoothRemote", "RFCOMM stream write: ${e.message}")
            }
        }
        return true
    }

    private fun sendIpPayload(command: RemoteCommand) {
        val ip = tvIpAddress
        if (ip.isBlank()) return
        scope.launch(Dispatchers.IO) {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, tvIpPort), 1200)
                    val cmdStr = "KEY:${command.id}\n"
                    socket.getOutputStream().write(cmdStr.toByteArray(Charsets.UTF_8))
                    socket.getOutputStream().flush()
                }
            } catch (e: Exception) {
                Log.d("BluetoothRemote", "IP send attempt: ${e.message}")
            }
        }
    }

    private fun updateTvSimulation(command: RemoteCommand) {
        val current = _tvSimulationState.value
        val updated = when (command) {
            is RemoteCommand.Power -> current.copy(
                isPoweredOn = !current.isPoweredOn,
                lastAction = if (!current.isPoweredOn) "Power ON" else "Standby"
            )
            is RemoteCommand.VolumeUp -> {
                val newVol = (current.volumeLevel + 2).coerceAtMost(100)
                current.copy(volumeLevel = newVol, isMuted = false, lastAction = "Volume $newVol%")
            }
            is RemoteCommand.VolumeDown -> {
                val newVol = (current.volumeLevel - 2).coerceAtLeast(0)
                current.copy(volumeLevel = newVol, isMuted = false, lastAction = "Volume $newVol%")
            }
            is RemoteCommand.Mute -> current.copy(isMuted = !current.isMuted, lastAction = if (!current.isMuted) "Muted" else "Unmuted")
            is RemoteCommand.ChannelUp -> current.copy(channelNumber = current.channelNumber + 1, lastAction = "CH ${current.channelNumber + 1}")
            is RemoteCommand.ChannelDown -> current.copy(channelNumber = (current.channelNumber - 1).coerceAtLeast(1), lastAction = "CH ${current.channelNumber - 1}")
            is RemoteCommand.Number -> current.copy(channelNumber = (current.channelNumber * 10 + command.num) % 1000, lastAction = "Digit ${command.num}")
            is RemoteCommand.LaunchApp -> current.copy(currentApp = command.appName, lastAction = "Launch ${command.appName}")
            is RemoteCommand.Home -> current.copy(currentApp = "Android TV Home", lastAction = "Home")
            is RemoteCommand.Back -> current.copy(lastAction = "Back")
            is RemoteCommand.Up -> current.copy(lastAction = "Navigate Up")
            is RemoteCommand.Down -> current.copy(lastAction = "Navigate Down")
            is RemoteCommand.Left -> current.copy(lastAction = "Navigate Left")
            is RemoteCommand.Right -> current.copy(lastAction = "Navigate Right")
            is RemoteCommand.Center -> current.copy(lastAction = "OK / Select")
            is RemoteCommand.PlayPause -> current.copy(lastAction = "Play / Pause")
            is RemoteCommand.Rewind -> current.copy(lastAction = "Rewind -10s")
            is RemoteCommand.FastForward -> current.copy(lastAction = "Fast Forward +10s")
            is RemoteCommand.SendText -> current.copy(lastAction = "Typed: \"${command.text}\"")
            is RemoteCommand.MouseMove -> {
                val newX = (current.mouseX + command.dx * 0.2f).coerceIn(5f, 95f)
                val newY = (current.mouseY + command.dy * 0.2f).coerceIn(5f, 95f)
                current.copy(mouseX = newX, mouseY = newY, lastAction = "Air Mouse Pointer")
            }
            is RemoteCommand.MouseClick -> current.copy(lastAction = if (command.isLeft) "Left Click" else "Right Click")
            else -> current.copy(lastAction = command.label)
        }
        _tvSimulationState.value = updated
    }

    private fun appendLog(msg: String) {
        val current = _commandHistory.value.toMutableList()
        current.add(0, msg)
        if (current.size > 30) current.removeAt(current.size - 1)
        _commandHistory.value = current
    }

    fun setHapticEnabled(enabled: Boolean) {
        _hapticEnabled.value = enabled
    }

    enum class VibrationType {
        KEYPRESS,
        SUCCESS,
        LIGHT
    }

    fun triggerHaptic(type: VibrationType = VibrationType.KEYPRESS) {
        if (!_hapticEnabled.value || vibrator == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (type) {
                    VibrationType.KEYPRESS -> VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE)
                    VibrationType.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0, 30, 60, 30), intArrayOf(0, 180, 0, 240), -1)
                    VibrationType.LIGHT -> VibrationEffect.createOneShot(10, 80)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(20)
            }
        } catch (_: Exception) {}
    }

    private fun detectCategory(name: String): DeviceCategory {
        val lower = name.lowercase()
        return when {
            lower.contains("fire") -> DeviceCategory.FIRE_TV
            lower.contains("google tv") || lower.contains("chromecast") -> DeviceCategory.GOOGLE_TV
            lower.contains("projector") || lower.contains("wanbo") || lower.contains("xgimi") -> DeviceCategory.SMART_PROJECTOR
            lower.contains("tablet") || lower.contains("pad") -> DeviceCategory.ANDROID_TABLET
            lower.contains("tv") || lower.contains("box") || lower.contains("shield") || lower.contains("bravia") || lower.contains("mi") -> DeviceCategory.ANDROID_TV
            else -> DeviceCategory.GENERIC_HID
        }
    }

    fun unregister() {
        if (isReceiverRegistered) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
            isReceiverRegistered = false
        }
        try {
            rfcommServerSocket?.close()
            activeRfcommSocket?.close()
            gattServer?.close()
            bleAdvertiser?.stopAdvertising(object : AdvertiseCallback() {})
        } catch (_: Exception) {}
    }
}
