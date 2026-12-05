package com.ascend.app.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId

data class ScreenUsage(val totalMs: Long, val top: List<Pair<String, Long>>) {
    val hours: Double get() = totalMs / 3_600_000.0
}

/** Reads the phone's own usage data (same source as Digital Wellbeing). */
class ScreenTimeManager(private val context: Context) {

    fun hasAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openSettings() {
        val i = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(i) }
    }

    private val ignored: Set<String> by lazy {
        val home = runCatching {
            context.packageManager.resolveActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0
            )?.activityInfo?.packageName
        }.getOrNull()
        setOfNotNull(home, "com.android.systemui", context.packageName)
    }

    fun usageFor(day: LocalDate): ScreenUsage {
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return ScreenUsage(0, emptyList())
        val zone = ZoneId.systemDefault()
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = minOf(day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), System.currentTimeMillis())
        if (end <= start) return ScreenUsage(0, emptyList())

        val events = usm.queryEvents(start, end)
        val e = UsageEvents.Event()
        val open = HashMap<String, Long>()
        val totals = HashMap<String, Long>()

        fun close(pkg: String, at: Long) {
            val s = open.remove(pkg) ?: return
            if (at > s) totals[pkg] = (totals[pkg] ?: 0L) + (at - s)
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            val pkg = e.packageName ?: continue
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> if (pkg !in ignored) open[pkg] = e.timeStamp
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> close(pkg, e.timeStamp)
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> open.keys.toList().forEach { close(it, e.timeStamp) }
            }
        }
        // Apps still open right now (only meaningful for today)
        open.keys.toList().forEach { close(it, end) }

        val top = totals.entries.sortedByDescending { it.value }.take(3).map { label(it.key) to it.value }
        return ScreenUsage(totals.values.sum(), top)
    }

    private fun label(pkg: String): String = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrElse { pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() } }
}
