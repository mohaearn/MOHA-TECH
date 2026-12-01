package com.example.data.security

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.example.BuildConfig
import java.security.MessageDigest

data class SecurityStatus(
    val deviceHash: String,
    val vpnActive: Boolean,
    val emulatorDetected: Boolean,
    val debugPreviewBypass: Boolean
) {
    val blockedFromEarning: Boolean
        get() = vpnActive || (emulatorDetected && !debugPreviewBypass)

    val blockReason: String?
        get() = when {
            vpnActive -> "VPN connection detected. Disable VPN to earn or withdraw USD."
            emulatorDetected && !debugPreviewBypass -> "Emulator detected. Real device required for payouts."
            else -> null
        }
}

object DeviceIntegrityChecker {

    @SuppressLint("HardwareIds")
    fun computeDeviceHash(context: Context): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "unknown_device"
        val raw = "hoobirrii_v1_${androidId}_${Build.BOARD}_${Build.BRAND}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun isVpnActive(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }

    fun isEmulator(): Boolean {
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")) ||
            Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for x86") ||
            Build.MANUFACTURER.contains("Genymotion") ||
            Build.PRODUCT.contains("sdk_google") ||
            Build.PRODUCT.contains("google_sdk") ||
            Build.PRODUCT.contains("sdk") ||
            Build.PRODUCT.contains("sdk_x86") ||
            Build.PRODUCT.contains("vbox86p") ||
            Build.PRODUCT.contains("emulator") ||
            Build.PRODUCT.contains("simulator")
    }

    fun evaluate(context: Context): SecurityStatus {
        return SecurityStatus(
            deviceHash = computeDeviceHash(context),
            vpnActive = isVpnActive(context),
            emulatorDetected = isEmulator(),
            debugPreviewBypass = BuildConfig.DEBUG
        )
    }
}
