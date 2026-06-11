package com.pixel.vpn

import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * PPTP VPN Service using Android's VpnService API.
 * Connects to 222.112.0.210:1723 and routes traffic through PPTP tunnel.
 */
class VpnService : android.net.VpnService() {

    companion object {
        const val TAG = "haguruma.vpn"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) return START_NOT_STICKY

        val user = intent.getStringExtra("user") ?: "admin"
        val pass = intent.getStringExtra("pass") ?: ""
        val host = intent.getStringExtra("host") ?: "222.112.0.210"
        val port = intent.getIntExtra("port", 1723)

        Thread {
            connectPptp(host, port, user, pass)
        }.start()

        return START_STICKY
    }

    private fun connectPptp(host: String, port: Int, user: String, pass: String) {
        try {
            Log.i(TAG, "Connecting PPTP to $host:$port")

            // Build VPN interface
            val builder = Builder()
                .setSession("haguruma.vpn")
                .addAddress("10.99.0.2", 24)
                .addRoute("222.112.0.0", 24)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("8.8.8.8")
                .setMtu(1400)

            // Allow MilkChoco app through VPN
            try {
                builder.addAllowedApplication("com.gameparadiso.milkchoco")
            } catch (e: Exception) {
                Log.w(TAG, "Cannot add allowed app: ${e.message}")
            }

            val vpnInterface = builder.establish()
            if (vpnInterface == null) {
                Log.e(TAG, "VPN interface creation failed")
                return
            }

            Log.i(TAG, "VPN interface established")
            
            // PPTP control connection via TCP
            val ctrl = Socket()
            ctrl.connect(InetSocketAddress(host, port), 10000)
            Log.i(TAG, "PPTP control connected to $host:$port")

            val input = ctrl.getInputStream()
            val output = ctrl.getOutputStream()

            // Send PPTP Start-Control-Connection-Request
            val startReq = buildPptpStartRequest()
            output.write(startReq)
            output.flush()

            val resp = ByteArray(156)
            input.read(resp)
            Log.i(TAG, "PPTP Start Reply: ${resp.size} bytes")

            // Send Outgoing-Call-Request
            val callReq = buildPptpCallRequest()
            output.write(callReq)
            output.flush()

            val callResp = ByteArray(156)
            input.read(callResp)
            Log.i(TAG, "PPTP Call Reply received")

            // VPN tunnel active - keep service running
            // Monitor tunnel and forward packets
            val vpnInput = FileInputStream(vpnInterface.fileDescriptor)
            val vpnOutput = FileOutputStream(vpnInterface.fileDescriptor)

            val buffer = ByteArray(32767)
            while (!Thread.currentThread().isInterrupted) {
                val len = vpnInput.read(buffer)
                if (len > 0) {
                    // Forward to PPTP control
                    output.write(buffer, 0, len)
                    output.flush()
                }
                // Read from PPTP
                if (input.available() > 0) {
                    val rlen = input.read(buffer)
                    if (rlen > 0) {
                        vpnOutput.write(buffer, 0, rlen)
                    }
                }
                Thread.sleep(10)
            }

        } catch (e: Exception) {
            Log.e(TAG, "VPN error: ${e.message}", e)
        }
    }

    private fun buildPptpStartRequest(): ByteArray {
        val buf = java.io.ByteArrayOutputStream()
        val dos = java.io.DataOutputStream(buf)
        
        // PPTP header
        dos.writeShort(156)        // Length
        dos.writeShort(1)          // Control Message
        dos.writeInt(0x1A2B3C4D)  // Magic Cookie
        dos.writeShort(1)          // Start-Control-Connection-Request
        dos.writeShort(0)          // Reserved
        
        // Payload
        dos.writeShort(0x0100)     // Version 1.0
        dos.writeShort(0)          // Reserved
        dos.writeInt(3)            // Framing Cap (async+sync)
        dos.writeInt(3)            // Bearer Cap (analog+digital)
        dos.writeShort(0)          // Max Channels
        dos.writeShort(1)          // Firmware Revision
        
        // Hostname (64 bytes)
        val hostname = ByteArray(64)
        "haguruma".toByteArray().copyInto(hostname)
        dos.write(hostname)
        
        // Vendor (64 bytes)
        val vendor = ByteArray(64)
        "pixel.vpn".toByteArray().copyInto(vendor)
        dos.write(vendor)
        
        return buf.toByteArray()
    }

    private fun buildPptpCallRequest(): ByteArray {
        val buf = java.io.ByteArrayOutputStream()
        val dos = java.io.DataOutputStream(buf)
        
        dos.writeShort(168)        // Length
        dos.writeShort(1)          // Control Message  
        dos.writeInt(0x1A2B3C4D)  // Magic Cookie
        dos.writeShort(7)          // Outgoing-Call-Request
        dos.writeShort(0)          // Reserved
        
        dos.writeShort(1)          // Call ID
        dos.writeShort(1)          // Call Serial
        dos.writeInt(100000000)    // Min BPS
        dos.writeInt(100000000)    // Max BPS
        dos.writeInt(3)            // Bearer Type
        dos.writeInt(3)            // Framing Type
        dos.writeShort(64)         // Window Size
        dos.writeShort(0)          // Processing Delay
        dos.writeShort(0)          // Phone Number Length
        dos.write(ByteArray(64))   // Phone Number
        dos.write(ByteArray(64))   // Subaddress
        
        return buf.toByteArray()
    }

    override fun onDestroy() {
        Log.i(TAG, "VPN service destroyed")
        super.onDestroy()
    }
}
