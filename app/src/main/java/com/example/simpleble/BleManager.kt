package com.example.simpleble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.*

class BleManager(
    private val context: Context,
    private val onSample: (ByteArray) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onDevicesUpdated: (List<DeviceItem>) -> Unit = {}
) {
    private val TAG = "BleManager"
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        mgr.adapter
    }

    private val scanner: BluetoothLeScanner? get() = bluetoothAdapter?.bluetoothLeScanner

    private var gatt: BluetoothGatt? = null

    private val discoveredDevices = mutableMapOf<String, DeviceItem>()

    // TODO: Replace with actual UUIDs if known
    private val DEFAULT_SERVICE_UUID: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
    private val DEFAULT_CHAR_UUID: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val r = result.device
            val item = DeviceItem(r, result.rssi)
            discoveredDevices[r.address] = item
            onDevicesUpdated(discoveredDevices.values.toList())
            onStatus("Found: ${r.address} RSSI=${result.rssi}")
        }

        override fun onScanFailed(errorCode: Int) {
            onStatus("Scan failed: $errorCode")
        }
    }

    fun getDiscoveredDevices(): List<DeviceItem> = discoveredDevices.values.toList()

    fun clearDiscoveredDevices() {
        discoveredDevices.clear()
        onDevicesUpdated(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        val s = scanner ?: run { onStatus("BLE scanner not available"); return }
        onStatus("Starting scan...")
        val filters = listOf<ScanFilter>()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        s.startScan(filters, settings, scanCallback)
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        try {
            scanner?.stopScan(scanCallback)
        } catch (t: Throwable) { }
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String) {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            onStatus("Bluetooth not supported")
            return
        }
        val device = adapter.getRemoteDevice(address)
        onStatus("Connecting to $address")
        gatt = device.connectGatt(context, false, gattCallback)
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        onStatus("Disconnected")
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            super.onConnectionStateChange(g, status, newState)
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                onStatus("Connected, discovering services...")
                g.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                onStatus("Disconnected from GATT")
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            super.onServicesDiscovered(g, status)
            onStatus("Services discovered: status=$status")
            val service = g.getService(DEFAULT_SERVICE_UUID)
            if (service == null) {
                onStatus("Service not found; trying all services")
                // fallback: find characteristic anywhere
                for (s in g.services) {
                    val c = s.getCharacteristic(DEFAULT_CHAR_UUID)
                    if (c != null) { enableNotify(g, c); return }
                }
                onStatus("Characteristic not found")
            } else {
                val char = service.getCharacteristic(DEFAULT_CHAR_UUID)
                if (char != null) {
                    enableNotify(g, char)
                } else onStatus("Char not found in service")
            }
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            super.onCharacteristicChanged(g, characteristic)
            val data = characteristic.value
            onSample(data)
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableNotify(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
        val ok = g.setCharacteristicNotification(c, true)
        onStatus("setCharacteristicNotification returned: $ok")
        // Write CCC descriptor
        val desc = c.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
        if (desc != null) {
            desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            g.writeDescriptor(desc)
            onStatus("Wrote CCC descriptor to enable notifications")
        } else {
            onStatus("No CCC descriptor found; notifications may still work on some devices")
        }
    }
}
