package com.speedxinim.app.data.repository

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

data class DeviceMetrics(
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
    val usedRamPercent: Int = 0,
    val totalStorageBytes: Long = 0L,
    val freeStorageBytes: Long = 0L,
    val usedStoragePercent: Int = 0,
    val batteryPercent: Int = 0,
    val batteryTempCelsius: Float = 0f,
    val isCharging: Boolean = false
)

data class RecentActiveApp(
    val packageName: String,
    val appName: String,
    val minutesAgo: Long,
    val foregroundMinutes: Long
)

/**
 * Repositório 100% honesto de hardware e atividade real do aparelho (zero efeito placebo).
 */
class DeviceRepository(private val context: Context) {

    fun readMetrics(): DeviceMetrics {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val totalRam = memInfo.totalMem.coerceAtLeast(1L)
        val availRam = memInfo.availMem.coerceAtLeast(0L)
        val usedRamPct = (((totalRam - availRam).toDouble() / totalRam.toDouble()) * 100.0)
            .roundToInt().coerceIn(0, 100)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorage = statFs.totalBytes.coerceAtLeast(1L)
        val freeStorage = statFs.availableBytes.coerceAtLeast(0L)
        val usedStoragePct = (((totalStorage - freeStorage).toDouble() / totalStorage.toDouble()) * 100.0)
            .roundToInt().coerceIn(0, 100)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) ?: 300
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        return DeviceMetrics(
            totalRamBytes = totalRam,
            availableRamBytes = availRam,
            usedRamPercent = usedRamPct,
            totalStorageBytes = totalStorage,
            freeStorageBytes = freeStorage,
            usedStoragePercent = usedStoragePct,
            batteryPercent = batteryPct,
            batteryTempCelsius = tempTenths / 10f,
            isCharging = isCharging
        )
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAppSettings(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Lista exclusivamente apps com atividade real recente via UsageStatsManager.
     */
    suspend fun getRecentActiveApps(): List<RecentActiveApp> = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) return@withContext emptyList()

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val windowStart = now - (3 * 60 * 60 * 1000L) // últimas 3 horas

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            windowStart,
            now
        ) ?: return@withContext emptyList()

        val pm = context.packageManager
        stats
            .filter { it.lastTimeUsed >= windowStart && it.packageName != context.packageName }
            .groupBy { it.packageName }
            .mapValues { (_, list) ->
                val lastUsed = list.maxOf { it.lastTimeUsed }
                val totalFgMs = list.sumOf { it.totalTimeInForeground }
                lastUsed to totalFgMs
            }
            .entries
            .sortedByDescending { it.value.first }
            .mapNotNull { (pkg, pair) ->
                try {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    if (!appInfo.enabled) return@mapNotNull null
                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    if (isSystem) return@mapNotNull null
                    val label = pm.getApplicationLabel(appInfo).toString()
                    val minsAgo = max(1L, (now - pair.first) / 60_000L)
                    val fgMins = max(0L, pair.second / 60_000L)
                    RecentActiveApp(
                        packageName = pkg,
                        appName = label,
                        minutesAgo = minsAgo,
                        foregroundMinutes = fgMins
                    )
                } catch (_: Exception) {
                    null
                }
            }
            .take(10)
    }
}

fun formatBytesFriendly(bytes: Long): String {
    val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1.0) {
        String.format("%.1f GB", gb)
    } else {
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        String.format("%.0f MB", mb)
    }
}
