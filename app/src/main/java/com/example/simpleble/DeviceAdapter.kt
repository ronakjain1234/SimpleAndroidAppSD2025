package com.example.simpleble

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import android.bluetooth.BluetoothDevice

data class DeviceItem(val device: BluetoothDevice, val rssi: Int)

class DeviceAdapter(
    private val devices: List<DeviceItem>,
    private val onItemClick: (DeviceItem) -> Unit
) : RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder>() {

    inner class DeviceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameView: TextView = itemView.findViewById(android.R.id.text1)
        private val addressView: TextView = itemView.findViewById(android.R.id.text2)

        fun bind(item: DeviceItem) {
            val name = item.device.name ?: "Unknown"
            nameView.text = "$name (RSSI: ${item.rssi})"
            addressView.text = item.device.address
            itemView.setOnClickListener { onItemClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return DeviceViewHolder(view)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        holder.bind(devices[position])
    }

    override fun getItemCount(): Int = devices.size
}
