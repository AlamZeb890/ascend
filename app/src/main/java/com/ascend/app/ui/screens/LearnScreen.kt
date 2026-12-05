package com.ascend.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.ascend.app.data.Course
import com.ascend.app.data.CourseLog
import com.ascend.app.data.Logic
import com.ascend.app.data.todayDay
import com.ascend.app.ui.AppViewModel
import com.ascend.app.ui.components.*
import com.ascend.app.ui.theme.Neo
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun LearnScreen(vm: AppViewModel) {
    val d by vm.data.collectAsStateWithLifecycle()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val open = d.courses.find { it.id == openId }
    BackHandler(enabled = open != null) { openId = null }

    AnimatedContent(
        targetState = open,
        contentKey = { it?.id },
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(350)) { it / 3 } + fadeIn(tween(350))) togetherWith fadeOut(tween(150))
            } else {
                (slideInHorizontally(tween(350)) { -it / 3 } + fadeIn(tween(350))) togetherWith
                    (slideOutHorizontally(tween(250)) { it / 3 } + fadeOut(tween(200)))
            }
        },
        label = "learn",
    ) { c ->
        if (c == null) CourseList(vm) { openId = it } else CourseDetail(c, vm) { openId = null }
    }
}

@Composable
private fun CourseList(vm: AppViewModel, onOpen: (String) -> Unit) {
    val d by vm.data.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val today = todayDay()
    val ws = Logic.weekStart(today)
    val weekLogs = d.courses.flatMap { it.logs }.filter { it.day >= ws }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader("LEARNING LAB", "Every lesson is a level-up") {
                NeonButton("+ Course", small = true, color = Neo.Violet, color2 = Neo.Cyan) { showAdd = true }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPill("Minutes this week", "${weekLogs.sumOf { it.minutes }}", Neo.Violet, Modifier.weight(1f))
                StatPill("Units this week", "${weekLogs.sumOf { it.units }}", Neo.Cyan, Modifier.weight(1f))
                StatPill("Active", "${d.courses.count { !it.isComplete }}", Neo.Lime, Modifier.weight(1f))
            }
        }
        if (d.courses.isEmpty()) {
            item {
                GlassCard(accent = Neo.Violet, onClick = { showAdd = true }) {
                    Text("🚀", fontSize = 36.sp)
                    Text("No courses yet", color = Neo.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Add your first course or skill. Track progress, pace and daily notes.", color = Neo.Dim, fontSize = 13.sp)
                }
            }
        }
        items(d.courses.sortedBy { it.isComplete }, key = { it.id }) { c ->
            CourseCard(c, today) { onOpen(c.id) }
        }
    }
    if (showAdd) AddCourseDialog(vm) { showAdd = false }
}

@Composable
private fun CourseCard(c: Course, today: Long, onClick: () -> Unit) {
    val color = Neo.palette[c.colorIdx % Neo.palette.size]
    val pace = Logic.pace(c, today)
    val loggedDays = c.logs.map { it.day }.toSet()
    GlassCard(accent = color, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NeonRing(c.progress, diameter = 78.dp, stroke = 7.dp, colors = listOf(color, Neo.Violet)) {
                Text("${(c.progress * 100).roundToInt()}%", color = Neo.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, color = Neo.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (c.platform.isNotBlank()) Text(c.platform, color = color, fontSize = 12.sp)
                Text("${c.doneUnits}/${c.totalUnits} ${c.unitLabel}", color = Neo.Text, fontSize = 13.sp)
                Text("${Logic.fmtDay(c.startDay)} → ${Logic.fmtDay(c.targetDay)}", color = Neo.Dim, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Tag(pace.label, paceColor(pace.status))
            }
        }
        Spacer(Modifier.height(12.dp))
        HeatStrip((20 downTo 0).map { if (today - it in loggedDays) true else null }, color)
    }
}

@Composable
private fun CourseDetail(c: Course, vm: AppViewModel, onBack: () -> Unit) {
    val today = todayDay()
    val color = Neo.palette[c.colorIdx % Neo.palette.size]
    val pace = Logic.pace(c, today)
    var logMinutes by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.pressable(onBack).size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.ArrowBack, "Back", tint = Neo.Text) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.name, color = Neo.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (c.platform.isNotBlank()) Text(c.platform, color = color, fontSize = 12.sp)
                }
            }
        }
        item {
            GlassCard(accent = color) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    NeonRing(c.progress, diameter = 180.dp, stroke = 14.dp, colors = listOf(color, Neo.Violet, Neo.Magenta)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedNumber((c.progress * 100).roundToInt(), "%", 38.sp)
                            Text("${c.doneUnits}/${c.totalUnits} ${c.unitLabel}", color = Neo.Dim, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Tag(pace.label, paceColor(pace.status))
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill("Days left", if (pace.daysLeft >= 0) "${pace.daysLeft}" else "0", Neo.Cyan, Modifier.weight(1f))
                    StatPill("Need / week", Logic.fmtNum((pace.perWeek * 10).roundToInt() / 10.0), Neo.Amber, Modifier.weight(1f))
                    StatPill("Time spent", fmtDuration(c.totalMinutes * 60_000L), Neo.Violet, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text("Started ${Logic.fmtDay(c.startDay)} · Target ${Logic.fmtDay(c.targetDay)}", color = Neo.Dim, fontSize = 12.sp)
            }
        }
        item { FocusTimer(color) { mins -> logMinutes = mins } }
        item {
            NeonButton("✍️  Log today's progress", Modifier.fillMaxWidth(), color = color, color2 = Neo.Violet) { logMinutes = 0 }
        }
        if (c.logs.isNotEmpty()) item { Label("Daily log") }
        items(c.logs.sortedByDescending { it.day }, key = { it.id }) { log ->
            LogRow(log, c.unitLabel, color) { vm.deleteLog(c.id, log.id) }
        }
        item {
            GhostButton("Delete course", color = Neo.Red, small = true, modifier = Modifier.padding(vertical = 12.dp)) { confirmDelete = true }
        }
    }

    logMinutes?.let { m ->
        LogDialog(c, m, onDismiss = { logMinutes = null }) { log ->
            vm.addLog(c.id, log)
            logMinutes = null
        }
    }
    if (confirmDelete) {
        NeonDialog("Delete ${c.name}?", onDismiss = { confirmDelete = false }, confirmText = "Delete", accent = Neo.Red, onConfirm = {
            confirmDelete = false
            vm.deleteCourse(c.id)
            onBack()
        }) { Text("All progress and notes for this course will be removed.", color = Neo.Dim) }
    }
}

@Composable
private fun LogRow(log: CourseLog, unit: String, color: Color, onDelete: () -> Unit) {
    Row {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 6.dp)) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(color))
            Box(Modifier.width(2.dp).height(60.dp).background(color.copy(alpha = 0.25f)))
        }
        Spacer(Modifier.width(12.dp))
        GlassCard(accent = color, padding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Logic.fmtDay(log.day), color = color, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("+${log.units} $unit · ${log.minutes} min", color = Neo.Text, fontSize = 12.sp)
                Text("  ✕", color = Neo.Dim, modifier = Modifier.pressable(onDelete))
            }
            if (log.note.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(log.note, color = Neo.Text, fontSize = 13.sp)
            }
            if (log.takeaway.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text("💡 ${log.takeaway}", color = Neo.Amber, fontSize = 13.sp, fontStyle = FontStyle.Italic)
            }
        }
    }
}

@Composable
private fun FocusTimer(color: Color, onLog: (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    var preset by remember { mutableIntStateOf(25) }
    var remaining by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    val latestOnLog by rememberUpdatedState(onLog)

    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining--
        }
        if (running && remaining == 0) {
            running = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            latestOnLog(preset)
            remaining = preset * 60
        }
    }

    GlassCard(accent = color) {
        Label("Focus timer", color)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            NeonRing(remaining / (preset * 60f), diameter = 120.dp, stroke = 9.dp, colors = listOf(color, Neo.Magenta)) {
                Text(
                    "%02d:%02d".format(remaining / 60, remaining % 60),
                    color = Neo.Text, fontSize = 24.sp, fontWeight = FontWeight.Black,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 25, 45).forEach { p ->
                        val sel = p == preset
                        Box(
                            Modifier
                                .pressable { if (!running) { preset = p; remaining = p * 60 } }
                                .clip(CircleShape)
                                .background(if (sel) color.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
                                .border(1.dp, if (sel) color else Color.Transparent, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text("$p", color = if (sel) color else Neo.Dim, fontSize = 12.sp) }
                    }
                }
                NeonButton(if (running) "Pause" else "Start focus", small = true, color = color, color2 = Neo.Magenta) { running = !running }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GhostButton("Reset", small = true) { running = false; remaining = preset * 60 }
                    val spent = (preset * 60 - remaining) / 60
                    if (spent > 0) GhostButton("Log $spent min", small = true, color = color) {
                        running = false
                        remaining = preset * 60
                        onLog(spent)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Keep this screen open while focusing. Finished sessions open the log automatically.", color = Neo.Dim, fontSize = 11.sp)
    }
}

@Composable
private fun LogDialog(c: Course, minutes: Int, onDismiss: () -> Unit, onSave: (CourseLog) -> Unit) {
    var units by remember { mutableStateOf("1") }
    var mins by remember { mutableStateOf(if (minutes > 0) "$minutes" else "") }
    var note by remember { mutableStateOf("") }
    var takeaway by remember { mutableStateOf("") }
    NeonDialog(
        "Log progress · ${c.name}", onDismiss = onDismiss, confirmText = "Save log", accent = Neo.Violet,
        onConfirm = {
            onSave(
                CourseLog(
                    day = todayDay(),
                    units = units.toIntOrNull() ?: 0,
                    minutes = mins.toIntOrNull() ?: 0,
                    note = note.trim(),
                    takeaway = takeaway.trim(),
                )
            )
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonField(units, { units = it }, "${c.unitLabel.replaceFirstChar { it.uppercase() }} done", Modifier.weight(1f), number = true)
            NeonField(mins, { mins = it }, "Minutes", Modifier.weight(1f), number = true)
        }
        NeonField(note, { note = it }, "What did you do today?", singleLine = false)
        NeonField(takeaway, { takeaway = it }, "💡 Key takeaway (one line)")
    }
}

@Composable
private fun AddCourseDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("lessons") }
    var weeks by remember { mutableStateOf("8") }
    var colorIdx by remember { mutableIntStateOf(0) }

    NeonDialog(
        "New course", onDismiss = onDismiss, confirmText = "Create", accent = Neo.Violet,
        confirmEnabled = name.isNotBlank() && (total.toIntOrNull() ?: 0) > 0,
        onConfirm = {
            val start = todayDay()
            vm.addCourse(
                Course(
                    name = name.trim(),
                    platform = platform.trim(),
                    totalUnits = total.toIntOrNull() ?: 1,
                    unitLabel = unit,
                    startDay = start,
                    targetDay = start + (weeks.toIntOrNull() ?: 8).coerceAtLeast(1) * 7L,
                    colorIdx = colorIdx,
                )
            )
            onDismiss()
        },
    ) {
        NeonField(name, { name = it }, "Course or skill name")
        NeonField(platform, { platform = it }, "Platform (Udemy, Coursera, book…)")
        Label("Measured in")
        ChipRow(listOf("lessons", "modules", "chapters", "videos", "hours"), unit, Neo.Violet) { unit = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonField(total, { total = it }, "Total $unit", Modifier.weight(1f), number = true)
            NeonField(weeks, { weeks = it }, "Weeks to finish", Modifier.weight(1f), number = true)
        }
        Label("Color")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Neo.palette.forEachIndexed { i, col ->
                Box(
                    Modifier
                        .pressable { colorIdx = i }
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(col)
                        .border(3.dp, if (i == colorIdx) Color.White else Color.Transparent, CircleShape)
                )
            }
        }
    }
}
