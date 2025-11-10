package com.example.simpleble

import android.content.Context
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class CsvWriter(private val context: Context) {
    private val file: File = File(context.getExternalFilesDir(null), "samples.csv")
    @Volatile
    private var enabled = false

    fun setEnabled(v: Boolean) {
        enabled = v
        if (enabled) {
            ensureHeader()
        }
    }

    fun isEnabled(): Boolean = enabled

    private fun ensureHeader() {
        if (!file.exists()) {
            try {
                file.parentFile?.mkdirs()
                file.appendText("timestamp_iso,timestamp_ms,value\n")
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    fun appendSample(timestampMs: Long, value: String) {
        if (!enabled) return
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US).format(Date(timestampMs))
        try {
            file.appendText("$iso,$timestampMs,$value\n")
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}
