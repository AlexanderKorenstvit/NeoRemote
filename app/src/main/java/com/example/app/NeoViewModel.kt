package com.example.app

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.atv.AtvClient
import com.example.atv.AtvState
import com.example.atv.FoundTv
import com.example.atv.Msg
import com.example.bluetooth.BluetoothRemoteManager
import com.example.localization.AppLanguage
import com.example.model.BluetoothDeviceItem
import com.example.model.ConnectionStatus
import com.example.model.RemoteCommand
import com.example.model.DeviceCategory
import com.example.bluetooth.VerificationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Method { WIFI, BLUETOOTH }

/** One device in the single list. A TV found over Wi-Fi and paired over Bluetooth under the same name is one entry. */
data class UnifiedDevice(
    val key: String,
    val name: String,
    val wifiHost: String?,
    val wifiFound: Boolean,
    val bt: BluetoothDeviceItem?,
    val connected: Boolean,
    val isTv: Boolean,
)

sealed class Conn {
    object None : Conn()
    data class Connecting(val name: String) : Conn()
    data class NeedCode(val name: String, val error: Msg?) : Conn()
    data class Connected(val name: String, val method: Method) : Conn()
    data class Failed(val msg: Msg) : Conn()
}

class NeoViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("neoremote_settings", Context.MODE_PRIVATE)
    val manager = BluetoothRemoteManager(application.applicationContext)
    val atv = AtvClient(application.applicationContext)

    // ---- settings ----
    private val _language = MutableStateFlow(AppLanguage.fromCode(prefs.getString("pref_language", "he")))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()
    fun setLanguage(l: AppLanguage) {
        _language.value = l
        prefs.edit().putString("pref_language", l.code).apply()
    }

    private val _sensitivity = MutableStateFlow(prefs.getFloat("pref_sens", 1.5f))
    val sensitivity: StateFlow<Float> = _sensitivity.asStateFlow()
    fun setSensitivity(v: Float) {
        _sensitivity.value = v
        prefs.edit().putFloat("pref_sens", v).apply()
    }

    val haptic: StateFlow<Boolean> = manager.hapticEnabled
    fun toggleHaptic() = manager.setHapticEnabled(!manager.hapticEnabled.value)

    // ---- device list ----
    val isDiscoverable: StateFlow<Boolean> = manager.isDiscoverable

    val devices: StateFlow<List<UnifiedDevice>> = combine(
        manager.pairedDevices, manager.connectedDevice, atv.found, atv.saved, atv.state
    ) { paired, btConn, found, saved, atvState ->
        buildList(paired, btConn, found, saved, atvState)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    private fun buildList(
        paired: List<BluetoothDeviceItem>,
        btConn: BluetoothDeviceItem?,
        found: List<FoundTv>,
        saved: List<FoundTv>,
        atvState: AtvState,
    ): List<UnifiedDevice> {
        val wifi = LinkedHashMap<String, Pair<FoundTv, Boolean>>() // host -> (tv, isFoundNow)
        saved.forEach { wifi[it.host] = Pair(it, false) }
        found.forEach { wifi[it.host] = Pair(it, true) }
        val btList = (paired + listOfNotNull(btConn)).distinctBy { it.address }
        val usedBt = HashSet<String>()
        val out = ArrayList<UnifiedDevice>()
        val atvHost = (atvState as? AtvState.Connected)?.host
        for ((host, p) in wifi) {
            val (tv, now) = p
            val n = norm(tv.name)
            val match = btList.firstOrNull {
                val b = norm(it.name)
                n.length >= 3 && b.length >= 3 && it.address !in usedBt && (b == n || b.contains(n) || n.contains(b))
            }
            if (match != null) usedBt.add(match.address)
            out.add(
                UnifiedDevice(
                    key = "w:$host", name = tv.name, wifiHost = host, wifiFound = now, bt = match,
                    connected = host == atvHost || (match != null && btConn?.address == match.address),
                    isTv = true
                )
            )
        }
        for (b in btList) {
            if (b.address in usedBt) continue
            val tv = b.category == DeviceCategory.ANDROID_TV || b.category == DeviceCategory.GOOGLE_TV ||
                b.category == DeviceCategory.FIRE_TV || b.category == DeviceCategory.SMART_PROJECTOR
            out.add(
                UnifiedDevice(
                    key = "b:${b.address}", name = b.name, wifiHost = null, wifiFound = false, bt = b,
                    connected = btConn?.address == b.address, isTv = tv
                )
            )
        }
        return out.sortedWith(compareByDescending<UnifiedDevice> { it.connected }.thenByDescending { it.wifiFound }.thenBy { it.name })
    }

    // ---- connection state ----
    val conn: StateFlow<Conn> = combine(
        atv.state, manager.connectionStatus, manager.connectedDevice, manager.verificationState
    ) { a, status, btDev, ver ->
        when {
            a is AtvState.Connected -> Conn.Connected(a.name, Method.WIFI)
            status == ConnectionStatus.CONNECTED && btDev != null -> Conn.Connected(btDev.name, Method.BLUETOOTH)
            a is AtvState.NeedCode -> Conn.NeedCode(a.name, a.error)
            a is AtvState.Connecting -> Conn.Connecting(a.name)
            status == ConnectionStatus.CONNECTING -> Conn.Connecting(pendingBtName ?: "")
            a is AtvState.Failed -> Conn.Failed(a.msg)
            ver is VerificationState.Failed -> Conn.Failed(Msg(ver.reason + ". " + ver.recommendation, ver.reason + ". " + ver.recommendation))
            else -> Conn.None
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Conn.None)

    @Volatile private var pendingBtName: String? = null
    private var fallbackBt: BluetoothDeviceItem? = null

    init {
        // If Wi-Fi fails and the same device is also known over Bluetooth, try Bluetooth once.
        viewModelScope.launch {
            atv.state.collect { st ->
                if (st is AtvState.Failed) {
                    val fb = fallbackBt
                    fallbackBt = null
                    if (fb != null) connectBt(fb)
                }
            }
        }
        atv.startDiscovery()
        // Reconnect to the last Wi-Fi TV at start.
        val last = atv.lastHost
        val lastTv = atv.saved.value.firstOrNull { it.host == last }
        if (lastTv != null) atv.connect(lastTv.host, lastTv.name)
    }

    private fun connectBt(item: BluetoothDeviceItem) {
        pendingBtName = item.name
        manager.connectToDevice(item)
    }

    fun connect(d: UnifiedDevice) {
        clearError()
        val bt = d.bt
        if (d.wifiHost != null) {
            fallbackBt = bt
            atv.connect(d.wifiHost, d.name)
        } else if (bt != null) {
            connectBt(bt)
        }
    }

    fun connectIp(ip: String) {
        clearError()
        fallbackBt = null
        atv.connect(ip, "")
    }

    fun submitCode(code: String) { atv.submitCode(code) }

    fun cancelConnecting() {
        fallbackBt = null
        atv.disconnect()
        manager.cancelConnecting()
    }

    fun clearError() {
        if (atv.state.value is AtvState.Failed) atv.disconnect()
        if (manager.verificationState.value is VerificationState.Failed) manager.cancelConnecting()
    }

    fun disconnect() {
        fallbackBt = null
        atv.disconnect()
        manager.disconnect()
    }

    fun forgetDevice(d: UnifiedDevice) {
        d.wifiHost?.let { atv.forgetTv(it) }
        d.bt?.let { manager.removeDeviceFromHistory(it.address); manager.loadPairedDevices() }
    }

    fun resetBluetooth() = manager.resetConnection()
    fun forgetWifiPairing() = atv.forgetPairing()

    fun refreshBluetooth() = manager.loadPairedDevices()
    fun onPermissionsGranted() = manager.onPermissionsGranted()
    fun hasPermissions() = manager.hasBluetoothPermissions()

    fun phoneName(): String = try {
        manager.bluetoothAdapter?.name ?: "Phone"
    } catch (_: Exception) { "Phone" }

    // ---- sending ----
    fun send(cmd: RemoteCommand) {
        if (atv.isConnected()) {
            manager.triggerHaptic(BluetoothRemoteManager.VibrationType.KEYPRESS)
            atv.send(cmd)
        } else {
            manager.sendCommand(cmd)
        }
    }

    fun sendText(text: String) { if (text.isNotEmpty()) send(RemoteCommand.SendText(text)) }
    fun mouseMove(dx: Float, dy: Float) { val s = _sensitivity.value; manager.sendCommand(RemoteCommand.MouseMove(dx * s, dy * s)) }
    fun mouseClick(left: Boolean) { manager.sendCommand(RemoteCommand.MouseClick(left)) }
    fun mouseScroll(dy: Float) { manager.sendCommand(RemoteCommand.MouseScroll(dy)) }

    override fun onCleared() {
        super.onCleared()
        atv.close()
        manager.unregister()
    }
}
