package com.example.simpleble

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.ToggleButton
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MainActivity : AppCompatActivity() {
    private lateinit var bleManager: BleManager
    private lateinit var csvWriter: CsvWriter

    private lateinit var btnScan: Button
    private lateinit var btnStopScan: Button
    private lateinit var btnDisconnect: Button
    private lateinit var toggleSave: ToggleButton
    private lateinit var tvStatus: TextView
    private lateinit var rvDevices: RecyclerView

    private val deviceList = mutableListOf<DeviceItem>()
    private lateinit var deviceAdapter: DeviceAdapter

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        // no-op; we simply proceed when permissions granted or user denies
        tvStatus.append("Permissions result: $perms\n")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnScan = findViewById(R.id.btnScan)
        btnStopScan = findViewById(R.id.btnStopScan)
        btnDisconnect = findViewById(R.id.btnDisconnect)
        toggleSave = findViewById(R.id.toggleSave)
        tvStatus = findViewById(R.id.tvStatus)
        rvDevices = findViewById(R.id.rvDevices)

        csvWriter = CsvWriter(this)

        // Set up RecyclerView
        deviceAdapter = DeviceAdapter(deviceList) { item ->
            onDeviceTapped(item)
        }
        rvDevices.layoutManager = LinearLayoutManager(this)
        rvDevices.adapter = deviceAdapter

        bleManager = BleManager(
            this,
            { data -> onSampleReceived(data) },
            { status -> runOnUiThread { tvStatus.append(status + "\n") } },
            { devices -> onDevicesUpdated(devices) }
        )

        btnScan.setOnClickListener {
            ensurePermissions()
            deviceList.clear()
            deviceAdapter.notifyDataSetChanged()
            tvStatus.append("Scanning...\n")
            bleManager.clearDiscoveredDevices()
            bleManager.startScan()
        }

        btnStopScan.setOnClickListener {
            bleManager.stopScan()
            tvStatus.append("Scan stopped\n")
        }

        btnDisconnect.setOnClickListener {
            bleManager.disconnect()
        }

        toggleSave.setOnCheckedChangeListener { _, isChecked ->
            csvWriter.setEnabled(isChecked)
            tvStatus.append("CSV saving: $isChecked\n")
        }

        tvStatus.append("Ready\n")
    }

    private fun onDeviceTapped(item: DeviceItem) {
        val addr = item.device.address
        tvStatus.append("Connecting to ${item.device.name} ($addr)...\n")
        ensurePermissions()
        bleManager.stopScan()
        bleManager.connect(addr)
    }

    private fun onDevicesUpdated(devices: List<DeviceItem>) {
        runOnUiThread {
            deviceList.clear()
            deviceList.addAll(devices)
            deviceAdapter.notifyDataSetChanged()
        }
    }

    private fun onSampleReceived(data: ByteArray) {
        val value = parseSample(data)
        val ts = System.currentTimeMillis()
        csvWriter.appendSample(ts, value)
        runOnUiThread {
            tvStatus.append("$ts -> $value\n")
        }
    }

    private fun parseSample(bytes: ByteArray): String {
        // If 4 bytes, treat as little-endian float; otherwise hex string
        return try {
            if (bytes.size == 4) {
                val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                bb.float.toString()
            } else {
                bytes.joinToString(separator = " ") { String.format("%02X", it) }
            }
        } catch (e: Exception) {
            bytes.joinToString(separator = " ") { String.format("%02X", it) }
        }
    }

    private fun ensurePermissions() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            perms.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val toRequest = perms.filter { ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (toRequest.isNotEmpty()) {
            requestPermissionsLauncher.launch(toRequest.toTypedArray())
        }
    }
}
