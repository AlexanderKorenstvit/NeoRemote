package com.example.atv

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.example.model.RemoteCommand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.util.Base64
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.math.BigInteger
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.NoRouteToHostException
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/*
 * Wi-Fi mode: Android TV Remote Protocol v2 (the protocol used by the Google TV phone app).
 * Written from the public protocol description (pairing: polo, port 6467; remote: port 6466,
 * TLS with a client certificate, length-prefixed protobuf). Protocol knowledge follows the
 * Apache-2.0 project tronikos/androidtvremote2 and the MIT project louis49/androidtv-remote;
 * no code was copied, this is an independent Kotlin implementation.
 */

// ---------- minimal protobuf ----------

internal class PbW {
    private val o = ByteArrayOutputStream()
    fun varint(v: Long): PbW {
        var x = v
        while ((x and 0x7FL.inv()) != 0L) {
            o.write(((x and 0x7FL) or 0x80L).toInt())
            x = x ushr 7
        }
        o.write(x.toInt())
        return this
    }
    fun v(f: Int, x: Long): PbW { varint((f shl 3).toLong()); varint(x); return this }
    fun b(f: Int, x: ByteArray): PbW {
        varint(((f shl 3) or 2).toLong()); varint(x.size.toLong()); o.write(x); return this
    }
    fun b(f: Int, x: PbW): PbW = b(f, x.bytes())
    fun s(f: Int, x: String): PbW = b(f, x.toByteArray(Charsets.UTF_8))
    fun bytes(): ByteArray = o.toByteArray()
}

internal class PbField(val num: Int, val wire: Int, val v: Long, val b: ByteArray?)

internal fun parsePb(d: ByteArray): List<PbField> {
    val r = mutableListOf<PbField>()
    var i = 0
    fun rv(): Long {
        var s = 0
        var res = 0L
        while (true) {
            val c = d[i++].toInt() and 0xFF
            res = res or ((c and 0x7F).toLong() shl s)
            if ((c and 0x80) == 0) break
            s += 7
        }
        return res
    }
    try {
        while (i < d.size) {
            val t = rv().toInt()
            val num = t ushr 3
            when (t and 7) {
                0 -> r.add(PbField(num, 0, rv(), null))
                2 -> {
                    val n = rv().toInt()
                    r.add(PbField(num, 2, 0, d.copyOfRange(i, i + n)))
                    i += n
                }
                1 -> i += 8
                5 -> i += 4
                else -> return r
            }
        }
    } catch (e: Exception) {
        // truncated message: return what was parsed
    }
    return r
}

internal fun List<PbField>.fld(n: Int): PbField? = firstOrNull { it.num == n }

private fun readFrame(input: InputStream): ByteArray {
    var len = 0
    var shift = 0
    while (true) {
        val c = input.read()
        if (c < 0) throw EOFException()
        len = len or ((c and 0x7F) shl shift)
        if ((c and 0x80) == 0) break
        shift += 7
    }
    val buf = ByteArray(len)
    var off = 0
    while (off < len) {
        val n = input.read(buf, off, len - off)
        if (n < 0) throw EOFException()
        off += n
    }
    return buf
}

// ---------- identity (client certificate) and TLS ----------

internal class TvIdentity(val key: PrivateKey, val cert: X509Certificate) {
    companion object {
        fun load(ctx: Context): TvIdentity {
            val p = ctx.getSharedPreferences("wifitv", Context.MODE_PRIVATE)
            val k = p.getString("key", null)
            val c = p.getString("cert", null)
            if (k != null && c != null) {
                try {
                    val key = KeyFactory.getInstance("RSA")
                        .generatePrivate(PKCS8EncodedKeySpec(Base64.decode(k, Base64.NO_WRAP)))
                    val cert = CertificateFactory.getInstance("X.509")
                        .generateCertificate(ByteArrayInputStream(Base64.decode(c, Base64.NO_WRAP))) as X509Certificate
                    return TvIdentity(key, cert)
                } catch (e: Exception) {
                    // fall through and create a new one
                }
            }
            val kpg = KeyPairGenerator.getInstance("RSA")
            kpg.initialize(2048)
            val kp = kpg.generateKeyPair()
            val name = X500Name("CN=atvremote")
            val now = System.currentTimeMillis()
            val builder = JcaX509v3CertificateBuilder(
                name, BigInteger.valueOf(1000), Date(now - 86400000L), Date(now + 3650L * 86400000L), name, kp.public
            )
            builder.addExtension(Extension.basicConstraints, false, BasicConstraints(0))
            val signer = JcaContentSignerBuilder("SHA256withRSA").build(kp.private)
            val cert = JcaX509CertificateConverter().getCertificate(builder.build(signer))
            p.edit()
                .putString("key", Base64.encodeToString(kp.private.encoded, Base64.NO_WRAP))
                .putString("cert", Base64.encodeToString(cert.encoded, Base64.NO_WRAP))
                .apply()
            return TvIdentity(kp.private, cert)
        }
    }
}

private fun openTls(id: TvIdentity, host: String, port: Int): SSLSocket {
    val ks = KeyStore.getInstance("PKCS12")
    ks.load(null, null)
    ks.setKeyEntry("c", id.key, CharArray(0), arrayOf(id.cert))
    val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
    kmf.init(ks, CharArray(0))
    val tm = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
        override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
    }
    val sc = SSLContext.getInstance("TLS")
    sc.init(kmf.keyManagers, arrayOf<TrustManager>(tm), null)
    val raw = Socket()
    raw.connect(InetSocketAddress(host, port), 5000)
    val s = sc.socketFactory.createSocket(raw, host, port, true) as SSLSocket
    s.soTimeout = 8000
    s.startHandshake()
    s.soTimeout = 0
    return s
}

private fun unsignedBytes(v: BigInteger): ByteArray {
    val b = v.toByteArray()
    return if (b.size > 1 && b[0] == 0.toByte()) b.copyOfRange(1, b.size) else b
}

// ---------- pairing (port 6467) ----------

internal class PairingSession(
    private val sock: SSLSocket,
    private val id: TvIdentity,
    private val onCode: () -> Unit,
    private val onDone: () -> Unit,
    private val onFail: (Msg) -> Unit,
) {
    private val writer = Executors.newSingleThreadExecutor()
    @Volatile private var finished = false

    private fun base(): PbW = PbW().v(1, 2).v(2, 200)

    private fun send(m: PbW) {
        val body = m.bytes()
        val out = PbW().varint(body.size.toLong()).bytes() + body
        writer.execute {
            try { sock.outputStream.write(out); sock.outputStream.flush() } catch (e: Exception) { fail(Msg("שליחה לטלוויזיה נכשלה", "Sending to the TV failed")) }
        }
    }

    private fun fail(msg: Msg) {
        if (finished) return
        finished = true
        close()
        onFail(msg)
    }

    fun close() {
        try { sock.close() } catch (e: Exception) {}
        writer.shutdown()
    }

    fun start() {
        send(base().b(10, PbW().s(1, "atvremote").s(2, "NeoRemote")))
        Thread {
            try {
                while (!finished) {
                    val f = parsePb(readFrame(sock.inputStream))
                    val status = f.fld(2)?.v ?: 200L
                    if (status != 200L) {
                        fail(if (status == 402L) Msg("הקוד שגוי, נסה שוב", "Wrong code, try again") else Msg("הטלוויזיה דחתה את החיבור (קוד $status)", "The TV refused the connection (code $status)"))
                        return@Thread
                    }
                    when {
                        f.fld(11) != null -> send(
                            base().b(20, PbW().b(1, PbW().v(1, 3).v(2, 6)).v(3, 1))
                        )
                        f.fld(20) != null -> send(
                            base().b(30, PbW().b(1, PbW().v(1, 3).v(2, 6)).v(2, 1))
                        )
                        f.fld(31) != null -> onCode()
                        f.fld(41) != null -> {
                            finished = true
                            close()
                            onDone()
                            return@Thread
                        }
                    }
                }
            } catch (e: Exception) {
                fail(Msg("החיבור לטלוויזיה נסגר באמצע. נסה שוב", "The TV closed the connection midway. Try again"))
            }
        }.start()
    }

    /** Returns an error text, or null when the secret was sent. */
    fun submit(codeIn: String): Msg? {
        val code = codeIn.trim().uppercase()
        if (code.length != 6 || !code.all { it in "0123456789ABCDEF" }) return Msg("הקוד הוא 6 תווים (0-9 ו-A-F)", "The code is 6 characters (0-9 and A-F)")
        return try {
            val cpk = id.cert.publicKey as RSAPublicKey
            val spk = sock.session.peerCertificates[0].publicKey as RSAPublicKey
            val md = MessageDigest.getInstance("SHA-256")
            md.update(unsignedBytes(cpk.modulus))
            md.update(unsignedBytes(cpk.publicExponent))
            md.update(unsignedBytes(spk.modulus))
            md.update(unsignedBytes(spk.publicExponent))
            val tail = ByteArray(2) { i -> code.substring(2 + i * 2, 4 + i * 2).toInt(16).toByte() }
            md.update(tail)
            val h = md.digest()
            if ((h[0].toInt() and 0xFF) != code.substring(0, 2).toInt(16)) {
                Msg("הקוד שגוי, בדוק מול המסך", "Wrong code, check the TV screen")
            } else {
                send(base().b(40, PbW().b(1, h)))
                null
            }
        } catch (e: Exception) {
            Msg("שגיאה בחישוב הקוד: ${e.message}", "Code check error: ${e.message}")
        }
    }
}

// ---------- remote control (port 6466) ----------

internal class RemoteSession(
    private val sock: SSLSocket,
    private val onReady: () -> Unit,
    private val onClosed: () -> Unit,
) {
    private val writer = Executors.newSingleThreadExecutor()
    @Volatile private var closed = false
    private var features = 0L

    private fun send(m: PbW) {
        val body = m.bytes()
        val out = PbW().varint(body.size.toLong()).bytes() + body
        writer.execute {
            try { sock.outputStream.write(out); sock.outputStream.flush() } catch (e: Exception) { close() }
        }
    }

    fun close() {
        if (closed) return
        closed = true
        try { sock.close() } catch (e: Exception) {}
        writer.shutdown()
        onClosed()
    }

    fun start() {
        Thread {
            try {
                while (!closed) {
                    val f = parsePb(readFrame(sock.inputStream))
                    val cfg = f.fld(1)
                    when {
                        cfg != null -> {
                            val supported = parsePb(cfg.b ?: ByteArray(0)).fld(1)?.v ?: 0L
                            features = supported and 611L
                            send(
                                PbW().b(
                                    1,
                                    PbW().v(1, features).b(
                                        2,
                                        PbW().v(3, 1).s(4, "1").s(5, "atvremote").s(6, "1.0.0")
                                    )
                                )
                            )
                        }
                        f.fld(2) != null -> send(PbW().b(2, PbW().v(1, features)))
                        f.fld(8) != null -> {
                            val v1 = parsePb(f.fld(8)!!.b ?: ByteArray(0)).fld(1)?.v ?: 0L
                            send(PbW().b(9, PbW().v(1, v1)))
                        }
                        f.fld(40) != null -> onReady()
                    }
                }
            } catch (e: Exception) {
                close()
            }
        }.start()
    }

    fun key(code: Int, direction: Int = 3) {
        send(PbW().b(10, PbW().v(1, code.toLong()).v(2, direction.toLong())))
    }

    fun launch(link: String) {
        send(PbW().b(90, PbW().s(1, link)))
    }
}

// ---------- client used by the app ----------

data class Msg(val he: String, val en: String, val ru: String = en)

data class FoundTv(val name: String, val host: String)

sealed class AtvState {
    object Idle : AtvState()
    data class Connecting(val name: String) : AtvState()
    data class NeedCode(val name: String, val host: String, val error: Msg? = null) : AtvState()
    data class Connected(val name: String, val host: String) : AtvState()
    data class Failed(val msg: Msg) : AtvState()
}

class AtvClient(private val ctx: Context) {
    private val _state = MutableStateFlow<AtvState>(AtvState.Idle)
    val state: StateFlow<AtvState> = _state.asStateFlow()
    private val _found = MutableStateFlow<List<FoundTv>>(emptyList())
    val found: StateFlow<List<FoundTv>> = _found.asStateFlow()

    private val prefs = ctx.getSharedPreferences("wifitv", Context.MODE_PRIVATE)
    private var identity: TvIdentity? = null
    private var remote: RemoteSession? = null
    private var pairing: PairingSession? = null
    private var attempt = 0

    private var nsd: NsdManager? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private val resolveQueue = ArrayDeque<NsdServiceInfo>()
    private var resolving = false
    private val lock = Any()

    private val _saved = MutableStateFlow<List<FoundTv>>(emptyList())
    val saved: StateFlow<List<FoundTv>> = _saved.asStateFlow()

    init { _saved.value = savedTvs() }

    /** Saved TVs: host to name. */
    fun savedTvs(): List<FoundTv> {
        val raw = prefs.getString("saved", "") ?: ""
        return raw.split("\n").mapNotNull {
            val p = it.split("\t")
            if (p.size == 2 && p[0].isNotBlank()) FoundTv(p[1], p[0]) else null
        }
    }

    private fun saveTv(host: String, name: String) {
        val cur = savedTvs().filter { it.host != host } + FoundTv(name, host)
        prefs.edit().putString("saved", cur.joinToString("\n") { it.host + "\t" + it.name }).putString("lastHost", host).apply()
        _saved.value = cur
    }

    fun forgetTv(host: String) {
        val cur = savedTvs().filter { it.host != host }
        prefs.edit().putString("saved", cur.joinToString("\n") { it.host + "\t" + it.name }).apply()
        _saved.value = cur
    }

    val lastHost: String get() = prefs.getString("lastHost", "") ?: ""

    private fun ident(): TvIdentity {
        identity?.let { return it }
        val i = TvIdentity.load(ctx)
        identity = i
        return i
    }

    /** Clears the client certificate: every TV asks for a new code next time. */
    fun forgetPairing() {
        disconnect()
        prefs.edit().remove("key").remove("cert").apply()
        identity = null
    }

    // --- discovery (mDNS, no permission needed) ---

    fun startDiscovery() {
        if (discovery != null) return
        try {
            val m = ctx.getSystemService(Context.NSD_SERVICE) as NsdManager
            nsd = m
            val l = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(serviceType: String) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) { discovery = null }
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    _found.value = _found.value.filter { it.name != serviceInfo.serviceName }
                }
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    synchronized(lock) { resolveQueue.addLast(serviceInfo) }
                    resolveNext()
                }
            }
            discovery = l
            m.discoverServices("_androidtvremote2._tcp", NsdManager.PROTOCOL_DNS_SD, l)
        } catch (e: Exception) {
            discovery = null
        }
    }

    private fun resolveNext() {
        var next: NsdServiceInfo? = null
        synchronized(lock) {
            if (!resolving) {
                next = resolveQueue.removeFirstOrNull()
                if (next != null) resolving = true
            }
        }
        val si = next ?: return
        try {
            nsd?.resolveService(si, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    synchronized(lock) { resolving = false }
                    resolveNext()
                }
                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    val h = serviceInfo.host?.hostAddress
                    if (h != null && _found.value.none { it.host == h }) {
                        _found.value = _found.value + FoundTv(serviceInfo.serviceName, h)
                    }
                    synchronized(lock) { resolving = false }
                    resolveNext()
                }
            })
        } catch (e: Exception) {
            synchronized(lock) { resolving = false }
        }
    }

    fun stopDiscovery() {
        try { discovery?.let { nsd?.stopServiceDiscovery(it) } } catch (e: Exception) {}
        discovery = null
        synchronized(lock) { resolveQueue.clear(); resolving = false }
    }

    // --- connect / pair ---

    fun connect(host: String, name: String) {
        val h = host.trim()
        if (h.isEmpty()) { _state.value = AtvState.Failed(Msg("הקלד כתובת IP של הטלוויזיה", "Type the TV IP address")); return }
        closeSessions()
        val tvName = if (name.isBlank()) h else name
        _state.value = AtvState.Connecting(tvName)
        val my = ++attempt
        Thread {
            try {
                val id = ident()
                val sock = try {
                    openTls(id, h, 6466)
                } catch (e: Exception) {
                    if (isUnreachable(e)) throw e
                    null
                }
                if (sock != null) {
                    val latch = CountDownLatch(1)
                    val rs = RemoteSession(sock, { latch.countDown() }, {
                        if (attempt == my && _state.value is AtvState.Connected) {
                            _state.value = AtvState.Failed(Msg("החיבור לטלוויזיה נותק", "The TV connection was lost"))
                        }
                    })
                    rs.start()
                    if (latch.await(5, TimeUnit.SECONDS)) {
                        if (attempt != my) { rs.close(); return@Thread }
                        remote = rs
                        saveTv(h, tvName)
                        _state.value = AtvState.Connected(tvName, h)
                        return@Thread
                    } else {
                        rs.close()
                    }
                }
                if (attempt != my) return@Thread
                startPairing(my, id, h, tvName)
            } catch (e: Exception) {
                if (attempt == my) {
                    _state.value = AtvState.Failed(
                        if (isUnreachable(e)) Msg(
                            "לא מצליח להגיע לטלוויזיה ב-$h. בדוק שהיא דלוקה ושהטלפון והטלוויזיה על אותה רשת Wi-Fi",
                            "Cannot reach the TV at $h. Check it is on and both are on the same Wi-Fi"
                        ) else Msg("שגיאה בחיבור: ${e.message ?: e.javaClass.simpleName}", "Connection error: ${e.message ?: e.javaClass.simpleName}")
                    )
                }
            }
        }.start()
    }

    private fun isUnreachable(e: Exception) =
        e is SocketTimeoutException || e is ConnectException || e is NoRouteToHostException || e is UnknownHostException

    private fun startPairing(my: Int, id: TvIdentity, host: String, name: String) {
        val sock = openTls(id, host, 6467)
        val ps = PairingSession(
            sock, id,
            onCode = { if (attempt == my) _state.value = AtvState.NeedCode(name, host) },
            onDone = { if (attempt == my) connect(host, name) },
            onFail = { msg -> if (attempt == my) _state.value = AtvState.Failed(msg) },
        )
        pairing = ps
        ps.start()
    }

    /** Returns an error when the code is malformed or wrong; null when it was sent. */
    fun submitCode(code: String): Msg? {
        val st = _state.value as? AtvState.NeedCode ?: return null
        val err = pairing?.submit(code)
        if (err != null) {
            _state.value = st.copy(error = err)
        } else {
            _state.value = AtvState.Connecting(st.name)
        }
        return err
    }

    // --- sending ---

    fun key(code: Int) { remote?.key(code) }

    fun isConnected(): Boolean = remote != null && _state.value is AtvState.Connected

    fun send(cmd: RemoteCommand): Boolean {
        val r = remote ?: return false
        when (cmd) {
            is RemoteCommand.SendText -> {
                for (ch in cmd.text) {
                    val k = charKey(ch) ?: continue
                    r.key(k.first)
                    if (k.second) { /* shift not sent: letters are sent lower case by the TV text field */ }
                }
                return true
            }
            is RemoteCommand.LaunchApp -> {
                val link = APP_LINKS[cmd.appName.lowercase()] ?: APP_LINKS.entries.firstOrNull { cmd.appName.lowercase().contains(it.key) }?.value
                if (link != null) r.launch(link) else return false
                return true
            }
            is RemoteCommand.MouseMove, is RemoteCommand.MouseClick, is RemoteCommand.MouseScroll -> return false
            else -> {
                val k = KEYS[cmd.id] ?: return false
                r.key(k)
                return true
            }
        }
    }

    private fun charKey(c: Char): Pair<Int, Boolean>? {
        val l = c.lowercaseChar()
        return when {
            l in 'a'..'z' -> Pair(29 + (l - 'a'), c.isUpperCase())
            l in '0'..'9' -> Pair(7 + (l - '0'), false)
            c == ' ' -> Pair(62, false)
            c == '\n' -> Pair(66, false)
            c == '.' -> Pair(56, false)
            c == ',' -> Pair(55, false)
            c == '-' -> Pair(69, false)
            c == '/' -> Pair(76, false)
            c == '@' -> Pair(77, false)
            else -> null
        }
    }

    fun disconnect() {
        attempt++
        closeSessions()
        _state.value = AtvState.Idle
    }

    private fun closeSessions() {
        try { pairing?.close() } catch (e: Exception) {}
        pairing = null
        val r = remote
        remote = null
        try { r?.close() } catch (e: Exception) {}
    }

    fun close() {
        attempt++
        stopDiscovery()
        closeSessions()
    }

    companion object {
        /** RemoteCommand.id to Android key code (Android TV Remote v2 uses Android KeyEvent codes). */
        val KEYS: Map<String, Int> = mapOf(
            "DPAD_UP" to 19, "DPAD_DOWN" to 20, "DPAD_LEFT" to 21, "DPAD_RIGHT" to 22, "DPAD_CENTER" to 23,
            "BACK" to 4, "HOME" to 3, "MENU" to 82, "EXIT" to 4,
            "POWER" to 26, "SLEEP" to 223, "SOURCE" to 178, "HDMI_1" to 243, "HDMI_2" to 244,
            "VOL_UP" to 24, "VOL_DOWN" to 25, "MUTE" to 164,
            "CH_UP" to 166, "CH_DOWN" to 167, "CH_PREV" to 229,
            "PLAY_PAUSE" to 85, "REWIND" to 89, "FAST_FORWARD" to 90, "NEXT" to 87, "PREV" to 88, "STOP" to 86,
            "VOICE" to 219, "SEARCH" to 84,
            "NUM_0" to 7, "NUM_1" to 8, "NUM_2" to 9, "NUM_3" to 10, "NUM_4" to 11, "NUM_5" to 12,
            "NUM_6" to 13, "NUM_7" to 14, "NUM_8" to 15, "NUM_9" to 16, "NUM_DOT" to 56,
            "COLOR_RED" to 183, "COLOR_GREEN" to 184, "COLOR_YELLOW" to 185, "COLOR_BLUE" to 186,
            "INFO" to 165, "GUIDE" to 172, "SUBTITLES" to 175, "AUDIO_TRACK" to 222,
        )
        val APP_LINKS: Map<String, String> = mapOf(
            "youtube" to "https://www.youtube.com",
            "netflix" to "https://www.netflix.com/title.*",
            "prime" to "https://app.primevideo.com",
            "disney" to "https://www.disneyplus.com",
        )
    }
}
