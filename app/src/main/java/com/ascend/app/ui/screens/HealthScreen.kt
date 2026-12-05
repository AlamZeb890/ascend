@file:OptIn(ExperimentalLayoutApi::class)

package com.ascend.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.app.data.Logic
import com.ascend.app.data.todayDay
import com.ascend.app.ui.AppViewModel
import com.ascend.app.ui.HcState
import com.ascend.app.ui.components.*
import com.ascend.app.ui.theme.Neo
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HealthScreen(vm: AppViewModel) {
    var section by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader("HEALTH CORE", "Synced from your watch + quick logs")
        Spacer(Modifier.height(12.dp))
        SegmentedTabs(listOf("Exercise", "Diet", "Body"), section) { section = it }
        Spacer(Modifier.height(12.dp))
        AnimatedContent(
            targetState = section,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) },
            label = "health",
        ) { s ->
            when (s) {
                0 -> ExerciseSection(vm)
                1 -> DietSection(vm)
                else -> BodySection(vm)
            }
        }
    }
}

@Composable
private fun SegmentedTabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.06f))
    ) {
        val w = maxWidth / items.size
        val x by animateDpAsState(w * selected, spring(dampingRatio = 0.7f, stiffness = 400f), label = "seg")
        Box(
            Modifier
                .offset(x = x)
                .width(w)
                .fillMaxHeight()
                .padding(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(Neo.Magenta, Neo.Violet)))
        )
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { i, label ->
                Box(Modifier.weight(1f).fillMaxHeight().pressable { onSelect(i) }, contentAlignment = Alignment.Center) {
                    Text(label, color = if (i == selected) Color.White else Neo.Dim, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

/** Connect / sync status for Health Connect (Huawei Watch data). */
@Composable
fun HealthConnectCard(vm: AppViewModel) {
    val state by vm.hcState.collectAsStateWithLifecycle()
    val hc by vm.hc.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        vm.refresh()
    }

    fun openStore(pkg: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")))
            }
        }
    }

    when (state) {
        HcState.READY -> {
            val t = rememberInfiniteTransition(label = "sync")
            val a by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "dot")
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).graphicsLayer { alpha = a }.clip(CircleShape).background(Neo.Lime))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (syncing) "Syncing watch data…" else "⌚ Watch synced · ${timeAgo(hc?.syncedAt)}",
                        color = Neo.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f),
                    )
                    Text("SYNC", color = Neo.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pressable { vm.refresh() })
                }
                if (hc?.isEmpty == true) {
                    Spacer(Modifier.height(8.dp))
                    GlassCard(accent = Neo.Amber, padding = 12.dp) {
                        Text("No watch data yet?", color = Neo.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "Install Health Sync and set Huawei Health as source → Health Connect as destination. Data then flows here automatically.",
                            color = Neo.Dim, fontSize = 12.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonButton("Get Health Sync", small = true, color = Neo.Amber, color2 = Neo.Magenta) { openStore("nl.appyhapps.healthsync") }
                    }
                }
            }
        }

        HcState.NEEDS_PERMISSION -> GlassCard(accent = Neo.Magenta) {
            Text("⌚ Connect your Huawei Watch D3", color = Neo.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Steps, workouts, sleep, heart rate, weight and blood pressure flow in automatically:\nHuawei Health → Health Sync → Health Connect → Ascend",
                color = Neo.Dim, fontSize = 13.sp,
            )
            Spacer(Modifier.height(10.dp))
            NeonButton("Connect health data", color = Neo.Magenta) { launcher.launch(vm.health.permissions) }
        }

        HcState.UPDATE_REQUIRED -> GlassCard(accent = Neo.Amber) {
            Text("Health Connect needs an update", color = Neo.Text, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            NeonButton("Update", small = true, color = Neo.Amber) { openStore("com.google.android.apps.healthdata") }
        }

        HcState.UNAVAILABLE -> GlassCard(accent = Neo.Dim) {
            Text("Health Connect isn't available on this phone. You can still log everything manually.", color = Neo.Dim, fontSize = 13.sp)
        }

        HcState.CHECKING -> Unit
    }
}

fun timeAgo(ms: Long?): String {
    if (ms == null) return "never"
    val m = (System.currentTimeMillis() - ms) / 60000
    return when {
        m < 1 -> "just now"
        m < 60 -> "${m}m ago"
        m < 1440 -> "${m / 60}h ago"
        else -> "${m / 1440}d ago"
    }
}

private fun dayLabel(d: LocalDate): String = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())

// ---------------------------------------------------------------- Exercise

@Composable
private fun ExerciseSection(vm: AppViewModel) {
    val d by vm.data.collectAsStateWithLifecycle()
    val hc by vm.hc.collectAsStateWithLifecycle()
    var showWorkout by remember { mutableStateOf(false) }
    val today = todayDay()
    val zone = ZoneId.systemDefault()
    val steps = hc?.stepsToday ?: 0L

    data class Row7(val id: String?, val name: String, val day: Long, val minutes: Int, val auto: Boolean)

    val weekAgo = today - 6
    val list = (hc?.workouts.orEmpty().map { Row7(null, it.name, it.start.atZone(zone).toLocalDate().toEpochDay(), it.minutes, true) } +
        d.workouts.filter { it.day >= weekAgo }.map { Row7(it.id, it.type, it.day, it.minutes, false) })
        .filter { it.day >= weekAgo }
        .sortedByDescending { it.day }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item { HealthConnectCard(vm) }
        item {
            GlassCard(accent = Neo.Magenta) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeonRing((steps.toFloat() / d.stepGoal), diameter = 140.dp, stroke = 12.dp, colors = listOf(Neo.Magenta, Neo.Violet, Neo.Cyan)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedNumber(steps.toInt(), size = 24.sp)
                            Text("of %,d steps".format(d.stepGoal), color = Neo.Dim, fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatPill("Distance", "%.1f km".format(hc?.distanceKm ?: 0.0), Neo.Cyan)
                        StatPill("Active burn", "${(hc?.activeKcal ?: 0.0).roundToInt()} kcal", Neo.Amber)
                    }
                }
            }
        }
        hc?.steps7?.takeIf { it.isNotEmpty() }?.let { s7 ->
            item {
                GlassCard(accent = Neo.Cyan) {
                    Label("Steps · last 7 days")
                    Spacer(Modifier.height(10.dp))
                    BarChart(s7.map { it.second.toFloat() }, s7.map { dayLabel(it.first) }, color = Neo.Magenta, goal = d.stepGoal.toFloat())
                }
            }
        }
        item {
            val count = list.size
            GlassCard(accent = Neo.Lime) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Label("Workouts · 7 days", Neo.Lime)
                        Text("$count of ${d.workoutGoal}", color = Neo.Text, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    }
                    NeonButton("+ Log", small = true, color = Neo.Lime, color2 = Neo.Cyan) { showWorkout = true }
                }
                Spacer(Modifier.height(8.dp))
                NeonProgressBar(count.toFloat() / d.workoutGoal.coerceAtLeast(1), color = Neo.Lime, color2 = Neo.Cyan)
            }
        }
        items(list) { w ->
            GlassCard(accent = if (w.auto) Neo.Cyan else Neo.Lime, padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(workoutEmoji(w.name), fontSize = 24.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(w.name, color = Neo.Text, fontWeight = FontWeight.SemiBold)
                        Text("${Logic.fmtDay(w.day)} · ${w.minutes} min", color = Neo.Dim, fontSize = 12.sp)
                    }
                    if (w.auto) Tag("⌚ watch", Neo.Cyan)
                    else Text("✕", color = Neo.Dim, modifier = Modifier.pressable { w.id?.let { vm.deleteWorkout(it) } }.padding(8.dp))
                }
            }
        }
    }
    if (showWorkout) WorkoutDialog(vm) { showWorkout = false }
}

fun workoutEmoji(name: String): String {
    val n = name.lowercase()
    return when {
        "walk" in n -> "🚶"
        "run" in n -> "🏃"
        "cycl" in n || "bik" in n -> "🚴"
        "swim" in n -> "🏊"
        "yoga" in n -> "🧘"
        "hike" in n -> "🥾"
        "gym" in n || "strength" in n || "weight" in n -> "🏋️"
        else -> "⚡"
    }
}

// ---------------------------------------------------------------- Diet

@Composable
private fun DietSection(vm: AppViewModel) {
    val d by vm.data.collectAsStateWithLifecycle()
    var showMeal by remember { mutableStateOf(false) }
    val today = todayDay()
    val meals = d.meals.filter { it.day == today }
    val kcal = meals.sumOf { it.kcal }
    val protein = meals.sumOf { it.protein }
    val water = d.water[today] ?: 0

    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
        item {
            GlassCard(accent = Neo.Amber) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeonRing(kcal.toFloat() / d.calorieGoal, diameter = 130.dp, stroke = 11.dp, colors = listOf(Neo.Amber, Neo.Magenta)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedNumber(kcal, size = 24.sp)
                            Text("of %,d kcal".format(d.calorieGoal), color = Neo.Dim, fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val left = d.calorieGoal - kcal
                        Text(if (left >= 0) "$left kcal left" else "${-left} kcal over", color = if (left >= 0) Neo.Lime else Neo.Red, fontWeight = FontWeight.Bold)
                        Text("Protein $protein / ${d.proteinGoal} g", color = Neo.Dim, fontSize = 12.sp)
                        NeonProgressBar(protein.toFloat() / d.proteinGoal.coerceAtLeast(1), color = Neo.Violet, color2 = Neo.Cyan, height = 6.dp)
                    }
                }
            }
        }
        item {
            GlassCard(accent = Neo.Cyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WaterOrb(water.toFloat() / d.waterGoal, diameter = 130.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("%,d".format(water), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                            Text("of %,d ml".format(d.waterGoal), color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonButton("+250 ml", small = true) { vm.addWater(250) }
                        NeonButton("+500 ml", small = true, color = Neo.Blue, color2 = Neo.Cyan) { vm.addWater(500) }
                        GhostButton("−250", small = true) { vm.addWater(-250) }
                    }
                }
            }
        }
        item {
            GlassCard(accent = Neo.Amber) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label("Quick add · saved meals", Neo.Amber)
                    Spacer(Modifier.weight(1f))
                    NeonButton("+ Meal", small = true, color = Neo.Amber, color2 = Neo.Magenta) { showMeal = true }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.savedMeals.forEach { m ->
                        Chip("${m.name} · ${m.kcal}", false, Neo.Amber) { vm.logMeal(m.name, m.kcal, m.protein, false) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Tap a meal to log it instantly.", color = Neo.Dim, fontSize = 11.sp)
            }
        }
        if (meals.isNotEmpty()) item { Label("Eaten today") }
        items(meals, key = { it.id }) { m ->
            GlassCard(accent = Neo.Amber, padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.name, color = Neo.Text, fontWeight = FontWeight.SemiBold)
                        Text("${m.kcal} kcal · ${m.protein} g protein", color = Neo.Dim, fontSize = 12.sp)
                    }
                    Text("✕", color = Neo.Dim, modifier = Modifier.pressable { vm.deleteMeal(m.id) }.padding(8.dp))
                }
            }
        }
    }
    if (showMeal) MealDialog(vm) { showMeal = false }
}

// ---------------------------------------------------------------- Body

@Composable
private fun BodySection(vm: AppViewModel) {
    val d by vm.data.collectAsStateWithLifecycle()
    val hc by vm.hc.collectAsStateWithLifecycle()
    var showWeight by remember { mutableStateOf(false) }
    val zone = ZoneId.systemDefault()

    // Merge watch/scale weights with manual entries
    val merged = (hc?.weights.orEmpty().associate { it.first.toEpochDay() to it.second } + d.weights).toSortedMap()
    val latest = merged.entries.lastOrNull()
    val monthAgo = merged.entries.firstOrNull { it.key >= (latest?.key ?: 0L) - 30 }

    // Sleep per night (by wake-up date)
    val nights = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
    val sleepByDay = hc?.sleeps.orEmpty().groupBy { it.end.atZone(zone).toLocalDate() }.mapValues { e -> e.value.sumOf { it.minutes } }
    val lastSleep = hc?.sleeps?.maxByOrNull { it.end }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
        item {
            GlassCard(accent = Neo.Lime) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Label("Weight", Neo.Lime)
                        Text(latest?.let { "${Logic.fmtNum((it.value * 10).roundToInt() / 10.0)} kg" } ?: "— kg", color = Neo.Text, fontSize = 30.sp, fontWeight = FontWeight.Black)
                        if (latest != null && monthAgo != null && monthAgo.key != latest.key) {
                            val diff = (latest.value - monthAgo.value)
                            Text(
                                "${if (diff <= 0) "▼" else "▲"} ${Logic.fmtNum((kotlin.math.abs(diff) * 10).roundToInt() / 10.0)} kg in 30 days",
                                color = if (diff <= 0) Neo.Lime else Neo.Amber, fontSize = 12.sp,
                            )
                        }
                        if (d.goalWeight > 0) Text("Goal: ${Logic.fmtNum(d.goalWeight)} kg", color = Neo.Dim, fontSize = 12.sp)
                    }
                    NeonButton("Log", small = true, color = Neo.Lime, color2 = Neo.Cyan) { showWeight = true }
                }
                if (merged.size >= 2) {
                    Spacer(Modifier.height(10.dp))
                    Sparkline(merged.values.toList().takeLast(60).map { it.toFloat() }, color = Neo.Lime)
                    Text("Trend matters more than any single day.", color = Neo.Dim, fontSize = 11.sp)
                }
            }
        }
        item {
            GlassCard(accent = Neo.Violet) {
                Label("Sleep", Neo.Violet)
                if (lastSleep != null) {
                    val tf = DateTimeFormatter.ofPattern("HH:mm")
                    Text("${lastSleep.minutes / 60}h ${lastSleep.minutes % 60}m", color = Neo.Text, fontSize = 30.sp, fontWeight = FontWeight.Black)
                    Text(
                        "Bed ${lastSleep.start.atZone(zone).format(tf)} → up ${lastSleep.end.atZone(zone).format(tf)}",
                        color = Neo.Dim, fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    BarChart(nights.map { (sleepByDay[it] ?: 0L) / 60f }, nights.map { dayLabel(it) }, color = Neo.Violet, goal = 7f, height = 100.dp)
                } else {
                    Text("Sleep from your watch will appear here after syncing.", color = Neo.Dim, fontSize = 13.sp)
                }
            }
        }
        item {
            GlassCard(accent = Neo.Red) {
                Label("Heart", Neo.Red)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatPill("Resting HR", hc?.restingHr?.let { "$it bpm" } ?: "—", Neo.Red, Modifier.weight(1f))
                    StatPill("Avg HR today", hc?.avgHr?.let { "$it bpm" } ?: "—", Neo.Magenta, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                val bp = hc?.bloodPressure
                if (bp != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${bp.first.roundToInt()}/${bp.second.roundToInt()}", color = Neo.Text, fontSize = 26.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(8.dp))
                        Text("mmHg · ${timeAgoInstant(hc?.bpTime)}", color = Neo.Dim, fontSize = 12.sp)
                    }
                } else {
                    Text("Blood pressure: measure on your D3. It shows here if Health Sync passes it through.", color = Neo.Dim, fontSize = 12.sp)
                }
            }
        }
    }
    if (showWeight) WeightDialog(vm) { showWeight = false }
}

private fun timeAgoInstant(i: Instant?): String = timeAgo(i?.toEpochMilli())
