package com.example.hostelswitch

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import java.util.UUID

class MainActivity : ComponentActivity() {

    private var hostelDevice: BluetoothDevice? = null
    private var hostelSocket: BluetoothSocket? = null

    private var connectionStatus by mutableStateOf("Disconnected")

    private val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val bluetoothPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                initializeBluetooth()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force-register shortcuts to the Android launcher system index
        val shortcutManager = getSystemService(ShortcutManager::class.java)
        if (shortcutManager != null) {
            val lightUpShortcut = ShortcutInfo.Builder(this, "light_up")
                .setShortLabel("Light Up")
                .setLongLabel("Turn Hostel Lights Up")
                .setIntent(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("hostelswitch://light/up")))
                .build()

            val lightDownShortcut = ShortcutInfo.Builder(this, "light_down")
                .setShortLabel("Light Down")
                .setLongLabel("Turn Hostel Lights Down")
                .setIntent(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("hostelswitch://light/down")))
                .build()

            val fanOnShortcut = ShortcutInfo.Builder(this, "fan_on")
                .setShortLabel("Fan On")
                .setLongLabel("Turn Hostel Fan On")
                .setIntent(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("hostelswitch://fan/on")))
                .build()

            val fanOffShortcut = ShortcutInfo.Builder(this, "fan_off")
                .setShortLabel("Fan Off")
                .setLongLabel("Turn Hostel Fan Off")
                .setIntent(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("hostelswitch://fan/off")))
                .build()

            try {
                shortcutManager.dynamicShortcuts = listOf(lightUpShortcut, lightDownShortcut, fanOnShortcut, fanOffShortcut)
            } catch (e: Exception) {
                Log.e("HOSTEL", "Failed to publish shortcuts: ${e.message}")
            }
        }

        // Bluetooth Permissions Verification
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            initializeBluetooth()
        }

        // Main UI Composition
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "HOSTEL SWITCH",
                        color = Color.White,
                        fontSize = 32.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        "Status: $connectionStatus",
                        color = if (connectionStatus == "Connected") Color.Green else Color.Red,
                        fontSize = 18.sp
                    )

                    Spacer(modifier = Modifier.height(40.dp))

                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { processCommand("LUP") }
                    ) {
                        Text("LIGHT UP")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { processCommand("LDOWN") }
                    ) {
                        Text("LIGHT DOWN")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { processCommand("FON") }
                    ) {
                        Text("FAN ON")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { processCommand("FOFF") }
                    ) {
                        Text("FAN OFF")
                    }
                }
            }
        }

        executeIntentCommand()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        Log.d("HOSTEL", "NEW INTENT")
        executeIntentCommand()
    }

    private fun initializeBluetooth() {
        val adapter = BluetoothAdapter.getDefaultAdapter()
        if (adapter == null) {
            connectionStatus = "No Bluetooth"
            return
        }

        try {
            for (device in adapter.bondedDevices) {
                Log.d("HOSTEL", "Paired device: ${device.name}")
                if (device.name == "HostelSwitch") {
                    hostelDevice = device
                    Log.d("HOSTEL", "FOUND HOSTEL SWITCH")
                }
            }
        } catch (e: SecurityException) {
            Log.e("HOSTEL", "Permission omitted on runtime check: ${e.message}")
        }

        connectIfNeeded()
    }

    private fun connectIfNeeded(): Boolean {
        try {
            if (hostelSocket?.isConnected == true) {
                connectionStatus = "Connected"
                return true
            }

            connectionStatus = "Connecting"
            try {
                hostelSocket?.close()
            } catch (_: Exception) {}

            if (hostelDevice == null) {
                connectionStatus = "Disconnected"
                return false
            }

            hostelSocket = hostelDevice!!.createRfcommSocketToServiceRecord(SPP_UUID)
            Log.d("HOSTEL", "CONNECTING...")
            hostelSocket!!.connect()

            connectionStatus = "Connected"
            Log.d("HOSTEL", "CONNECTED")
            return true
        } catch (e: Exception) {
            connectionStatus = "Disconnected"
            hostelSocket = null
            Log.d("HOSTEL", "FAILED ${e.message}")
            return false
        }
    }

    private fun processCommand(command: String) {
        if (!connectIfNeeded()) {
            return
        }

        try {
            hostelSocket!!.outputStream.write("$command\n".toByteArray())
            hostelSocket!!.outputStream.flush()
            Log.d("HOSTEL", "SENT $command")
        } catch (e: Exception) {
            connectionStatus = "Disconnected"
            hostelSocket = null
            Log.d("HOSTEL", "SEND FAILED")
        }
    }

    private fun executeIntentCommand() {
        val uri = intent?.data ?: return
        Log.d("HOSTEL", "URI=$uri")

        when (uri.host) {
            "fan" -> {
                when (uri.lastPathSegment) {
                    "on" -> processCommand("FON")
                    "off" -> processCommand("FOFF")
                }
            }
            "light" -> {
                when (uri.lastPathSegment) {
                    "up" -> processCommand("LUP")
                    "down" -> processCommand("LDOWN")
                }
            }
        }
        intent?.data = null
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            hostelSocket?.close()
        } catch (_: Exception) {}
    }
}