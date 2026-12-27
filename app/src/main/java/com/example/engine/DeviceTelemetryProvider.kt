package com.example.engine

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import java.util.Locale

data class PhoneTelemetry(
    val usedRamGb: Double = 0.0,
    val totalRamGb: Double = 0.0,
    val cpuCores: Int = 1,
    val cpuStatusText: String = "CPU ready",
    val internetOk: Boolean = true,
    val networkType: String = "Wi-Fi",
    val deviceModel: String = Build.MODEL,
    val androidRelease: String = Build.VERSION.RELEASE,
    val refreshedAt: Long = System.currentTimeMillis()
) {
    val ramSummary: String
        get() = String.format(Locale.US, "RAM %.1f / %.1f GB", usedRamGb, totalRamGb)
}

class DeviceTelemetryProvider(private val context: Context) {

    fun snapshot(): PhoneTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalGb = memInfo.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
        val availGb = memInfo.availMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
        val usedGb = (totalGb - availGb).coerceAtLeast(0.1)
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val netType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "5G/LTE"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Online"
        }

        val loadHint = if (memInfo.lowMemory) {
            "$cores cores (Low RAM)"
        } else {
            "$cores cores • OK"
        }

        return PhoneTelemetry(
            usedRamGb = usedGb,
            totalRamGb = totalGb.coerceAtLeast(1.0),
            cpuCores = cores,
            cpuStatusText = loadHint,
            internetOk = hasInternet,
            networkType = netType,
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            androidRelease = Build.VERSION.RELEASE ?: "14",
            refreshedAt = System.currentTimeMillis()
        )
    }
}
