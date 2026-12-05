package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppQosSettings
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.atv.Msg
import com.example.model.BluetoothDeviceItem
import com.example.model.ConnectionStatus
import com.example.model.DeviceCategory
import com.example.model.RemoteCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The phone as a Bluetooth HID keyboard, mouse and media remote (Bluetooth Classic HID Device profile).
 *
 * Deliberately small. The connection logic follows the flow that works in the open-source apps
 * (Atharok BtRemote, GPL-3.0, and raghavk92/Kontroller, Apache-2.0; ideas only, no code copied):
 *  1. register one HID app with a keyboard + mouse + consumer-control descriptor,
 *  2. the host pairs with the phone (phone visible) or the phone pairs with the host (system settings or MAC),
 *  3. the phone calls BluetoothHidDevice.connect(host) for a bonded host.
 * No BLE GATT server, no RFCOMM server, no advertising and no automatic un-pairing: those competed
 * with the HID link or destroyed the pairing the host had just made.
 */
class BluetoothRemoteManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val hidDispatcher = java.util.concurrent.Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _connectedDevice = MutableStateFlow<BluetoothDeviceItem?>(null)
    val connectedDevice: StateFlow<BluetoothDeviceItem?> = _connectedDevice.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BluetoothDeviceItem>>(emptyList())
    val pairedDevices: StateFlow<List<BluetoothDeviceItem>> = _pairedDevices.asStateFlow()

    private val _isDiscoverable = MutableStateFlow(false)
    val isDiscoverable: StateFlow<Boolean> = _isDiscoverable.asStateFlow()

    /** null = still starting, true = HID app registered with the system, false = this phone does not offer the HID device profile. */
    private val _hidReady = MutableStateFlow<Boolean?>(null)
    val hidReady: StateFlow<Boolean?> = _hidReady.asStateFlow()

    private val _failure = MutableStateFlow<Msg?>(null)
    val failure: StateFlow<Msg?> = _failure.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(true)
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    @Volatile private var hidDevice: BluetoothHidDevice? = null
    @Volatile private var host: BluetoothDevice? = null
    @Volatile private var registered = false
    private var profileRequested = false
    private var connectJob: Job? = null
    private var isReceiverRegistered = false
    private var mouseRemX = 0f
    private var mouseRemY = 0f
    private var scrollRem = 0f

    private val prefs = context.getSharedPreferences("neoremote_bt", Context.MODE_PRIVATE)

    // ---------- permissions / setup ----------

    fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun onPermissionsGranted() {
        try {
            registerReceiver()
            setupHid()
            loadPairedDevices()
        } catch (t: Throwable) {
            Log.w(TAG, "onPermissionsGranted: ${t.message}")
        }
    }

    init {
        try {
            registerReceiver()
            if (hasBluetoothPermissions()) {
                setupHid()
                loadPairedDevices()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "init: ${t.message}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun setupHid() {
        val adapter = bluetoothAdapter ?: run { _hidReady.value = false; return }
        if (!hasBluetoothPermissions() || profileRequested) return
        profileRequested = true
        val listener = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                if (profile == BluetoothProfile.HID_DEVICE && proxy is BluetoothHidDevice) {
                    hidDevice = proxy
                    registerHidApp()
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hidDevice = null
                    registered = false
                    profileRequested = false
                }
            }
        }
        val ok = try { adapter.getProfileProxy(context, listener, BluetoothProfile.HID_DEVICE) } catch (e: Exception) { false }
        if (!ok) _hidReady.value = false
        scope.launch {
            delay(6000)
            if (_hidReady.value == null) _hidReady.value = false
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerHidApp() {
        val hid = hidDevice ?: return
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "NeoRemote",
            "Phone remote",
            "NeoRemote",
            BluetoothHidDevice.SUBCLASS1_COMBO,
            HID_DESCRIPTOR
        )
        val qos = BluetoothHidDeviceAppQosSettings(
            BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT, 800, 9, 0, 11250, BluetoothHidDeviceAppQosSettings.MAX
        )
        val callback = object : BluetoothHidDevice.Callback() {
            override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, isRegistered: Boolean) {
                registered = isRegistered
                if (isRegistered) {
                    _hidReady.value = true
                    // a host that was linked when the app registered: bring the link back
                    if (pluggedDevice != null && _connectionStatus.value != ConnectionStatus.CONNECTED) {
                        try { hid.connect(pluggedDevice) } catch (_: Exception) {}
                    }
                }
            }

            override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
                if (device == null) return
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        host = device
                        val item = toItem(device, connected = true)
                        _connectedDevice.value = item
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        _failure.value = null
                        connectJob?.cancel()
                        prefs.edit().putString("last", device.address).apply()
                        triggerHaptic(VibrationType.SUCCESS)
                        loadPairedDevices()
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        if (host?.address == device.address) {
                            host = null
                            _connectedDevice.value = null
                            if (_connectionStatus.value == ConnectionStatus.CONNECTED) _connectionStatus.value = ConnectionStatus.DISCONNECTED
                            loadPairedDevices()
                        }
                    }
                    else -> {}
                }
            }

            override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
                // The host may ask for the current report. Always answer, a silent phone makes some hosts drop the link.
                val h = hidDevice ?: return
                if (device == null) return
                val size = when (id.toInt()) { 1 -> 8; 2 -> 4; 3 -> 2; else -> 0 }
                try {
                    if (size > 0) h.replyReport(device, type, id, ByteArray(size))
                    else h.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID)
                } catch (_: Exception) {}
            }

            override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
                // Keyboard LED state and similar: acknowledge.
                try { if (device != null) hidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS) } catch (_: Exception) {}
            }

            override fun onVirtualCableUnplug(device: BluetoothDevice?) {
                if (device != null && host?.address == device.address) {
                    host = null
                    _connectedDevice.value = null
                    _connectionStatus.value = ConnectionStatus.DISCONNECTED
                }
                loadPairedDevices()
            }
        }
        val ok = try {
            hid.registerApp(sdp, null, qos, ContextCompat.getMainExecutor(context), callback)
        } catch (e: Exception) {
            Log.w(TAG, "registerApp: ${e.message}")
            false
        }
        if (!ok) _hidReady.value = false
    }

    // ---------- receiver ----------

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(c: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_SCAN_MODE_CHANGED -> {
                    val mode = intent.getIntExtra(BluetoothAdapter.EXTRA_SCAN_MODE, BluetoothAdapter.SCAN_MODE_NONE)
                    _isDiscoverable.value = mode == BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    if (bluetoothAdapter?.isEnabled == true) onPermissionsGranted()
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    loadPairedDevices()
                    val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (state == BluetoothDevice.BOND_BONDED && dev != null && isHostCandidate(dev) && connectJob?.isActive != true) {
                        // A host just paired with the phone. Most hosts connect by themselves; if not, connect from here.
                        scope.launch {
                            delay(3500)
                            if (_connectionStatus.value != ConnectionStatus.CONNECTED && connectJob?.isActive != true) {
                                try { if (registered) hidDevice?.connect(dev) } catch (_: Exception) {}
                            }
                        }
                    }
                }
            }
        }
    }

    private fun registerReceiver() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_SCAN_MODE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        isReceiverRegistered = true
        try {
            _isDiscoverable.value = bluetoothAdapter?.scanMode == BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE
        } catch (_: SecurityException) {}
    }

    // ---------- device list ----------

    @SuppressLint("MissingPermission")
    private fun isHostCandidate(d: BluetoothDevice): Boolean {
        val bc = try { d.bluetoothClass } catch (_: Exception) { null } ?: return true
        val major = bc.majorDeviceClass
        if (major == BluetoothClass.Device.Major.PHONE || major == BluetoothClass.Device.Major.WEARABLE ||
            major == BluetoothClass.Device.Major.HEALTH || major == BluetoothClass.Device.Major.TOY
        ) return false
        return when (bc.deviceClass) {
            BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
            BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE,
            BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
            BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
            BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO,
            BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO,
            BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO -> false
            else -> true
        }
    }

    @SuppressLint("MissingPermission")
    private fun toItem(d: BluetoothDevice, connected: Boolean = false): BluetoothDeviceItem {
        val name = try { d.name } catch (_: Exception) { null } ?: d.address
        return BluetoothDeviceItem(
            name = name, address = d.address, category = detectCategory(name),
            isPaired = true, isConnected = connected, isSimulated = false
        )
    }

    @SuppressLint("MissingPermission")
    fun loadPairedDevices() {
        val adapter = bluetoothAdapter ?: return
        if (!hasBluetoothPermissions()) return
        try {
            val connAddr = host?.address
            val list = adapter.bondedDevices.filter { isHostCandidate(it) }.map { toItem(it, it.address == connAddr) }
            _pairedDevices.value = list
        } catch (e: Exception) {
            Log.w(TAG, "loadPairedDevices: ${e.message}")
        }
    }

    /** Un-pair a host (used by "remove device"). */
    @SuppressLint("MissingPermission")
    fun removeDeviceFromHistory(address: String) {
        try {
            val d = bluetoothAdapter?.getRemoteDevice(address) ?: return
            if (host?.address == address) disconnect()
            d.javaClass.getMethod("removeBond").invoke(d)
        } catch (e: Throwable) {
            Log.w(TAG, "removeBond: ${e.message}")
        }
        loadPairedDevices()
    }

    fun clearFailure() { _failure.value = null }

    // ---------- connecting ----------

    fun cancelConnecting() {
        connectJob?.cancel()
        connectJob = null
        if (_connectionStatus.value == ConnectionStatus.CONNECTING) _connectionStatus.value = ConnectionStatus.DISCONNECTED
    }

    fun connectToDevice(device: BluetoothDeviceItem) = connectToHost(device.address, device.name)

    /** Pair and connect to a host by its Bluetooth address (a TV that is not visible, as in BtRemote). */
    fun pairByAddress(mac: String) {
        val a = mac.trim().uppercase()
        if (!BluetoothAdapter.checkBluetoothAddress(a)) {
            _failure.value = Msg(
                "כתובת Bluetooth לא תקינה. הפורמט: AA:BB:CC:DD:EE:FF",
                "Invalid Bluetooth address. Format: AA:BB:CC:DD:EE:FF",
                "Неверный адрес Bluetooth. Формат: AA:BB:CC:DD:EE:FF"
            )
            return
        }
        connectToHost(a, a)
    }

    private fun fail(m: Msg) {
        _failure.value = m
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
    }

    @SuppressLint("MissingPermission")
    private fun connectToHost(address: String, name: String) {
        connectJob?.cancel()
        connectJob = scope.launch {
            _failure.value = null
            val adapter = bluetoothAdapter
            if (adapter == null || !hasBluetoothPermissions() || !adapter.isEnabled) {
                fail(Msg("Bluetooth כבוי או שחסרה הרשאה", "Bluetooth is off or a permission is missing", "Bluetooth выключен или нет разрешения"))
                return@launch
            }
            setupHid()
            _connectionStatus.value = ConnectionStatus.CONNECTING
            val dev = try { adapter.getRemoteDevice(address) } catch (e: Exception) {
                fail(Msg("כתובת לא תקינה", "Invalid address", "Неверный адрес")); return@launch
            }
            // 1. bond (pair) from the phone if needed
            if (dev.bondState != BluetoothDevice.BOND_BONDED) {
                try { if (adapter.isDiscovering) adapter.cancelDiscovery() } catch (_: Exception) {}
                if (!dev.createBond()) {
                    fail(Msg(
                        "לא הצלחתי להתחיל צימוד. הצמד דרך הגדרות ה-Bluetooth של הטלפון ואז חזור לכאן.",
                        "Could not start pairing. Pair in the phone's Bluetooth settings, then come back here.",
                        "Не удалось начать сопряжение. Сопрягите в настройках Bluetooth телефона и вернитесь."
                    ))
                    return@launch
                }
                var waited = 0
                var sawBonding = false
                while (waited < 60000) {
                    delay(500); waited += 500
                    val st = dev.bondState
                    if (st == BluetoothDevice.BOND_BONDED) break
                    if (st == BluetoothDevice.BOND_BONDING) sawBonding = true
                    if (st == BluetoothDevice.BOND_NONE && (sawBonding || waited >= 10000)) break
                }
                if (dev.bondState != BluetoothDevice.BOND_BONDED) {
                    fail(Msg(
                        "הצימוד לא הושלם. ודא שהמכשיר במצב צימוד (בטלוויזיה: הגדרות, Bluetooth), אשר את הקוד בשני המכשירים, או הצמד מהמכשיר השני: הטלפון גלוי.",
                        "Pairing did not finish. Put the device in pairing mode (on a TV: Settings, Bluetooth), confirm the code on both, or pair from the other device: the phone is visible.",
                        "Сопряжение не завершено. Включите режим сопряжения на устройстве (на ТВ: Настройки, Bluetooth), подтвердите код на обоих или сопрягите с другого устройства: телефон виден."
                    ))
                    return@launch
                }
                loadPairedDevices()
            }
            // 2. the HID app must be registered
            var w = 0
            while (w < 5000 && !registered && _hidReady.value != false) { delay(250); w += 250 }
            if (!registered) {
                fail(hidMissingMsg())
                return@launch
            }
            // 3. HID connect
            val h = hidDevice
            if (h == null) { fail(hidMissingMsg()); return@launch }
            if (h.getConnectionState(dev) == BluetoothProfile.STATE_CONNECTED) {
                host = dev
                _connectedDevice.value = toItem(dev, true)
                _connectionStatus.value = ConnectionStatus.CONNECTED
                return@launch
            }
            h.connect(dev)
            var waited = 0
            var retried = false
            while (waited < 14000 && _connectionStatus.value != ConnectionStatus.CONNECTED) {
                delay(250); waited += 250
                if (!retried && waited >= 6000) { retried = true; try { h.connect(dev) } catch (_: Exception) {} }
            }
            if (_connectionStatus.value != ConnectionStatus.CONNECTED) {
                fail(Msg(
                    "הצימוד קיים אבל המכשיר לא קיבל את חיבור המקלדת. במכשיר השני פתח את הגדרות ה-Bluetooth ולחץ התחבר ליד הטלפון. אם זה לא עוזר: הסר את הטלפון ברשימת המכשיר השני, הסר את המכשיר כאן (לחיצה ארוכה) והצמד מחדש. בטלוויזיות ישנות אין תמיכה במקלדת Bluetooth, ושם Wi-Fi עדיף.",
                    "Paired, but the device did not accept the Bluetooth keyboard link. On the other device open Bluetooth settings and tap connect next to the phone. If that does not help: remove the phone in the other device's list, remove the device here (long press) and pair again. Some older TVs do not support Bluetooth keyboards; use Wi-Fi there.",
                    "Сопряжено, но устройство не приняло связь как клавиатура. На другом устройстве откройте настройки Bluetooth и нажмите подключить рядом с телефоном. Если не помогает: удалите телефон в списке другого устройства, удалите устройство здесь (долгое нажатие) и сопрягите заново. Старые ТВ могут не поддерживать клавиатуры Bluetooth, там лучше Wi-Fi."
                ))
            }
        }
    }

    private fun hidMissingMsg() = Msg(
        "בטלפון הזה פרופיל ה-HID של Bluetooth לא זמין. בדוק באפשרויות מפתח: 'השבת פרופיל HID של Bluetooth' (או שם דומה) והפעל מחדש את הטלפון. אצל חלק מהיצרנים הפרופיל חסום לגמרי, ואז Wi-Fi הוא הדרך.",
        "The Bluetooth HID profile is not available on this phone. Check Developer options for 'Disable Bluetooth HID Device Profile' (or similar), turn it off and restart the phone. Some makers block it completely; use Wi-Fi then.",
        "Профиль HID Bluetooth недоступен на этом телефоне. Проверьте в параметрах разработчика пункт про отключение профиля HID Bluetooth, выключите его и перезагрузите телефон. У некоторых производителей он заблокирован, тогда используйте Wi-Fi."
    )

    @SuppressLint("MissingPermission")
    fun disconnect() {
        val d = host
        try { if (d != null) hidDevice?.disconnect(d) } catch (_: Exception) {}
        host = null
        _connectedDevice.value = null
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
    }

    /** Re-registers the HID app (use after the host forgot the phone or the link is stuck). */
    @SuppressLint("MissingPermission")
    fun resetConnection() {
        connectJob?.cancel()
        disconnect()
        _failure.value = null
        scope.launch {
            try { hidDevice?.unregisterApp() } catch (_: Exception) {}
            registered = false
            delay(700)
            if (hidDevice != null) registerHidApp() else { profileRequested = false; setupHid() }
            loadPairedDevices()
        }
    }

    // ---------- sending ----------

    fun sendCommand(command: RemoteCommand) {
        val hid = hidDevice ?: return
        val dev = host ?: return
        val pointer = command is RemoteCommand.MouseMove || command is RemoteCommand.MouseScroll
        if (!pointer) triggerHaptic(VibrationType.KEYPRESS)
        scope.launch(hidDispatcher) {
            try {
                when (command) {
                    is RemoteCommand.Up -> key(hid, dev, 0x52)
                    is RemoteCommand.Down -> key(hid, dev, 0x51)
                    is RemoteCommand.Left -> key(hid, dev, 0x50)
                    is RemoteCommand.Right -> key(hid, dev, 0x4F)
                    is RemoteCommand.Center -> key(hid, dev, 0x28)
                    is RemoteCommand.Back -> consumer(hid, dev, 0x0224)
                    is RemoteCommand.Home -> consumer(hid, dev, 0x0223)
                    is RemoteCommand.Menu -> consumer(hid, dev, 0x0040)
                    is RemoteCommand.Exit -> consumer(hid, dev, 0x0224)
                    is RemoteCommand.Power -> consumer(hid, dev, 0x0030)
                    is RemoteCommand.Sleep -> consumer(hid, dev, 0x0032)
                    is RemoteCommand.VolumeUp -> consumer(hid, dev, 0x00E9)
                    is RemoteCommand.VolumeDown -> consumer(hid, dev, 0x00EA)
                    is RemoteCommand.Mute -> consumer(hid, dev, 0x00E2)
                    is RemoteCommand.ChannelUp -> consumer(hid, dev, 0x009C)
                    is RemoteCommand.ChannelDown -> consumer(hid, dev, 0x009D)
                    is RemoteCommand.PlayPause -> consumer(hid, dev, 0x00CD)
                    is RemoteCommand.Stop -> consumer(hid, dev, 0x00B7)
                    is RemoteCommand.NextTrack -> consumer(hid, dev, 0x00B5)
                    is RemoteCommand.PrevTrack -> consumer(hid, dev, 0x00B6)
                    is RemoteCommand.FastForward -> consumer(hid, dev, 0x00B3)
                    is RemoteCommand.Rewind -> consumer(hid, dev, 0x00B4)
                    is RemoteCommand.Guide -> consumer(hid, dev, 0x008D)
                    is RemoteCommand.Search -> consumer(hid, dev, 0x0221)
                    is RemoteCommand.Assistant -> consumer(hid, dev, 0x0221)
                    is RemoteCommand.Number -> key(hid, dev, command.hidUsageCode)
                    is RemoteCommand.Dot -> key(hid, dev, 0x37)
                    is RemoteCommand.SendText -> typeText(hid, dev, command.text)
                    is RemoteCommand.MouseMove -> {
                        var fx = command.dx + mouseRemX
                        var fy = command.dy + mouseRemY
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
                        val mask = (if (command.isLeft) 1 else 2).toByte()
                        hid.sendReport(dev, 2, byteArrayOf(mask, 0, 0, 0))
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
                Log.w(TAG, "send: ${e.message}")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun key(hid: BluetoothHidDevice, dev: BluetoothDevice, usage: Int, modifier: Int = 0) {
        hid.sendReport(dev, 1, byteArrayOf(modifier.toByte(), 0, usage.toByte(), 0, 0, 0, 0, 0))
        delay(20)
        hid.sendReport(dev, 1, ByteArray(8))
        delay(10)
    }

    @SuppressLint("MissingPermission")
    private suspend fun consumer(hid: BluetoothHidDevice, dev: BluetoothDevice, code: Int) {
        hid.sendReport(dev, 3, byteArrayOf((code and 0xFF).toByte(), ((code shr 8) and 0xFF).toByte()))
        delay(25)
        hid.sendReport(dev, 3, byteArrayOf(0, 0))
    }

    private suspend fun typeText(hid: BluetoothHidDevice, dev: BluetoothDevice, text: String) {
        for (ch in text) {
            val l = ch.lowercaseChar()
            val shift = if (ch.isUpperCase()) 0x02 else 0
            val usage = when {
                l in 'a'..'z' -> 0x04 + (l - 'a')
                l in '1'..'9' -> 0x1E + (l - '1')
                l == '0' -> 0x27
                ch == ' ' -> 0x2C
                ch == '\n' -> 0x28
                ch == '.' -> 0x37
                ch == ',' -> 0x36
                ch == '-' -> 0x2D
                ch == '/' -> 0x38
                ch == '@' -> 0x1F
                else -> -1
            }
            val mod = if (ch == '@') 0x02 else shift
            if (usage >= 0) key(hid, dev, usage, mod)
        }
    }

    // ---------- feedback ----------

    fun setHapticEnabled(enabled: Boolean) { _hapticEnabled.value = enabled }

    enum class VibrationType { KEYPRESS, SUCCESS, LIGHT }

    fun triggerHaptic(type: VibrationType = VibrationType.KEYPRESS) {
        val v = vibrator ?: return
        if (!_hapticEnabled.value) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (type) {
                    VibrationType.KEYPRESS -> VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE)
                    VibrationType.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0, 30, 60, 30), intArrayOf(0, 180, 0, 240), -1)
                    VibrationType.LIGHT -> VibrationEffect.createOneShot(10, 80)
                }
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(20)
            }
        } catch (_: Exception) {}
    }

    private fun detectCategory(name: String): DeviceCategory {
        val lower = name.lowercase()
        return when {
            lower.contains("fire") -> DeviceCategory.FIRE_TV
            lower.contains("google tv") || lower.contains("chromecast") -> DeviceCategory.GOOGLE_TV
            lower.contains("projector") || lower.contains("xgimi") -> DeviceCategory.SMART_PROJECTOR
            lower.contains("tablet") || lower.contains("pad") -> DeviceCategory.ANDROID_TABLET
            lower.contains("tv") || lower.contains("box") || lower.contains("shield") || lower.contains("bravia") -> DeviceCategory.ANDROID_TV
            else -> DeviceCategory.GENERIC_HID
        }
    }

    @SuppressLint("MissingPermission")
    fun unregister() {
        if (isReceiverRegistered) {
            try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
            isReceiverRegistered = false
        }
        try { hidDevice?.unregisterApp() } catch (_: Exception) {}
        try { hidDevice?.let { bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, it) } } catch (_: Exception) {}
        hidDevice = null
    }

    companion object {
        private const val TAG = "BluetoothRemote"

        /** Keyboard (report 1, 8 bytes), mouse (report 2, 4 bytes), consumer control (report 3, 2 bytes). */
        private val HID_DESCRIPTOR: ByteArray = intArrayOf(
            0x05, 0x01, 0x09, 0x06, 0xA1, 0x01, 0x85, 0x01, 0x05, 0x07, 0x19, 0xE0, 0x29, 0xE7, 0x15, 0x00,
            0x25, 0x01, 0x75, 0x01, 0x95, 0x08, 0x81, 0x02, 0x95, 0x01, 0x75, 0x08, 0x81, 0x01,
            0x95, 0x05, 0x75, 0x01, 0x05, 0x08, 0x19, 0x01, 0x29, 0x05, 0x91, 0x02, 0x95, 0x01, 0x75, 0x03, 0x91, 0x01,
            0x95, 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65, 0x05, 0x07, 0x19, 0x00, 0x29, 0x65, 0x81, 0x00, 0xC0,
            0x05, 0x01, 0x09, 0x02, 0xA1, 0x01, 0x85, 0x02, 0x09, 0x01, 0xA1, 0x00, 0x05, 0x09, 0x19, 0x01,
            0x29, 0x03, 0x15, 0x00, 0x25, 0x01, 0x95, 0x03, 0x75, 0x01, 0x81, 0x02, 0x95, 0x01, 0x75, 0x05,
            0x81, 0x01, 0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38, 0x15, 0x81, 0x25, 0x7F, 0x75, 0x08,
            0x95, 0x03, 0x81, 0x06, 0xC0, 0xC0,
            0x05, 0x0C, 0x09, 0x01, 0xA1, 0x01, 0x85, 0x03, 0x15, 0x00, 0x26, 0xFF, 0x03, 0x19, 0x00,
            0x2A, 0xFF, 0x03, 0x75, 0x10, 0x95, 0x01, 0x81, 0x00, 0xC0
        ).map { it.toByte() }.toByteArray()
    }
}
