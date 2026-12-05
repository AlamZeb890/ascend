@file:OptIn(ExperimentalLayoutApi::class)

package com.ascend.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.app.data.Habit
import com.ascend.app.data.HabitKind
import com.ascend.app.data.HabitMode
import com.ascend.app.data.Logic
import com.ascend.app.data.todayDay
import com.ascend.app.ui.AppViewModel
import com.ascend.app.ui.components.*
import com.ascend.app.ui.theme.Neo
import kotlin.math.roundToInt

@Composable
fun HabitsScreen(vm: AppViewModel) {
    val d by vm.data.collectAsStateWithLifecycle()
    val access by vm.screenAccess.collectAsStateWithLifecycle()
    val usage by vm.screenToday.collectAsStateWithLifecycle()
    val today = todayDay()

    var showAdd by remember { mutableStateOf(false) }
    var slipFor by remember { mutableStateOf<Habit?>(null) }
    var deleteFor by remember { mutableStateOf<Habit?>(null) }

    val triggers = d.habits.flatMap { it.slips }.groupingBy { it.trigger }.eachCount().entries.sortedByDescending { it.value }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader("HABIT MATRIX", "Build the good. Break the bad.") {
                NeonButton("+ Habit", small = true, color = Neo.Lime, color2 = Neo.Cyan) { showAdd = true }
            }
        }

        if (!access && d.habits.any { it.auto == "screen_time" }) {
            item {
                GlassCard(accent = Neo.Magenta) {
                    Text("📱 Track screen time automatically", color = Neo.Text, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Allow usage access once, and your daily screen time fills in by itself, no typing needed.",
                        color = Neo.Dim, fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonButton("Allow usage access", small = true, color = Neo.Magenta) { vm.screen.openSettings() }
                }
            }
        }

        if (triggers.isNotEmpty()) {
            item {
                GlassCard(accent = Neo.Red) {
                    Label("Slip triggers", Neo.Red)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        triggers.forEach { Tag("${it.key} ×${it.value}", Neo.Red) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tip: plan a 2-minute swap for \"${triggers.first().key}\" moments (walk, water, 5 deep breaths).",
                        color = Neo.Dim, fontSize = 12.sp,
                    )
                }
            }
        }

        items(d.habits, key = { it.id }) { h ->
            val color = if (h.kind == HabitKind.BUILD) Neo.Lime else Neo.Magenta
            val streak = Logic.streak(h, today)
            GlassCard(accent = color) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(h.icon, fontSize = 30.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(h.name, color = Neo.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Tag(if (h.kind == HabitKind.BUILD) "BUILD" else "BREAK", color)
                            Tag(targetText(h), Neo.Dim)
                        }
                    }
                    StreakFlame(streak)
                }
                Spacer(Modifier.height(12.dp))
                HabitControl(h, vm)
                if (h.auto == "screen_time" && usage != null && usage!!.top.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    usage!!.top.forEach { (name, ms) ->
                        Row {
                            Text(name, color = Neo.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text(fmtDuration(ms), color = Neo.Text, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                HeatStrip(Logic.last(h, 28, today), color)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Last 28 days", color = Neo.Dim, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    if (h.kind == HabitKind.BREAK) {
                        GhostButton("I slipped", small = true, color = Neo.Red) { slipFor = h }
                        Spacer(Modifier.width(8.dp))
                    }
                    GhostButton("Remove", small = true) { deleteFor = h }
                }
            }
        }

        item {
            Text(
                "Streaks allow one grace day per week, so a single miss won't reset your progress.",
                color = Neo.Dim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 12.dp),
            )
        }
    }

    if (showAdd) AddHabitDialog(vm) { showAdd = false }
    slipFor?.let { h -> SlipDialog(h, vm) { slipFor = null } }
    deleteFor?.let { h ->
        NeonDialog("Remove ${h.name}?", onDismiss = { deleteFor = null }, confirmText = "Remove", accent = Neo.Red, onConfirm = {
            vm.deleteHabit(h.id); deleteFor = null
        }) {
            Text("Its history and streak will be deleted.", color = Neo.Dim)
        }
    }
}

fun targetText(h: Habit): String = when (h.mode) {
    HabitMode.CHECK -> "Daily"
    HabitMode.GOAL -> "≥ ${Logic.fmtNum(h.target)} ${h.unit}"
    HabitMode.LIMIT -> "≤ ${Logic.fmtNum(h.target)} ${h.unit}"
}

fun fmtDuration(ms: Long): String {
    val m = ms / 60000
    return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
}

@Composable
fun StreakFlame(streak: Int) {
    val t = rememberInfiniteTransition(label = "flame")
    val s by t.animateFloat(1f, 1.15f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "fs")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (streak > 0) "🔥" else "·",
            fontSize = 24.sp,
            color = Neo.Dim,
            modifier = Modifier.graphicsLayer { val k = if (streak > 0) s else 1f; scaleX = k; scaleY = k },
        )
        Text("$streak", color = if (streak > 0) Neo.Amber else Neo.Dim, fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text("streak", color = Neo.Dim, fontSize = 10.sp)
    }
}

/** The interactive "log it" control for a habit (shared with the Today screen). */
@Composable
fun HabitControl(h: Habit, vm: AppViewModel, compact: Boolean = false) {
    val today = todayDay()
    val haptic = LocalHapticFeedback.current
    val color = if (h.kind == HabitKind.BUILD) Neo.Lime else Neo.Magenta
    val value = h.entries[today]
    val ok = Logic.success(h, today)

    when {
        h.auto == "screen_time" -> {
            val v = value ?: 0.0
            val over = v > h.target
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${Logic.fmtNum(v)} h", color = if (over) Neo.Red else color, fontSize = if (compact) 18.sp else 24.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(8.dp))
                Text("of ${Logic.fmtNum(h.target)} h limit · auto", color = Neo.Dim, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
            NeonProgressBar((v / h.target).toFloat(), color = if (over) Neo.Red else color, color2 = if (over) Neo.Magenta else Neo.Cyan, height = 6.dp)
        }

        h.mode == HabitMode.CHECK -> {
            val done = (value ?: 0.0) >= 1.0
            val pop = remember { Animatable(1f) }
            LaunchedEffect(done) {
                if (done) {
                    pop.snapTo(0.85f)
                    pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 300f))
                }
            }
            val slipped = value != null && value < 1.0
            val label = when {
                h.auto == "bedtime" && value == null -> "Waiting for sleep data…"
                done && h.kind == HabitKind.BREAK -> "✓ Clean day"
                done -> "✓ Done today"
                slipped -> "Slipped today · tap to reset"
                h.kind == HabitKind.BREAK -> "Mark clean day"
                else -> "Mark as done"
            }
            val shape = RoundedCornerShape(50)
            Box(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .pressable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (slipped) vm.setHabitValue(h.id, 1.0) else vm.toggleCheck(h.id)
                    }
                    .clip(shape)
                    .background(if (done) color.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f))
                    .border(1.dp, if (done) color else if (slipped) Neo.Red else Color.White.copy(alpha = 0.15f), shape)
                    .padding(vertical = if (compact) 9.dp else 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (done) color else if (slipped) Neo.Red else Neo.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        else -> {
            val v = value ?: 0.0
            val step = if (h.unit == "h" || h.target < 3) 0.5 else 1.0
            val good = ok == true
            val numColor = when {
                value == null -> Neo.Text
                good -> color
                else -> Neo.Red
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton("−", color = Neo.Dim, size = if (compact) 38.dp else 44.dp) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    vm.setHabitValue(h.id, v - step)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(
                        targetState = v,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut())
                            } else {
                                (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
                            }
                        },
                        label = "value",
                    ) { num ->
                        Text(Logic.fmtNum(num), color = numColor, fontSize = if (compact) 22.sp else 28.sp, fontWeight = FontWeight.Black)
                    }
                    Text(
                        if (h.mode == HabitMode.LIMIT) "${h.unit} · limit ${Logic.fmtNum(h.target)}" else "${h.unit} · goal ${Logic.fmtNum(h.target)}",
                        color = Neo.Dim, fontSize = 11.sp,
                    )
                }
                RoundIconButton("+", color = color, size = if (compact) 38.dp else 44.dp) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    vm.setHabitValue(h.id, v + step)
                }
            }
        }
    }
}

@Composable
private fun SlipDialog(h: Habit, vm: AppViewModel, onDismiss: () -> Unit) {
    val options = listOf("Bored", "Stressed", "Tired", "Social", "Craving", "Late night", "Habit loop", "Other")
    var sel by remember { mutableStateOf<String?>(null) }
    NeonDialog(
        "What triggered it?", onDismiss = onDismiss, confirmText = "Log slip", accent = Neo.Red,
        confirmEnabled = sel != null,
        onConfirm = { sel?.let { vm.addSlip(h.id, it) }; onDismiss() },
    ) {
        Text("No judgement. Knowing your triggers is how you beat them.", color = Neo.Dim, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> Chip(o, sel == o, Neo.Red) { sel = o } }
        }
    }
}

@Composable
private fun AddHabitDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val icons = listOf("💪", "📖", "🧘", "🚶", "💧", "🥗", "😴", "📱", "🍬", "☕", "🚭", "🎮", "✍️", "🧠", "🌅", "🎯")
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("🎯") }
    var kind by remember { mutableStateOf(HabitKind.BUILD) }
    var mode by remember { mutableStateOf(HabitMode.CHECK) }
    var target by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("") }

    NeonDialog(
        "New habit", onDismiss = onDismiss, confirmText = "Create", accent = Neo.Lime,
        confirmEnabled = name.isNotBlank(),
        onConfirm = {
            vm.addHabit(
                Habit(
                    name = name.trim(), icon = icon, kind = kind, mode = mode,
                    target = target.toDoubleOrNull() ?: 1.0, unit = unit.trim(),
                )
            )
            onDismiss()
        },
    ) {
        NeonField(name, { name = it }, "Habit name (e.g. Gym, No soda)")
        Label("Icon")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            icons.forEach { i ->
                val sel = i == icon
                Box(
                    Modifier
                        .pressable { icon = i }
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) Neo.Lime.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
                        .border(1.dp, if (sel) Neo.Lime else Color.Transparent, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(i, fontSize = 20.sp) }
            }
        }
        Label("Type")
        ChipRow(listOf("Build a good habit", "Break a bad habit"), if (kind == HabitKind.BUILD) "Build a good habit" else "Break a bad habit", Neo.Lime) {
            kind = if (it.startsWith("Build")) HabitKind.BUILD else HabitKind.BREAK
        }
        Label("Tracking")
        val modeLabels = mapOf(HabitMode.CHECK to "Yes / No", HabitMode.GOAL to "Reach a number", HabitMode.LIMIT to "Stay under a limit")
        ChipRow(modeLabels.values.toList(), modeLabels[mode], Neo.Cyan) { l ->
            mode = modeLabels.entries.first { it.value == l }.key
        }
        if (mode != HabitMode.CHECK) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonField(target, { target = it }, if (mode == HabitMode.GOAL) "Goal" else "Limit", Modifier.weight(1f), number = true)
                NeonField(unit, { unit = it }, "Unit (cups, h, km…)", Modifier.weight(1f))
            }
        }
    }
}

@Suppress("unused")
private fun pct(v: Double): Int = (v * 100).roundToInt()
