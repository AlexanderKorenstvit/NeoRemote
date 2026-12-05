package com.example.app

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.atv.Msg
import com.example.localization.AppLanguage
import com.example.model.RemoteCommand
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Bg = Color(0xFFF6F7FB)
private val Ink = Color(0xFF1B1F2E)
private val Muted = Color(0xFF7B8194)
private val Accent = Color(0xFF4E5DF0)
private val AccentSoft = Color(0xFFEEF0FF)
private val Green = Color(0xFF2F9E7C)
private val GreenSoft = Color(0xFFEEFAF5)
private val Danger = Color(0xFFE5484D)
private val DangerSoft = Color(0xFFFDEDEE)
private val Field = Color(0xFFF1F3FA)
private val White = Color.White
private val ShadowC = Color(0xFF2A3560)

private class Tx(val lang: AppLanguage) {
    fun t(he: String, ru: String, en: String): String = when (lang) {
        AppLanguage.HEBREW -> he
        AppLanguage.RUSSIAN -> ru
        else -> en
    }
    fun m(m: Msg): String = when (lang) {
        AppLanguage.HEBREW -> m.he
        AppLanguage.RUSSIAN -> m.ru
        else -> m.en
    }
}

@Composable
fun NeoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(primary = Accent, background = Bg, surface = White, onSurface = Ink, onBackground = Ink),
        content = content
    )
}

private enum class Sheet { KEYBOARD, NUMBERS, MEDIA, TOUCHPAD }

/** A round or rounded button. Fires on press, and repeats while held when [repeat] is true. */
@Composable
private fun KeyBtn(
    modifier: Modifier,
    shape: Shape = CircleShape,
    container: Color = White,
    pressedColor: Color = Color(0xFFE3E6F5),
    flat: Boolean = false,
    repeat: Boolean = false,
    onFire: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val cb by rememberUpdatedState(onFire)
    val base = if (flat) modifier else modifier.shadow(if (pressed) 1.dp else 6.dp, shape, ambientColor = ShadowC, spotColor = ShadowC)
    Box(
        base
            .clip(shape)
            .background(if (pressed) pressedColor else container)
            .pointerInput(repeat) {
                detectTapGestures(onPress = {
                    pressed = true
                    cb()
                    val job = if (repeat) scope.launch {
                        delay(450)
                        while (true) { cb(); delay(90) }
                    } else null
                    try { awaitRelease() } finally { job?.cancel(); pressed = false }
                })
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun IconKey(icon: ImageVector, size: Dp, tint: Color = Color(0xFF4A5170), repeat: Boolean = false, onFire: () -> Unit) {
    KeyBtn(Modifier.size(size), repeat = repeat, onFire = onFire) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
fun NeoApp(vm: NeoViewModel, onMakeVisible: () -> Unit) {
    val lang by vm.language.collectAsState()
    val tx = remember(lang) { Tx(lang) }
    val devices by vm.devices.collectAsState()
    val conn by vm.conn.collectAsState()
    val visible by vm.isDiscoverable.collectAsState()
    val haptic by vm.haptic.collectAsState()
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var showIp by remember { mutableStateOf(false) }
    var forget by remember { mutableStateOf<UnifiedDevice?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var showBt by remember { mutableStateOf(false) }
    val hidReady by vm.hidReady.collectAsState()

    val connected = conn as? Conn.Connected
    val isBt = connected?.method == Method.BLUETOOTH
    val isWifi = connected?.method == Method.WIFI

    Box(Modifier.fillMaxSize().background(Bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // top bar
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    IconKey(Icons.Filled.Settings, 44.dp) { menuOpen = true }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        Text(tx.t("שפה", "Язык", "Language"), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Muted, fontSize = 12.sp)
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLanguage.values().forEach { l ->
                                val on = l == lang
                                Box(
                                    Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) Accent else Field)
                                        .pointerInput(l) { detectTapGestures(onTap = { vm.setLanguage(l) }) }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) { Text(l.nativeName, color = if (on) White else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                        DropdownMenuItem(
                            text = { Text(tx.t("רטט בלחיצה", "Вибрация", "Vibration")) },
                            trailingIcon = { Switch(checked = haptic, onCheckedChange = { vm.toggleHaptic() }) },
                            onClick = { vm.toggleHaptic() }
                        )
                        DropdownMenuItem(
                            text = { Text(tx.t("תיקון Bluetooth (שכח זיווג ישן)", "Исправить Bluetooth (сброс)", "Fix Bluetooth (reset)")) },
                            onClick = { menuOpen = false; vm.resetBluetooth() }
                        )
                        DropdownMenuItem(
                            text = { Text(tx.t("איפוס זיווג Wi-Fi (קוד חדש)", "Сбросить пару Wi-Fi (новый код)", "Reset Wi-Fi pairing (new code)")) },
                            onClick = { menuOpen = false; vm.forgetWifiPairing() }
                        )
                        Text("NeoRemote v${BuildConfig.VERSION_NAME}", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Muted, fontSize = 11.sp)
                    }
                }
                Text("NeoRemote", color = Color(0xFF4A5170), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                IconKey(Icons.Filled.PowerSettingsNew, 44.dp, tint = Danger) { vm.send(RemoteCommand.Power) }
            }

            // one device row
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                devices.forEach { d -> DeviceChip(d, tx, onTap = { vm.connect(d) }, onLong = { forget = d }) }
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(White)
                        .pointerInput(Unit) { detectTapGestures(onTap = { showIp = true }) },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Add, null, tint = Muted, modifier = Modifier.size(20.dp)) }
            }

            // status
            StatusCard(vm, tx, conn, visible, devices.isEmpty(), hidReady, onMakeVisible, onBluetooth = { showBt = true })

            // remote
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val dpad = minOf(maxWidth * 0.68f, maxHeight - 190.dp, 270.dp).coerceAtLeast(150.dp)
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).alpha(if (connected != null) 1f else 0.45f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    DPad(dpad) { vm.send(it) }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        IconKey(Icons.AutoMirrored.Filled.ArrowBack, 52.dp) { vm.send(RemoteCommand.Back) }
                        IconKey(Icons.Filled.Home, 52.dp) { vm.send(RemoteCommand.Home) }
                        IconKey(Icons.Filled.Menu, 52.dp) { vm.send(RemoteCommand.Menu) }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Rocker(tx.t("ווליום", "Громкость", "Volume"), 82.dp, { vm.send(RemoteCommand.VolumeUp) }, { vm.send(RemoteCommand.VolumeDown) })
                        IconKey(Icons.AutoMirrored.Filled.VolumeOff, 46.dp) { vm.send(RemoteCommand.Mute) }
                        Rocker(tx.t("ערוץ", "Канал", "Channel"), 82.dp, { vm.send(RemoteCommand.ChannelUp) }, { vm.send(RemoteCommand.ChannelDown) })
                    }
                }
            }

            // quick access
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickTile(Modifier.weight(1f), Icons.Filled.Bluetooth, "Bluetooth") { showBt = true }
                QuickTile(Modifier.weight(1f), Icons.Filled.Keyboard, tx.t("מקלדת", "Клавиатура", "Keyboard")) { sheet = Sheet.KEYBOARD }
                QuickTile(Modifier.weight(1f), Icons.Filled.Dialpad, tx.t("מספרים", "Цифры", "Numbers")) { sheet = Sheet.NUMBERS }
                QuickTile(Modifier.weight(1f), Icons.Filled.PermMedia, tx.t("מדיה", "Медиа", "Media")) { sheet = Sheet.MEDIA }
                if (isBt) QuickTile(Modifier.weight(1f), Icons.Filled.Mouse, tx.t("משטח מגע", "Тачпад", "Touchpad")) { sheet = Sheet.TOUCHPAD }
            }
            if (isWifi) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTile(Modifier.weight(1f), "YouTube", Color(0xFFE5484D)) { vm.send(RemoteCommand.LaunchApp("youtube", "")) }
                    AppTile(Modifier.weight(1f), "Netflix", Color(0xFF1B1F2E)) { vm.send(RemoteCommand.LaunchApp("netflix", "")) }
                    AppTile(Modifier.weight(1f), "Prime", Color(0xFF2A9DF4)) { vm.send(RemoteCommand.LaunchApp("prime", "")) }
                    AppTile(Modifier.weight(1f), "Disney+", Color(0xFF2B3A8C)) { vm.send(RemoteCommand.LaunchApp("disney", "")) }
                }
            } else {
                Spacer(Modifier.height(8.dp))
            }
        }

        sheet?.let { s -> RemoteSheet(s, vm, tx) { sheet = null } }

        if (showBt) BtDialog(vm, tx, visible, hidReady, onMakeVisible, onClose = { showBt = false })
        if (showIp) IpDialog(tx, onDismiss = { showIp = false }, onGo = { showIp = false; vm.connectIp(it) })
        forget?.let { d ->
            AlertDialog(
                onDismissRequest = { forget = null },
                title = { Text(d.name) },
                text = { Text(tx.t("להסיר את המכשיר מהרשימה?", "Удалить устройство из списка?", "Remove this device from the list?")) },
                confirmButton = { TextButton(onClick = { vm.forgetDevice(d); forget = null }) { Text(tx.t("הסר", "Удалить", "Remove")) } },
                dismissButton = { TextButton(onClick = { forget = null }) { Text(tx.t("ביטול", "Отмена", "Cancel")) } }
            )
        }
    }
}

@Composable
private fun DeviceChip(d: UnifiedDevice, tx: Tx, onTap: () -> Unit, onLong: () -> Unit) {
    val on = d.connected
    val icon = when {
        d.wifiHost != null || d.isTv -> Icons.Filled.Tv
        else -> Icons.Filled.Computer
    }
    val tag = when {
        d.wifiHost != null && d.bt != null -> "Wi-Fi + BT"
        d.wifiHost != null -> "Wi-Fi"
        else -> "Bluetooth"
    }
    Row(
        Modifier
            .shadow(3.dp, RoundedCornerShape(20.dp), ambientColor = ShadowC, spotColor = ShadowC)
            .clip(RoundedCornerShape(20.dp))
            .background(if (on) Accent else White)
            .pointerInput(d.key) { detectTapGestures(onTap = { onTap() }, onLongPress = { onLong() }) }
            .alpha(if (d.wifiHost != null && !d.wifiFound && d.bt == null && !on) 0.6f else 1f)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, tint = if (on) White else Muted, modifier = Modifier.size(16.dp))
        Text(d.name, color = if (on) White else Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(tag, color = if (on) Color(0xCCFFFFFF) else Muted, fontSize = 10.sp)
    }
}

@Composable
private fun StatusCard(vm: NeoViewModel, tx: Tx, conn: Conn, visible: Boolean, noDevices: Boolean, hidReady: Boolean?, onMakeVisible: () -> Unit, onBluetooth: () -> Unit) {
    val phone = remember(visible) { vm.phoneName() }
    var code by remember { mutableStateOf("") }
    val shape = RoundedCornerShape(16.dp)
    val bg = when (conn) {
        is Conn.Connected -> GreenSoft
        is Conn.Failed -> DangerSoft
        else -> AccentSoft
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(shape).background(bg).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (conn) {
            is Conn.Connected -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "● " + tx.t("מחובר ל", "Подключено: ", "Connected to ") + conn.name + " · " + if (conn.method == Method.WIFI) "Wi-Fi" else "Bluetooth",
                        color = Color(0xFF2B6B57), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { vm.disconnect() }) { Text(tx.t("נתק", "Отключить", "Disconnect"), fontSize = 12.sp) }
                }
            }
            is Conn.Connecting -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(tx.t("מתחבר... ", "Подключение... ", "Connecting... ") + conn.name, fontSize = 13.sp, color = Ink, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.cancelConnecting() }) { Text(tx.t("בטל", "Отмена", "Cancel"), fontSize = 12.sp) }
                }
            }
            is Conn.NeedCode -> {
                Text(
                    tx.t("הקלד את הקוד בן 6 התווים שמוצג בטלוויזיה", "Введите 6-значный код с экрана ТВ", "Type the 6-character code shown on the TV") +
                        if (conn.name.isNotEmpty()) " (${conn.name})" else "",
                    fontSize = 13.sp, color = Ink
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code, onValueChange = { code = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) },
                        singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                    )
                    KeyBtn(Modifier.size(48.dp), container = Accent, pressedColor = Color(0xFF3B49D1), onFire = { vm.submitCode(code) }) {
                        Icon(Icons.AutoMirrored.Filled.Send, null, tint = White, modifier = Modifier.size(20.dp))
                    }
                }
                conn.error?.let { Text(tx.m(it), color = Danger, fontSize = 12.sp) }
            }
            is Conn.Failed -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tx.m(conn.msg), color = Danger, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.clearError() }) { Text("OK", fontSize = 12.sp) }
                }
            }
            Conn.None -> {
                Text(
                    if (noDevices)
                        tx.t("טלוויזיה ברשת Wi-Fi תופיע כאן לבד. ל-Bluetooth: בטלוויזיה או במחשב הוסף מכשיר Bluetooth ובחר את הטלפון.",
                            "ТВ в сети Wi-Fi появится здесь сам. Для Bluetooth: на ТВ или ПК добавьте устройство Bluetooth и выберите этот телефон.",
                            "A TV on your Wi-Fi shows up here by itself. For Bluetooth: on the TV or PC add a Bluetooth device and pick this phone.")
                    else tx.t("בחר מכשיר למעלה, או חבר מהטלוויזיה/המחשב דרך Bluetooth.", "Выберите устройство выше или подключитесь с ТВ/ПК через Bluetooth.", "Pick a device above, or connect from the TV/PC over Bluetooth."),
                    fontSize = 12.5.sp, color = Ink
                )
            }
        }
        if (hidReady == false && conn !is Conn.NeedCode && conn !is Conn.Connected) {
            Text(
                tx.t("בטלפון הזה פרופיל Bluetooth HID לא זמין (בדוק באפשרויות מפתח, ראה כפתור Bluetooth).",
                    "Bluetooth HID profile is not available on this phone (check Developer options, see the Bluetooth button).",
                    "Профиль Bluetooth HID недоступен на этом телефоне (см. параметры разработчика, кнопка Bluetooth)."),
                fontSize = 11.5.sp, color = Danger
            )
        }
        if (conn !is Conn.NeedCode) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (visible) tx.t("הטלפון גלוי ל-Bluetooth בשם ", "Телефон виден по Bluetooth как ", "Phone is visible over Bluetooth as ") + phone
                    else tx.t("הטלפון לא גלוי ל-Bluetooth", "Телефон не виден по Bluetooth", "Phone is not visible over Bluetooth"),
                    fontSize = 11.5.sp, color = if (visible) Color(0xFF2B6B57) else Muted, modifier = Modifier.weight(1f)
                )
                if (!visible) TextButton(onClick = onMakeVisible) { Text(tx.t("הפוך לגלוי", "Сделать видимым", "Make visible"), fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun DPad(size: Dp, send: (RemoteCommand) -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            Modifier.size(size).shadow(12.dp, CircleShape, ambientColor = ShadowC, spotColor = ShadowC).background(White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val b = size * 0.27f
            val arrow = Color(0xFF8A91AA)
            KeyBtn(Modifier.align(Alignment.TopCenter).padding(top = size * 0.04f).size(b), flat = true, container = Color.Transparent, repeat = true, onFire = { send(RemoteCommand.Up) }) {
                Icon(Icons.Filled.KeyboardArrowUp, null, tint = arrow, modifier = Modifier.size(b * 0.7f))
            }
            KeyBtn(Modifier.align(Alignment.BottomCenter).padding(bottom = size * 0.04f).size(b), flat = true, container = Color.Transparent, repeat = true, onFire = { send(RemoteCommand.Down) }) {
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = arrow, modifier = Modifier.size(b * 0.7f))
            }
            KeyBtn(Modifier.align(Alignment.CenterStart).padding(start = size * 0.04f).size(b), flat = true, container = Color.Transparent, repeat = true, onFire = { send(RemoteCommand.Left) }) {
                Icon(Icons.Filled.KeyboardArrowLeft, null, tint = arrow, modifier = Modifier.size(b * 0.7f))
            }
            KeyBtn(Modifier.align(Alignment.CenterEnd).padding(end = size * 0.04f).size(b), flat = true, container = Color.Transparent, repeat = true, onFire = { send(RemoteCommand.Right) }) {
                Icon(Icons.Filled.KeyboardArrowRight, null, tint = arrow, modifier = Modifier.size(b * 0.7f))
            }
            KeyBtn(Modifier.size(size * 0.3f), container = Accent, pressedColor = Color(0xFF3B49D1), onFire = { send(RemoteCommand.Center) }) {
                Text("OK", color = White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun Rocker(label: String, width: Dp, onUp: () -> Unit, onDown: () -> Unit) {
    val shape = RoundedCornerShape(36.dp)
    Column(
        Modifier.width(width).shadow(5.dp, shape, ambientColor = ShadowC, spotColor = ShadowC).clip(shape).background(White).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KeyBtn(Modifier.size(44.dp), flat = true, container = Color.Transparent, repeat = true, onFire = onUp) {
            Icon(Icons.Filled.Add, null, tint = Color(0xFF4A5170), modifier = Modifier.size(22.dp))
        }
        Text(label, fontSize = 10.sp, color = Muted, modifier = Modifier.padding(vertical = 2.dp))
        KeyBtn(Modifier.size(44.dp), flat = true, container = Color.Transparent, repeat = true, onFire = onDown) {
            Icon(Icons.Filled.Remove, null, tint = Color(0xFF4A5170), modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun QuickTile(modifier: Modifier, icon: ImageVector, label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.shadow(3.dp, shape, ambientColor = ShadowC, spotColor = ShadowC).clip(shape).background(White)
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = Color(0xFF4A5170), modifier = Modifier.size(22.dp))
        Text(label, fontSize = 11.sp, color = Muted, maxLines = 1)
    }
}

@Composable
private fun AppTile(modifier: Modifier, label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).background(color)
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}

@Composable
private fun IpDialog(tx: Tx, onDismiss: () -> Unit, onGo: (String) -> Unit) {
    var ip by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tx.t("חיבור לפי כתובת IP", "Подключение по IP", "Connect by IP address")) },
        text = {
            OutlinedTextField(value = ip, onValueChange = { ip = it.trim() }, singleLine = true, label = { Text("192.168.1.50") })
        },
        confirmButton = { TextButton(onClick = { onGo(ip) }) { Text(tx.t("התחבר", "Подключить", "Connect")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tx.t("ביטול", "Отмена", "Cancel")) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemoteSheet(sheet: Sheet, vm: NeoViewModel, tx: Tx, onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, containerColor = White) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (sheet) {
                Sheet.KEYBOARD -> {
                    var text by remember { mutableStateOf("") }
                    Text(tx.t("מקלדת", "Клавиатура", "Keyboard"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = text, onValueChange = { text = it }, modifier = Modifier.weight(1f),
                            placeholder = { Text(tx.t("הקלד לחיפוש בטלוויזיה...", "Введите текст для ТВ...", "Type text for the TV...")) }
                        )
                        KeyBtn(Modifier.size(52.dp), shape = RoundedCornerShape(16.dp), container = Accent, pressedColor = Color(0xFF3B49D1), onFire = {
                            vm.sendText(text); text = ""
                        }) { Icon(Icons.AutoMirrored.Filled.Send, null, tint = White, modifier = Modifier.size(22.dp)) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetKey(Modifier.weight(1f), "OK") { vm.send(RemoteCommand.Center) }
                        SheetKey(Modifier.weight(1f), tx.t("חיפוש", "Поиск", "Search")) { vm.send(RemoteCommand.Search) }
                    }
                }
                Sheet.NUMBERS -> {
                    Text(tx.t("מספרים", "Цифры", "Numbers"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    for (r in 0 until 3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (c in 1..3) {
                                val n = r * 3 + c
                                SheetKey(Modifier.weight(1f), "$n") { vm.send(RemoteCommand.Number(n)) }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetKey(Modifier.weight(1f), ".") { vm.send(RemoteCommand.Dot) }
                        SheetKey(Modifier.weight(1f), "0") { vm.send(RemoteCommand.Number(0)) }
                        SheetKey(Modifier.weight(1f), "OK") { vm.send(RemoteCommand.Center) }
                    }
                }
                Sheet.MEDIA -> {
                    Text(tx.t("מדיה", "Медиа", "Media"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetIcon(Modifier.weight(1f), Icons.Filled.SkipPrevious) { vm.send(RemoteCommand.PrevTrack) }
                        SheetIcon(Modifier.weight(1f), Icons.Filled.FastRewind) { vm.send(RemoteCommand.Rewind) }
                        SheetIcon(Modifier.weight(1f), Icons.Filled.PlayArrow) { vm.send(RemoteCommand.PlayPause) }
                        SheetIcon(Modifier.weight(1f), Icons.Filled.FastForward) { vm.send(RemoteCommand.FastForward) }
                        SheetIcon(Modifier.weight(1f), Icons.Filled.SkipNext) { vm.send(RemoteCommand.NextTrack) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetIcon(Modifier.weight(1f), Icons.Filled.Pause) { vm.send(RemoteCommand.PlayPause) }
                        SheetIcon(Modifier.weight(1f), Icons.Filled.Stop) { vm.send(RemoteCommand.Stop) }
                    }
                }
                Sheet.TOUCHPAD -> {
                    Text(tx.t("משטח מגע", "Тачпад", "Touchpad"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Row(Modifier.fillMaxWidth().height(260.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Field)
                                .pointerInput(Unit) {
                                    detectTapGestures(onTap = { vm.mouseClick(true) }, onLongPress = { vm.mouseClick(false) })
                                }
                                .pointerInput(Unit) {
                                    detectDragGestures { change, drag -> change.consume(); vm.mouseMove(drag.x, drag.y) }
                                },
                            contentAlignment = Alignment.Center
                        ) { Text(tx.t("החלק להזזת העכבר, הקשה = לחיצה, לחיצה ארוכה = ימנית", "Двигайте пальцем, касание = клик, долгое = правый клик", "Drag to move, tap = click, long press = right click"), color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp)) }
                        Box(
                            Modifier.width(44.dp).fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Field)
                                .pointerInput(Unit) {
                                    detectDragGestures { change, drag -> change.consume(); vm.mouseScroll(drag.y) }
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("⇅", color = Muted, fontSize = 18.sp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetKey(Modifier.weight(1f), tx.t("לחיצה שמאלית", "Левый клик", "Left click")) { vm.mouseClick(true) }
                        SheetKey(Modifier.weight(1f), tx.t("לחיצה ימנית", "Правый клик", "Right click")) { vm.mouseClick(false) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetKey(modifier: Modifier, label: String, onFire: () -> Unit) {
    KeyBtn(modifier.height(52.dp), shape = RoundedCornerShape(16.dp), container = Field, pressedColor = Color(0xFFDDE1F2), flat = true, onFire = onFire) {
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
    }
}

@Composable
private fun SheetIcon(modifier: Modifier, icon: ImageVector, onFire: () -> Unit) {
    KeyBtn(modifier.height(52.dp), shape = RoundedCornerShape(16.dp), container = Field, pressedColor = Color(0xFFDDE1F2), flat = true, onFire = onFire) {
        Icon(icon, null, tint = Ink, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun BtDialog(vm: NeoViewModel, tx: Tx, visible: Boolean, hidReady: Boolean?, onMakeVisible: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var mac by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Bluetooth") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hidReady == false) {
                    Text(
                        tx.t("בטלפון הזה פרופיל ה-HID לא זמין. באפשרויות מפתח כבה 'השבת פרופיל HID של Bluetooth' (או שם דומה), הפעל מחדש את הטלפון. אצל חלק מהיצרנים הוא חסום לגמרי, ואז Wi-Fi.",
                            "The HID profile is not available on this phone. In Developer options turn off 'Disable Bluetooth HID Device Profile' (or similar) and restart. Some makers block it completely; use Wi-Fi then.",
                            "Профиль HID недоступен на этом телефоне. В параметрах разработчика выключите отключение профиля HID Bluetooth и перезагрузите. У некоторых производителей он заблокирован, используйте Wi-Fi."),
                        color = Danger, fontSize = 12.5.sp
                    )
                }
                Text(tx.t("דרך 1: מהטלוויזיה או המחשב", "Способ 1: с ТВ или ПК", "Way 1: from the TV or PC"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    tx.t("הטלפון גלוי. בטלוויזיה/מחשב: הגדרות Bluetooth, הוסף מכשיר, בחר את הטלפון ואשר בשני הצדדים.",
                        "Телефон виден. На ТВ/ПК: настройки Bluetooth, добавить устройство, выберите телефон и подтвердите на обоих.",
                        "The phone is visible. On the TV/PC: Bluetooth settings, add device, pick the phone, confirm on both."),
                    fontSize = 12.5.sp
                )
                if (!visible) TextButton(onClick = onMakeVisible) { Text(tx.t("הפוך את הטלפון לגלוי", "Сделать телефон видимым", "Make the phone visible")) }
                Text(tx.t("דרך 2: מהטלפון (מומלץ לטלוויזיה)", "Способ 2: с телефона (лучше для ТВ)", "Way 2: from the phone (best for TVs)"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    tx.t("בטלוויזיה היכנס להגדרות Bluetooth (או הוספת אביזר) והשאר את המסך פתוח. כאן לחץ 'הגדרות Bluetooth', הצמד את הטלוויזיה, חזור לאפליקציה ולחץ עליה בשורה.",
                        "На ТВ откройте настройки Bluetooth (или добавить аксессуар) и оставьте экран. Здесь нажмите 'Настройки Bluetooth', сопрягите ТВ, вернитесь и нажмите на него в списке.",
                        "On the TV open Bluetooth settings (or Add accessory) and leave the screen open. Here tap 'Bluetooth settings', pair the TV, come back and tap it in the row."),
                    fontSize = 12.5.sp
                )
                TextButton(onClick = { try { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } catch (_: Exception) {} }) {
                    Text(tx.t("פתח הגדרות Bluetooth", "Открыть настройки Bluetooth", "Open Bluetooth settings"))
                }
                Text(tx.t("דרך 3: לפי כתובת (טלוויזיה שלא מופיעה)", "Способ 3: по адресу (ТВ не виден)", "Way 3: by address (TV not visible)"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    tx.t("כתובת ה-Bluetooth של הטלוויזיה נמצאת בהגדרות, מידע.",
                        "Адрес Bluetooth ТВ находится в настройках, информация.",
                        "The TV's Bluetooth address is in Settings, About."),
                    fontSize = 12.5.sp
                )
                OutlinedTextField(
                    value = mac, onValueChange = { mac = it.uppercase().take(17) }, singleLine = true,
                    label = { Text("AA:BB:CC:DD:EE:FF") }, modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { vm.pairBtAddress(mac); onClose() }) { Text(tx.t("התחבר לפי כתובת", "Подключить по адресу", "Connect by address")) }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(tx.t("סגור", "Закрыть", "Close")) } }
    )
}
