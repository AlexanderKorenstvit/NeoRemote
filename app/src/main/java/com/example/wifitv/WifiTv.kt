package com.example.wifitv

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Handler
import android.os.Looper
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
    private val onFail: (String) -> Unit,
) {
    private val writer = Executors.newSingleThreadExecutor()
    @Volatile private var finished = false

    private fun base(): PbW = PbW().v(1, 2).v(2, 200)

    private fun send(m: PbW) {
        val body = m.bytes()
        val out = PbW().varint(body.size.toLong()).bytes() + body
        writer.execute {
            try { sock.outputStream.write(out); sock.outputStream.flush() } catch (e: Exception) { fail("שליחה לטלוויזיה נכשלה") }
        }
    }

    private fun fail(msg: String) {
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
                        fail(if (status == 402L) "הקוד שגוי, נסה שוב" else "הטלוויזיה דחתה את החיבור (קוד $status)")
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
                fail("החיבור לטלוויזיה נסגר לפני שהסתיים החיבור. נסה שוב")
            }
        }.start()
    }

    /** Returns an error text, or null when the secret was sent. */
    fun submit(codeIn: String): String? {
        val code = codeIn.trim().uppercase()
        if (code.length != 6 || !code.all { it in "0123456789ABCDEF" }) return "הקוד הוא 6 תווים (0-9 ו-A-F)"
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
                "הקוד שגוי, בדוק מול המסך"
            } else {
                send(base().b(40, PbW().b(1, h)))
                null
            }
        } catch (e: Exception) {
            "שגיאה בחישוב הקוד: ${e.message}"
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

// ---------- controller used by the UI ----------

data class FoundTv(val name: String, val host: String)

enum class WifiStep { FIND, CONNECTING, CODE, REMOTE }

class WifiTvController(private val ctx: Context) {
    var step by mutableStateOf(WifiStep.FIND)
    var message by mutableStateOf<String?>(null)
    var tvName by mutableStateOf("")
    var busyText by mutableStateOf("")
    val found = mutableStateListOf<FoundTv>()

    private val main = Handler(Looper.getMainLooper())
    private val prefs = ctx.getSharedPreferences("wifitv", Context.MODE_PRIVATE)
    private var identity: TvIdentity? = null
    private var remote: RemoteSession? = null
    private var pairing: PairingSession? = null
    private var currentHost = ""
    private var attempt = 0

    private var nsd: NsdManager? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private val resolveQueue = ArrayDeque<NsdServiceInfo>()
    private var resolving = false

    val lastHost: String get() = prefs.getString("lastHost", "") ?: ""
    val lastName: String get() = prefs.getString("lastName", "") ?: ""

    private fun ui(block: () -> Unit) { main.post(block) }

    private fun ident(): TvIdentity {
        identity?.let { return it }
        val i = TvIdentity.load(ctx)
        identity = i
        return i
    }

    // --- discovery ---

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
                    ui { found.removeAll { it.name == serviceInfo.serviceName } }
                }
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    ui { resolveQueue.addLast(serviceInfo); resolveNext() }
                }
            }
            discovery = l
            m.discoverServices("_androidtvremote2._tcp", NsdManager.PROTOCOL_DNS_SD, l)
        } catch (e: Exception) {
            discovery = null
        }
    }

    private fun resolveNext() {
        if (resolving) return
        val si = resolveQueue.removeFirstOrNull() ?: return
        resolving = true
        try {
            nsd?.resolveService(si, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    ui { resolving = false; resolveNext() }
                }
                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    val h = serviceInfo.host?.hostAddress
                    ui {
                        if (h != null && found.none { it.host == h }) found.add(FoundTv(serviceInfo.serviceName, h))
                        resolving = false
                        resolveNext()
                    }
                }
            })
        } catch (e: Exception) {
            resolving = false
        }
    }

    fun stopDiscovery() {
        try { discovery?.let { nsd?.stopServiceDiscovery(it) } } catch (e: Exception) {}
        discovery = null
        resolveQueue.clear()
        resolving = false
    }

    // --- connect / pair ---

    fun connect(host: String, name: String) {
        val h = host.trim()
        if (h.isEmpty()) { message = "הקלד כתובת IP של הטלוויזיה"; return }
        closeSessions()
        currentHost = h
        tvName = if (name.isBlank()) h else name
        message = null
        busyText = "מתחבר ל-$tvName..."
        step = WifiStep.CONNECTING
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
                var ok = false
                if (sock != null) {
                    val latch = CountDownLatch(1)
                    val rs = RemoteSession(sock, { latch.countDown() }, {
                        ui { if (attempt == my && step == WifiStep.REMOTE) { step = WifiStep.FIND; message = "החיבור לטלוויזיה נותק. בחר אותה שוב" } }
                    })
                    rs.start()
                    ok = latch.await(5, TimeUnit.SECONDS)
                    if (ok) {
                        remote = rs
                        prefs.edit().putString("lastHost", h).putString("lastName", tvName).apply()
                        ui { if (attempt == my) { step = WifiStep.REMOTE; message = null } }
                        return@Thread
                    } else {
                        rs.close()
                    }
                }
                startPairing(my, id, h)
            } catch (e: Exception) {
                ui {
                    if (attempt == my) {
                        step = WifiStep.FIND
                        message = if (isUnreachable(e)) "לא מצליח להגיע לטלוויזיה ב-$h. בדוק שהטלפון והטלוויזיה על אותה רשת Wi-Fi והטלוויזיה דלוקה"
                        else "שגיאה בחיבור: ${e.message ?: e.javaClass.simpleName}"
                    }
                }
            }
        }.start()
    }

    private fun isUnreachable(e: Exception) =
        e is SocketTimeoutException || e is ConnectException || e is NoRouteToHostException || e is UnknownHostException

    private fun startPairing(my: Int, id: TvIdentity, host: String) {
        val sock = openTls(id, host, 6467)
        val ps = PairingSession(
            sock, id,
            onCode = { ui { if (attempt == my) { step = WifiStep.CODE; message = null } } },
            onDone = { ui { if (attempt == my) { connect(host, tvName) } } },
            onFail = { msg -> ui { if (attempt == my) { step = WifiStep.FIND; message = msg } } },
        )
        pairing = ps
        ps.start()
    }

    fun submitCode(code: String) {
        val err = pairing?.submit(code)
        if (err != null) message = err else { message = null; busyText = "בודק את הקוד..."; step = WifiStep.CONNECTING }
    }

    fun key(code: Int) { remote?.key(code) }

    fun launchApp(link: String) { remote?.launch(link) }

    fun disconnect() {
        attempt++
        closeSessions()
        step = WifiStep.FIND
        message = null
    }

    fun cancel() { disconnect() }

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
}
