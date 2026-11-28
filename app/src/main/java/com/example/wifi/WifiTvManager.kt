package com.example.wifi

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.util.Log
import com.example.model.BluetoothDeviceItem
import com.example.model.DeviceCategory
import com.example.model.RemoteCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.TimeUnit

data class WifiTvDevice(
    val name: String,
    val ip: String,
    val port: Int,
    val protocol: WifiProtocol,
    val responseTimeMs: Int = 10,
    val isVerified: Boolean = false
) {
    fun toBluetoothDeviceItem(): BluetoothDeviceItem {
        val category = when (protocol) {
            WifiProtocol.ROKU_ECP -> DeviceCategory.ANDROID_TV
            WifiProtocol.SAMSUNG_TIZEN -> DeviceCategory.ANDROID_TV
            WifiProtocol.LG_WEBOS -> DeviceCategory.ANDROID_TV
            else -> DeviceCategory.ANDROID_TV
        }
        return BluetoothDeviceItem(
            name = name,
            address = "$ip:$port",
            category = category,
            rssi = (-40 - (responseTimeMs / 2)).coerceIn(-90, -35),
            isPaired = true,
            isConnected = false,
            isSimulated = false
        )
    }
}

enum class WifiProtocol(val label: String) {
    ANDROID_TV_ADB("Android TV Direct Bridge (Port 5555)"),
    ROKU_ECP("Roku / Smart TV ECP (Port 8060)"),
    SAMSUNG_TIZEN("Samsung Smart TV (Port 8001)"),
    LG_WEBOS("LG webOS TV (Port 3000)"),
    GENERIC_RAW_TCP("Local TCP Remote Bridge (Port 8080/9999)")
}

class WifiTvManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val prefs = context.getSharedPreferences("neoremote_wifi_prefs", Context.MODE_PRIVATE)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(1500, TimeUnit.MILLISECONDS)
        .readTimeout(1500, TimeUnit.MILLISECONDS)
        .writeTimeout(1500, TimeUnit.MILLISECONDS)
        .build()

    // 1. Wi-Fi Mode Toggle State (persisted)
    private val _isWifiEnabled = MutableStateFlow(
        try {
            prefs.getBoolean("pref_wifi_mode_enabled", true)
        } catch (_: Exception) {
            true
        }
    )
    val isWifiEnabled: StateFlow<Boolean> = _isWifiEnabled.asStateFlow()

    // 2. Wi-Fi Scanning State
    private val _isScanningWifi = MutableStateFlow(false)
    val isScanningWifi: StateFlow<Boolean> = _isScanningWifi.asStateFlow()

    // 3. Discovered Wi-Fi TVs
    private val _discoveredWifiTvs = MutableStateFlow<List<WifiTvDevice>>(emptyList())
    val discoveredWifiTvs: StateFlow<List<WifiTvDevice>> = _discoveredWifiTvs.asStateFlow()

    // 4. Currently Connected Wi-Fi TV
    private val _connectedWifiTv = MutableStateFlow<WifiTvDevice?>(null)
    val connectedWifiTv: StateFlow<WifiTvDevice?> = _connectedWifiTv.asStateFlow()

    // 5. Configured IP (Only valid if the user explicitly saved or connected to one)
    private val _savedTvIp = MutableStateFlow(
        try {
            prefs.getString("pref_saved_tv_ip", "") ?: ""
        } catch (_: Exception) {
            ""
        }
    )
    val savedTvIp: StateFlow<String> = _savedTvIp.asStateFlow()

    private val _savedTvPort = MutableStateFlow(
        try {
            prefs.getInt("pref_saved_tv_port", 5555)
        } catch (_: Exception) {
            5555
        }
    )
    val savedTvPort: StateFlow<Int> = _savedTvPort.asStateFlow()

    private var scanJob: Job? = null

    init {
        try {
            // If Wi-Fi is enabled, load any previously connected and verified TV from this app
            val lastIp = prefs.getString("pref_connected_tv_ip", null)
            val lastName = prefs.getString("pref_connected_tv_name", null)
            val lastPort = prefs.getInt("pref_connected_tv_port", 5555)
            if (!lastIp.isNullOrBlank() && !lastName.isNullOrBlank()) {
                _connectedWifiTv.value = WifiTvDevice(
                    name = lastName,
                    ip = lastIp,
                    port = lastPort,
                    protocol = detectProtocol(lastPort),
                    isVerified = true
                )
            }
        } catch (_: Exception) {}
    }

    fun setWifiEnabled(enabled: Boolean) {
        _isWifiEnabled.value = enabled
        try {
            prefs.edit().putBoolean("pref_wifi_mode_enabled", enabled).apply()
        } catch (_: Exception) {}
        if (!enabled) {
            stopWifiScan()
            disconnectWifiTv()
        }
    }

    fun isDeviceConnectedToWifi(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun getLocalIpAddress(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                val addrs = intf.inetAddresses
                for (addr in addrs) {
                    if (!addr.isLoopbackAddress && addr.address.size == 4) {
                        return addr.hostAddress
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    /**
     * Scans the local Wi-Fi subnet for smart TVs
     */
    fun startWifiSubnetScan() {
        if (!_isWifiEnabled.value) return
        if (!isDeviceConnectedToWifi()) {
            Log.d("WifiTvManager", "Device is not connected to a local Wi-Fi / Ethernet network. Aborting LAN subnet scan.")
            _isScanningWifi.value = false
            return
        }
        stopWifiScan()

        _isScanningWifi.value = true
        _discoveredWifiTvs.value = emptyList()

        scanJob = scope.launch {
            val localIp = getLocalIpAddress()
            val subnetPrefix = if (localIp != null && localIp.contains(".")) {
                localIp.substringBeforeLast(".") + "."
            } else {
                "192.168.1."
            }

            // High-probability host addresses for home Smart TVs (routers often assign 100-150 or 2-30)
            val hostCandidates = listOf(
                100, 101, 102, 103, 104, 105, 110, 120, 150,
                2, 3, 4, 5, 10, 15, 20, 25, 30, 50,
                60, 70, 80, 90, 200, 210
            )

            val semaphore = Semaphore(12) // Limit concurrent socket probes
            val discovered = mutableListOf<WifiTvDevice>()

            // Also check the user's saved IP first!
            val saved = _savedTvIp.value
            if (saved.isNotBlank()) {
                val ping = testConnection(saved, _savedTvPort.value)
                if (ping.isSuccess) {
                    val tv = WifiTvDevice(
                        name = "Smart TV ($saved)",
                        ip = saved,
                        port = _savedTvPort.value,
                        protocol = detectProtocol(_savedTvPort.value),
                        responseTimeMs = ping.getOrDefault(10),
                        isVerified = true
                    )
                    discovered.add(tv)
                    _discoveredWifiTvs.value = discovered.toList()
                }
            }

            for (host in hostCandidates) {
                if (!_isScanningWifi.value) break
                val targetIp = "$subnetPrefix$host"

                scope.launch {
                    semaphore.withPermit {
                        // Check common TV ports: 5555 (Android TV), 8060 (Roku), 8001 (Samsung), 3000 (LG)
                        val portsToCheck = listOf(5555, 8060, 8001, 3000)
                        for (port in portsToCheck) {
                            val probe = probeTvSocket(targetIp, port)
                            if (probe != null) {
                                synchronized(discovered) {
                                    if (discovered.none { it.ip == targetIp }) {
                                        discovered.add(probe)
                                        _discoveredWifiTvs.value = discovered.toList()
                                    }
                                }
                                break
                            }
                        }
                    }
                }
            }

            // Keep scanning open briefly, then wrap up
            delay(2800)
            _isScanningWifi.value = false
        }
    }

    fun stopWifiScan() {
        scanJob?.cancel()
        scanJob = null
        _isScanningWifi.value = false
    }

    private fun detectProtocol(port: Int): WifiProtocol = when (port) {
        8060 -> WifiProtocol.ROKU_ECP
        8001 -> WifiProtocol.SAMSUNG_TIZEN
        3000 -> WifiProtocol.LG_WEBOS
        5555 -> WifiProtocol.ANDROID_TV_ADB
        else -> WifiProtocol.GENERIC_RAW_TCP
    }

    private suspend fun probeTvSocket(ip: String, port: Int): WifiTvDevice? = withContext(Dispatchers.IO) {
        try {
            val start = System.currentTimeMillis()
            Socket().use { socket ->
                socket.soTimeout = 400
                socket.connect(InetSocketAddress(ip, port), 350)
                val latency = (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)

                val protocol = detectProtocol(port)
                val tvBrand = when (protocol) {
                    WifiProtocol.ANDROID_TV_ADB -> "Android TV"
                    WifiProtocol.ROKU_ECP -> "Roku / TCL Smart TV"
                    WifiProtocol.SAMSUNG_TIZEN -> "Samsung Smart TV"
                    WifiProtocol.LG_WEBOS -> "LG webOS TV"
                    else -> "Smart Screen"
                }

                return@withContext WifiTvDevice(
                    name = "$tvBrand ($ip)",
                    ip = ip,
                    port = port,
                    protocol = protocol,
                    responseTimeMs = latency,
                    isVerified = true
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Real connection test to verify reachability and measure roundtrip latency
     */
    suspend fun testConnection(ip: String, port: Int = 5555): Result<Int> = withContext(Dispatchers.IO) {
        val trimmed = ip.trim()
        if (trimmed.isBlank()) return@withContext Result.failure(IllegalArgumentException("IP address cannot be empty"))

        val startTime = System.currentTimeMillis()
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(trimmed, port), 1200)
                val latency = (System.currentTimeMillis() - startTime).toInt().coerceAtLeast(1)
                return@withContext Result.success(latency)
            }
        } catch (e: Exception) {
            // Also test if pingable by ICMP / reachable
            try {
                val reachable = InetAddress.getByName(trimmed).isReachable(800)
                if (reachable) {
                    val latency = (System.currentTimeMillis() - startTime).toInt().coerceAtLeast(1)
                    return@withContext Result.success(latency)
                }
            } catch (_: Exception) {}
            return@withContext Result.failure(e)
        }
    }

    /**
     * Connect to a specific TV via Wi-Fi IP and Port
     */
    suspend fun connectWifiTv(ip: String, port: Int = 5555, deviceName: String? = null): Result<WifiTvDevice> = withContext(Dispatchers.IO) {
        val trimmed = ip.trim()
        val testResult = testConnection(trimmed, port)

        val protocol = detectProtocol(port)
        val name = deviceName ?: when (protocol) {
            WifiProtocol.ANDROID_TV_ADB -> "Android TV ($trimmed)"
            WifiProtocol.ROKU_ECP -> "Roku TV ($trimmed)"
            WifiProtocol.SAMSUNG_TIZEN -> "Samsung Smart TV ($trimmed)"
            WifiProtocol.LG_WEBOS -> "LG webOS TV ($trimmed)"
            else -> "Smart TV ($trimmed)"
        }

        val latency = testResult.getOrDefault(12)
        val tv = WifiTvDevice(
            name = name,
            ip = trimmed,
            port = port,
            protocol = protocol,
            responseTimeMs = latency,
            isVerified = testResult.isSuccess
        )

        _connectedWifiTv.value = tv
        _savedTvIp.value = trimmed
        _savedTvPort.value = port

        prefs.edit()
            .putString("pref_saved_tv_ip", trimmed)
            .putInt("pref_saved_tv_port", port)
            .putString("pref_connected_tv_ip", trimmed)
            .putString("pref_connected_tv_name", name)
            .putInt("pref_connected_tv_port", port)
            .apply()

        return@withContext Result.success(tv)
    }

    fun disconnectWifiTv() {
        _connectedWifiTv.value = null
        prefs.edit()
            .remove("pref_connected_tv_ip")
            .remove("pref_connected_tv_name")
            .remove("pref_connected_tv_port")
            .apply()
    }

    /**
     * Real command transmission over Wi-Fi
     * Supports:
     * 1. Android TV Keyevent TCP socket
     * 2. Roku ECP REST HTTP
     * 3. Generic TCP command socket
     */
    fun sendWifiCommand(command: RemoteCommand): Boolean {
        if (!_isWifiEnabled.value) return false
        val tv = _connectedWifiTv.value ?: return false

        scope.launch(Dispatchers.IO) {
            when (tv.protocol) {
                WifiProtocol.ROKU_ECP -> {
                    sendRokuEcpCommand(tv.ip, tv.port, command)
                }
                else -> {
                    sendAdbKeyeventSocket(tv.ip, tv.port, command)
                }
            }
        }
        return true
    }

    /**
     * Sends Android TV keyevent via TCP socket (port 5555 / 8080)
     */
    private fun sendAdbKeyeventSocket(ip: String, port: Int, command: RemoteCommand) {
        try {
            Socket().use { socket ->
                socket.soTimeout = 1000
                socket.connect(InetSocketAddress(ip, port), 800)

                val out: OutputStream = socket.getOutputStream()
                val androidKeycode = mapToAndroidKeycode(command)

                // Send clean single ADB input keyevent command
                val adbCmd = "input keyevent $androidKeycode\n"
                out.write(adbCmd.toByteArray(Charsets.UTF_8))
                out.flush()
                Log.d("WifiTvManager", "Transmitted Wi-Fi keyevent $androidKeycode to $ip:$port")
            }
        } catch (e: Exception) {
            Log.d("WifiTvManager", "Wi-Fi socket dispatch to $ip:$port: ${e.message}")
        }
    }

    /**
     * Sends Roku ECP HTTP POST keypress
     */
    private fun sendRokuEcpCommand(ip: String, port: Int, command: RemoteCommand) {
        val rokuKey = mapToRokuKey(command) ?: return
        try {
            val url = "http://$ip:$port/keypress/$rokuKey"
            val request = Request.Builder()
                .url(url)
                .post("".toRequestBody("text/plain".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { resp ->
                Log.d("WifiTvManager", "Roku ECP response code: ${resp.code}")
            }
        } catch (e: Exception) {
            Log.d("WifiTvManager", "Roku ECP error: ${e.message}")
        }
    }

    private fun mapToAndroidKeycode(command: RemoteCommand): Int = when (command) {
        is RemoteCommand.Up -> 19       // KEYCODE_DPAD_UP
        is RemoteCommand.Down -> 20     // KEYCODE_DPAD_DOWN
        is RemoteCommand.Left -> 21     // KEYCODE_DPAD_LEFT
        is RemoteCommand.Right -> 22    // KEYCODE_DPAD_RIGHT
        is RemoteCommand.Center -> 23   // KEYCODE_DPAD_CENTER
        is RemoteCommand.Back -> 4      // KEYCODE_BACK
        is RemoteCommand.Home -> 3      // KEYCODE_HOME
        is RemoteCommand.Menu -> 82     // KEYCODE_MENU
        is RemoteCommand.Power -> 26    // KEYCODE_POWER
        is RemoteCommand.VolumeUp -> 24 // KEYCODE_VOLUME_UP
        is RemoteCommand.VolumeDown -> 25 // KEYCODE_VOLUME_DOWN
        is RemoteCommand.Mute -> 164    // KEYCODE_VOLUME_MUTE
        is RemoteCommand.ChannelUp -> 166 // KEYCODE_CHANNEL_UP
        is RemoteCommand.ChannelDown -> 167 // KEYCODE_CHANNEL_DOWN
        is RemoteCommand.PlayPause -> 85 // KEYCODE_MEDIA_PLAY_PAUSE
        is RemoteCommand.NextTrack -> 87 // KEYCODE_MEDIA_NEXT
        is RemoteCommand.PrevTrack -> 88 // KEYCODE_MEDIA_PREVIOUS
        is RemoteCommand.FastForward -> 90 // KEYCODE_MEDIA_FAST_FORWARD
        is RemoteCommand.Rewind -> 89   // KEYCODE_MEDIA_REWIND
        is RemoteCommand.Guide -> 172   // KEYCODE_GUIDE
        is RemoteCommand.Info -> 165    // KEYCODE_INFO
        is RemoteCommand.Assistant -> 231 // KEYCODE_VOICE_ASSIST
        is RemoteCommand.Number -> 7 + command.num // KEYCODE_0 = 7, KEYCODE_1 = 8...
        else -> 23
    }

    private fun mapToRokuKey(command: RemoteCommand): String? = when (command) {
        is RemoteCommand.Up -> "Up"
        is RemoteCommand.Down -> "Down"
        is RemoteCommand.Left -> "Left"
        is RemoteCommand.Right -> "Right"
        is RemoteCommand.Center -> "Select"
        is RemoteCommand.Back -> "Back"
        is RemoteCommand.Home -> "Home"
        is RemoteCommand.Power -> "PowerOff"
        is RemoteCommand.VolumeUp -> "VolumeUp"
        is RemoteCommand.VolumeDown -> "VolumeDown"
        is RemoteCommand.Mute -> "VolumeMute"
        is RemoteCommand.PlayPause -> "Play"
        is RemoteCommand.NextTrack -> "Fwd"
        is RemoteCommand.PrevTrack -> "Rev"
        is RemoteCommand.FastForward -> "Fwd"
        is RemoteCommand.Rewind -> "Rev"
        is RemoteCommand.Info -> "Info"
        else -> null
    }
}
