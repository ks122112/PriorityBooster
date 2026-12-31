package com.priority.booster

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.concurrent.thread

class PriorityVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    @Volatile private var isRunning = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isRunning) {
            isRunning = true
            startVpn()
        }
        return START_STICKY
    }

    private fun startVpn() {
        val builder = Builder()
            .setSession("PriorityBooster")
            .addAddress("10.0.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .setMtu(1500)

        vpnInterface = builder.establish() ?: return

        thread(start = true) {
            val inputStream = FileInputStream(vpnInterface!!.fileDescriptor)
            val outputStream = FileOutputStream(vpnInterface!!.fileDescriptor)
            val packet = ByteBuffer.allocate(32767)

            try {
                while (isRunning) {
                    val length = inputStream.read(packet.array())
                    if (length > 0) {
                        modifyDscpPriority(packet.array(), length)
                        outputStream.write(packet.array(), 0, length)
                        packet.clear()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun modifyDscpPriority(buffer: ByteArray, length: Int) {
        if (length < 20) return
        val version = (buffer[0].toInt() shr 4) and 0x0F
        if (version == 4) {
            buffer[1] = 0xB8.toByte()
            buffer[10] = 0
            buffer[11] = 0
            val headerLength = (buffer[0].toInt() and 0x0F) * 4
            val checksum = calculateChecksum(buffer, headerLength)
            buffer[10] = (checksum shr 8).toByte()
            buffer[11] = (checksum and 0xFF).toByte()
        }
    }

    private fun calculateChecksum(buf: ByteArray, length: Int): Int {
        var sum = 0
        var i = 0
        while (i < length) {
            val word = ((buf[i].toInt() and 0xFF) shl 8) + (buf[i + 1].toInt() and 0xFF)
            sum += word
            if ((sum and 0xFFFF0000.toInt()) != 0) {
                sum = (sum and 0xFFFF) + (sum shr 16)
            }
            i += 2
        }
        return sum.inv() and 0xFFFF
    }

    override fun onDestroy() {
        isRunning = false
        vpnInterface?.close()
        super.onDestroy()
    }
}
