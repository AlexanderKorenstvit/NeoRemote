package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.wifitv.WifiTvController
import com.example.wifitv.WifiTvScreen
import com.example.ui.RemoteMainScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.RemoteViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: RemoteViewModel by viewModels()
    private val wifiTv by lazy { WifiTvController(applicationContext) }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) wifiTv.close()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val accentIndex by viewModel.accentColorIndex.collectAsState()
            val currentLanguage by viewModel.currentLanguage.collectAsState()
            val themeMode by viewModel.themeMode.collectAsState()

            val layoutDirection = if (currentLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                MyApplicationTheme(themeMode = themeMode, accentIndex = accentIndex) {
                    var bluetoothMode by rememberSaveable { mutableStateOf(false) }
                    if (bluetoothMode) {
                        Box {
                            RemoteMainScreen(viewModel = viewModel)
                            TextButton(
                                onClick = { bluetoothMode = false },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) { Text("חזרה למצב Wi-Fi (טלוויזיה)") }
                        }
                    } else {
                        WifiTvScreen(c = wifiTv, onBluetoothMode = { bluetoothMode = true })
                    }
                }
            }
        }
    }
}

