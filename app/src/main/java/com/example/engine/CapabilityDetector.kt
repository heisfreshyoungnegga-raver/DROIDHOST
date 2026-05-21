package com.example.engine

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.io.File

data class DeviceCapabilityProfile(
    val deviceModel: String,
    val androidVersion: String,
    val apiLevel: Int,
    val cpuCores: Int,
    val totalRamMb: Int,
    val kvmAvailable: Boolean,
    val pkvmAvailable: Boolean,
    val gunyahAvailable: Boolean,
    val avfAvailable: Boolean,
    val virglSupported: Boolean,
    val performanceTier: String, // entry, mid, high, flagship
    val capabilityScore: Int // 0-100
)

object CapabilityDetector {
    fun detect(context: Context): DeviceCapabilityProfile {
        var model = "Android Device"
        var apiLevel = 24
        var androidVersion = "7.0"
        var cpuCores = 4
        var totalRamMb = 2048
        var kvmAvailable = false
        var avfAvailable = false
        var pkvmAvailable = false
        var gunyahAvailable = false
        var virglSupported = false

        try {
            model = "${Build.MANUFACTURER ?: ""} ${Build.MODEL ?: ""}".trim().ifEmpty { "Android Device" }
            apiLevel = Build.VERSION.SDK_INT
            androidVersion = Build.VERSION.RELEASE ?: "Unknown"
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (activityManager != null) {
                val memoryInfo = ActivityManager.MemoryInfo()
                activityManager.getMemoryInfo(memoryInfo)
                totalRamMb = (memoryInfo.totalMem / (1024 * 1024)).toInt().coerceAtLeast(512)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val kvmFile = File("/dev/kvm")
            kvmAvailable = kvmFile.exists() && kvmFile.canRead() && kvmFile.canWrite()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            avfAvailable = apiLevel >= 33 && File("/apex/com.android.virt").exists()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        pkvmAvailable = avfAvailable && !kvmAvailable

        try {
            val hardwareName = Build.HARDWARE
            gunyahAvailable = hardwareName != null && hardwareName.contains("qcom", ignoreCase = true) && avfAvailable
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val driFile = File("/dev/dri")
            virglSupported = driFile.exists()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Compute baseline capability score
        var score = 30 // Baseline for basic TCG emulation
        if (kvmAvailable) score += 30
        if (avfAvailable) score += 20
        if (virglSupported) score += 10
        if (totalRamMb >= 8192) score += 10
        if (cpuCores >= 8) score += 10
        score = score.coerceIn(0, 100)

        // Select performance tier
        val tier = when {
            score >= 80 -> "flagship"
            score >= 60 -> "high"
            score >= 40 -> "mid"
            else -> "entry"
        }

        return DeviceCapabilityProfile(
            deviceModel = model,
            androidVersion = androidVersion,
            apiLevel = apiLevel,
            cpuCores = cpuCores,
            totalRamMb = totalRamMb,
            kvmAvailable = kvmAvailable,
            pkvmAvailable = pkvmAvailable,
            gunyahAvailable = gunyahAvailable,
            avfAvailable = avfAvailable,
            virglSupported = virglSupported,
            performanceTier = tier,
            capabilityScore = score
        )
    }
}
