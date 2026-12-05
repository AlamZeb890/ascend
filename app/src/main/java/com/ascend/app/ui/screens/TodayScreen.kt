package com.ascend.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.app.data.Logic
import com.ascend.app.data.PaceStatus
import com.ascend.app.data.todayDay
import com.ascend.app.ui.AppViewModel
import com.ascend.app.ui.Tab
import com.ascend.app.ui.components.*
import com.ascend.app.ui.theme.Neo
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun TodayScreen(vm: AppViewModel, go: (Tab) -> Unit) {
    val d by vm.data.collectAsStateWithLifecycle()
    val hc by vm.hc.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val today = todayDay()

    var showSettings by remember { mutableStateOf(false) }
    var showMeal by remember { mutableStateOf(false) }
    var showWorkout by remember { mutableStateOf(false) }

    val xp = Logic.xp(d)
    val lvl = Logic.level(xp)
    val steps = hc?.stepsToday ?: 0L
    val water = d.water[today] ?: 0
    val habits = d.habits
    val habitsDone = habits.count { Logic.success(it, today) == true }
    val studyMin = d.courses.sumOf { c -> c.logs.filter { it.day == today }.sumOf { it.minutes } }
    val studied = d.courses.any { c -> c.logs.any { it.day == today } }
    val kcal = d.meals.filter { it.day == today }.sumOf { it.kcal }

    val habitP = habitsDone.toFloat() / habits.size.coerceAtLeast(1)
    val waterP = (water.toFloat() / d.waterGoal).coerceAtMost(1f)
    val stepsP = (steps.toFloat() / d.stepGoal).coerceAtMost(1f)
    val studyP = if (studied) 1f else 0f
    val power = (habitP + waterP + stepsP + studyP) / 4f

    val ws = Logic.weekStart(today)
    val challenge = d.challenges.firstOrNull { !it.done && it.createdDay >= ws }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AscendLogo(diameter = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${greeting()}, ${d.userName}", color = Neo.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), color = Neo.Dim, fontSize = 13.sp)
                }
                Box(
                    Modifier.pressable { showSettings = true }.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Settings, "Settings", tint = Neo.Dim) }
            }
        }

        // Daily power
        item {
            GlassCard(accent = Neo.Cyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeonRing(power, diameter = 136.dp, stroke = 12.dp, colors = listOf(Neo.Cyan, Neo.Violet, Neo.Magenta)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedNumber((power * 100).roundToInt(), "%", 30.sp)
                            Text("DAILY POWER", color = Neo.Dim, fontSize = 9.sp, letterSpacing = 2.sp)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        MiniStat("Habits", "$habitsDone/${habits.size}", Neo.Lime, habitP)
                        MiniStat("Water", "$water ml", Neo.Cyan, waterP)
                        MiniStat("Steps", "%,d".format(steps), Neo.Magenta, stepsP)
                        MiniStat("Study", if (studied) "$studyMin min" else "Pending", Neo.Violet, studyP)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Tag("LV $lvl", Neo.Amber)
                    Spacer(Modifier.width(8.dp))
                    Text(Logic.title(lvl), color = Neo.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("$xp XP", color = Neo.Dim, fontSize = 12.sp)
                }
                Spacer(Modifier.height(6.dp))
                NeonProgressBar(Logic.levelProgress(xp), color = Neo.Amber, color2 = Neo.Magenta, height = 6.dp)
                Spacer(Modifier.height(10.dp))
                Text("“${d.why}”", color = Neo.Dim, fontSize = 13.sp, fontStyle = FontStyle.Italic)
            }
        }

        // Quick actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction("💧", "+250 ml", Neo.Cyan, Modifier.weight(1f)) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.addWater(250)
                }
                QuickAction("🍽️", "Meal", Neo.Amber, Modifier.weight(1f)) { showMeal = true }
                QuickAction("🏋️", "Workout", Neo.Magenta, Modifier.weight(1f)) { showWorkout = true }
                QuickAction("📚", "Study", Neo.Violet, Modifier.weight(1f)) { go(Tab.LEARN) }
            }
        }

        item { HealthConnectCard(vm) }

        // Habits
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label("Today's habits")
                Spacer(Modifier.weight(1f))
                Text("See all ›", color = Neo.Lime, fontSize = 12.sp, modifier = Modifier.pressable { go(Tab.HABITS) })
            }
        }
        items(habits, key = { it.id }) { h ->
            GlassCard(accent = if (h.kind.name == "BUILD") Neo.Lime else Neo.Magenta, padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(h.icon, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(h.name, color = Neo.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("🔥 ${Logic.streak(h, today)} day streak", color = Neo.Dim, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                HabitControl(h, vm, compact = true)
            }
        }

        // Courses
        val active = d.courses.filter { !it.isComplete }
        if (active.isNotEmpty()) {
            item { Label("Learning missions") }
            items(active, key = { it.id }) { c ->
                val color = Neo.palette[c.colorIdx % Neo.palette.size]
                val pace = Logic.pace(c, today)
                GlassCard(accent = color, onClick = { go(Tab.LEARN) }, padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.name, color = Neo.Text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${(c.progress * 100).roundToInt()}%", color = color, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    NeonProgressBar(c.progress, color = color, color2 = Neo.Violet, height = 6.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(pace.label, color = paceColor(pace.status), fontSize = 12.sp)
                }
            }
        }

        // Comfort zone
        item {
            GlassCard(accent = Neo.Amber, onClick = { go(Tab.GROWTH) }) {
                Label("Comfort zone · this week", Neo.Amber)
                Spacer(Modifier.height(6.dp))
                if (challenge != null) {
                    Text(challenge.title, color = Neo.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Fear level ${challenge.fearBefore}/10 · tap when you've done it", color = Neo.Dim, fontSize = 12.sp)
                } else {
                    Text("No challenge yet. Pick one and grow 🧊", color = Neo.Text, fontSize = 15.sp)
                }
            }
        }

        item {
            Text(
                "Calories today: %,d / %,d kcal".format(kcal, d.calorieGoal),
                color = Neo.Dim, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
    }

    if (showSettings) SettingsDialog(vm) { showSettings = false }
    if (showMeal) MealDialog(vm) { showMeal = false }
    if (showWorkout) WorkoutDialog(vm) { showWorkout = false }
}

fun paceColor(s: PaceStatus): Color = when (s) {
    PaceStatus.DONE -> Neo.Amber
    PaceStatus.AHEAD -> Neo.Lime
    PaceStatus.ON_TRACK -> Neo.Cyan
    PaceStatus.BEHIND -> Neo.Magenta
    PaceStatus.OVERDUE -> Neo.Red
}

private fun greeting(): String {
    val h = LocalTime.now().hour
    return when {
        h < 5 -> "Still up"
        h < 12 -> "Good morning"
        h < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, progress: Float) {
    Column {
        Row {
            Text(label, color = Neo.Dim, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text(value, color = Neo.Text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(3.dp))
        NeonProgressBar(progress, color = color, color2 = color.copy(alpha = 0.5f), height = 5.dp)
    }
}

@Composable
private fun QuickAction(emoji: String, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    GlassCard(modifier, accent = color, onClick = onClick, padding = 12.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 24.sp)
            Spacer(Modifier.height(4.dp))
            Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
