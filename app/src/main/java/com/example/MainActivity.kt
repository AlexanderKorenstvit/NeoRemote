package com.example

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.app.NeoApp
import com.example.app.NeoTheme
import com.example.app.NeoViewModel

class MainActivity : ComponentActivity() {

    private val vm: NeoViewModel by viewModels()

    private val discoverable = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.refreshBluetooth()
    }

    private val perms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.onPermissionsGranted()
        if (vm.hasPermissions()) requestVisible()
    }

    private fun requestVisible() {
        try {
            val i = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 3600)
            discoverable.launch(i)
        } catch (_: Exception) {
        }
    }

    private fun neededPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_SCAN)
        else emptyArray()

    private fun makeVisible() {
        if (vm.hasPermissions()) requestVisible() else perms.launch(neededPermissions())
    }

    override fun onResume() {
        super.onResume()
        if (vm.hasPermissions()) vm.refreshBluetooth()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        if (savedInstanceState == null) makeVisible()
        setContent {
            val lang by vm.language.collectAsState()
            val dir = if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides dir) {
                NeoTheme {
                    NeoApp(vm = vm, onMakeVisible = { makeVisible() })
                }
            }
        }
    }
}
