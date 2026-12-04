package com.example.wifitv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val K_UP = 19
private const val K_DOWN = 20
private const val K_LEFT = 21
private const val K_RIGHT = 22
private const val K_OK = 23
private const val K_BACK = 4
private const val K_HOME = 3
private const val K_MENU = 82
private const val K_VOL_UP = 24
private const val K_VOL_DOWN = 25
private const val K_MUTE = 164
private const val K_POWER = 26
private const val K_PLAY_PAUSE = 85
private const val K_REWIND = 89
private const val K_FF = 90

@Composable
fun WifiTvScreen(c: WifiTvController, onBluetoothMode: () -> Unit) {
    var autoTried by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!autoTried) {
            autoTried = true
            if (c.lastHost.isNotEmpty()) c.connect(c.lastHost, c.lastName)
        }
    }
    DisposableEffect(c.step) {
        if (c.step == WifiStep.FIND) c.startDiscovery()
        onDispose { if (c.step == WifiStep.FIND) c.stopDiscovery() }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (c.step) {
                WifiStep.FIND -> FindStep(c, onBluetoothMode)
                WifiStep.CONNECTING -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text(c.busyText, fontSize = 18.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        TextButton(onClick = { c.cancel() }) { Text("ביטול") }
                    }
                }
                WifiStep.CODE -> CodeStep(c)
                WifiStep.REMOTE -> RemoteStep(c)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.FindStep(c: WifiTvController, onBluetoothMode: () -> Unit) {
    var ip by remember { mutableStateOf(c.lastHost) }
    Spacer(Modifier.height(16.dp))
    Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
    Text("חיבור לטלוויזיה", fontSize = 26.sp, fontWeight = FontWeight.Bold)
    Text(
        "הטלוויזיה והטלפון צריכים להיות על אותה רשת Wi-Fi",
        fontSize = 14.sp, textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    c.message?.let {
        Card(Modifier.fillMaxWidth()) {
            Text(it, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error, fontSize = 15.sp)
        }
        Spacer(Modifier.height(8.dp))
    }
    if (c.found.isEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.size(8.dp))
            Text("מחפש טלוויזיות ברשת...", fontSize = 15.sp)
        }
    } else {
        Text("טלוויזיות שנמצאו:", fontSize = 15.sp, modifier = Modifier.fillMaxWidth())
        LazyColumn(Modifier.height((72 * minOf(c.found.size, 3)).dp)) {
            items(c.found) { tv ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { c.connect(tv.host, tv.name) }
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Tv, contentDescription = null)
                        Spacer(Modifier.size(12.dp))
                        Column {
                            Text(tv.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text(tv.host, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text("או הקלד כתובת IP של הטלוויזיה:", fontSize = 14.sp, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(
        value = ip,
        onValueChange = { ip = it },
        singleLine = true,
        placeholder = { Text("192.168.1.20") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    Button(onClick = { c.connect(ip, "") }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text("התחבר", fontSize = 18.sp)
    }
    Spacer(Modifier.weight(1f))
    TextButton(onClick = onBluetoothMode) { Text("מצב Bluetooth (מחשב / מקלדת ועכבר)") }
}

@Composable
private fun CodeStep(c: WifiTvController) {
    var code by remember { mutableStateOf("") }
    Spacer(Modifier.height(32.dp))
    Text("הקלד את הקוד מהמסך", fontSize = 26.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Text(
        "בטלוויזיה \"${c.tvName}\" מוצג קוד בן 6 תווים. הקלד אותו כאן.",
        fontSize = 16.sp, textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(16.dp))
    c.message?.let {
        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
    }
    OutlinedTextField(
        value = code,
        onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 32.sp, letterSpacing = 6.sp, textAlign = TextAlign.Center),
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(16.dp))
    Button(
        onClick = { c.submitCode(code) },
        enabled = code.length == 6,
        modifier = Modifier.fillMaxWidth().height(56.dp)
    ) { Text("אישור", fontSize = 20.sp) }
    TextButton(onClick = { c.cancel() }) { Text("ביטול") }
}

@Composable
private fun RemoteStep(c: WifiTvController) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.size(8.dp))
                Text(c.tvName, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                TextButton(onClick = { c.disconnect() }) { Text("החלף טלוויזיה") }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Key(Icons.Filled.PowerSettingsNew, "כיבוי/הדלקה") { c.key(K_POWER) }
                Key(Icons.Filled.Menu, "תפריט") { c.key(K_MENU) }
            }
            Spacer(Modifier.height(8.dp))
            Key(Icons.Filled.KeyboardArrowUp, "למעלה", 72) { c.key(K_UP) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Key(Icons.Filled.KeyboardArrowLeft, "שמאלה", 72) { c.key(K_LEFT) }
                FilledTonalButton(onClick = { c.key(K_OK) }, modifier = Modifier.size(80.dp)) {
                    Text("OK", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Key(Icons.Filled.KeyboardArrowRight, "ימינה", 72) { c.key(K_RIGHT) }
            }
            Key(Icons.Filled.KeyboardArrowDown, "למטה", 72) { c.key(K_DOWN) }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Key(Icons.Filled.ArrowBack, "חזרה") { c.key(K_BACK) }
                Key(Icons.Filled.Home, "בית") { c.key(K_HOME) }
                Key(Icons.Filled.PlayArrow, "נגן/השהה") { c.key(K_PLAY_PAUSE) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Key(Icons.Filled.VolumeDown, "הנמך") { c.key(K_VOL_DOWN) }
                Key(Icons.Filled.VolumeOff, "השתק") { c.key(K_MUTE) }
                Key(Icons.Filled.VolumeUp, "הגבר") { c.key(K_VOL_UP) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Key(Icons.Filled.FastRewind, "אחורה") { c.key(K_REWIND) }
                Key(Icons.Filled.FastForward, "קדימה") { c.key(K_FF) }
            }
        }
    }
}

@Composable
private fun Key(icon: ImageVector, desc: String, size: Int = 60, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(size.dp)) {
        Icon(icon, contentDescription = desc, modifier = Modifier.size((size * 0.5f).dp))
    }
}
