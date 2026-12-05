@file:OptIn(ExperimentalLayoutApi::class)

package com.ascend.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.app.data.Challenge
import com.ascend.app.data.Logic
import com.ascend.app.data.Review
import com.ascend.app.data.todayDay
import com.ascend.app.ui.AppViewModel
import com.ascend.app.ui.components.*
import com.ascend.app.ui.theme.Neo
import java.time.ZoneId

@Composable
fun GrowthScreen(vm: AppViewModel) {
    val d by vm.data.collectAsStateWithLifecycle()
    val hc by vm.hc.collectAsStateWithLifecycle()
    val today = todayDay()
    val ws = Logic.weekStart(today)
    val xp = Logic.xp(d)
    val lvl = Logic.level(xp)

    var newChallenge by remember { mutableStateOf<String?>(null) }
    var completing by remember { mutableStateOf<Challenge?>(null) }

    val current = d.challenges.firstOrNull { !it.done && it.createdDay >= ws }
    val courage = d.challenges.filter { it.done }.sortedByDescending { it.doneDay ?: 0L }

    val zone = ZoneId.systemDefault()
    val hcWorkouts = hc?.workouts.orEmpty().count { it.start.atZone(zone).toLocalDate().toEpochDay() >= ws }
    val summary = Logic.weekSummary(d, ws, hcWorkouts)

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenHeader("ASCEND", "Step outside. Level up.") }

        // Level card
        item {
            GlassCard(accent = Neo.Amber) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AscendLogo(diameter = 96.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        GradientText("LEVEL $lvl", 28.sp, listOf(Neo.Amber, Neo.Magenta))
                        Text(Logic.title(lvl), color = Neo.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        NeonProgressBar(Logic.levelProgress(xp), color = Neo.Amber, color2 = Neo.Magenta)
                        Spacer(Modifier.height(4.dp))
                        Text("$xp XP · ${Logic.xpForLevel(lvl + 1) - xp} to next level", color = Neo.Dim, fontSize = 11.sp)
                    }
                }
            }
        }

        // Comfort zone challenge
        item {
            GlassCard(accent = Neo.Cyan) {
                Label("🧊 Comfort zone challenge", Neo.Cyan)
                Spacer(Modifier.height(8.dp))
                if (current != null) {
                    Text(current.title, color = Neo.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Fear before: ${current.fearBefore}/10", color = Neo.Dim, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    NeonProgressBar(current.fearBefore / 10f, color = Neo.Red, color2 = Neo.Magenta, height = 6.dp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        NeonButton("I did it! 🎉", color = Neo.Lime, color2 = Neo.Cyan) { completing = current }
                        GhostButton("Swap", small = true) { vm.deleteChallenge(current.id) }
                    }
                } else {
                    Text("Pick one uncomfortable thing for this week.", color = Neo.Text, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Logic.ideasForWeek(ws).forEach { idea -> Chip(idea, false, Neo.Cyan) { newChallenge = idea } }
                        Chip("✏️ My own…", false, Neo.Magenta) { newChallenge = "" }
                    }
                }
            }
        }

        if (courage.isNotEmpty()) {
            item { Label("Courage log") }
            items(courage, key = { it.id }) { ch ->
                val after = ch.fearAfter ?: ch.fearBefore
                GlassCard(accent = Neo.Lime, padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ch.title, color = Neo.Text, fontWeight = FontWeight.SemiBold)
                            Text("${ch.doneDay?.let { Logic.fmtDay(it) } ?: ""} · fear ${ch.fearBefore} → $after", color = Neo.Dim, fontSize = 12.sp)
                            if (ch.note.isNotBlank()) Text(ch.note, color = Neo.Text, fontSize = 12.sp)
                        }
                        val drop = ch.fearBefore - after
                        Tag(if (drop > 0) "−$drop fear" else "done", Neo.Lime)
                    }
                }
            }
        }

        // Weekly review
        item { WeeklyReview(vm, ws, summary, d.reviews[ws]) }

        // Insights
        item {
            GlassCard(accent = Neo.Violet) {
                Label("Insights", Neo.Violet)
                Spacer(Modifier.height(8.dp))
                Logic.insights(d, hc).forEach {
                    Text(it, color = Neo.Text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }

        // Achievements
        item {
            GlassCard(accent = Neo.Amber) {
                Label("Achievements", Neo.Amber)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 3,
                ) {
                    Logic.achievements(d).forEach { a ->
                        Column(
                            Modifier
                                .weight(1f)
                                .alpha(if (a.unlocked) 1f else 0.35f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (a.unlocked) Neo.Amber.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.03f))
                                .border(1.dp, if (a.unlocked) Neo.Amber.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(if (a.unlocked) a.emoji else "🔒", fontSize = 26.sp)
                            Text(a.title, color = Neo.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text(a.desc, color = Neo.Dim, fontSize = 10.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    newChallenge?.let { initial ->
        NewChallengeDialog(initial, onDismiss = { newChallenge = null }) { title, fear ->
            vm.addChallenge(title, fear)
            newChallenge = null
        }
    }
    completing?.let { ch ->
        CompleteChallengeDialog(ch, onDismiss = { completing = null }) { after, note ->
            vm.completeChallenge(ch.id, after, note)
            completing = null
        }
    }
}

@Composable
private fun WeeklyReview(vm: AppViewModel, ws: Long, s: com.ascend.app.data.WeekSummary, existing: Review?) {
    var well by remember(ws, existing) { mutableStateOf(existing?.wentWell ?: "") }
    var blocker by remember(ws, existing) { mutableStateOf(existing?.blocker ?: "") }
    var focus by remember(ws, existing) { mutableStateOf(existing?.focus ?: "") }
    var saved by remember { mutableStateOf(false) }

    GlassCard(accent = Neo.Magenta) {
        Label("Weekly review · ${Logic.fmtDay(ws)} – ${Logic.fmtDay(ws + 6)}", Neo.Magenta)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill("Study min", "${s.studyMinutes}", Neo.Violet, Modifier.weight(1f))
            StatPill("Workouts", "${s.workouts}", Neo.Lime, Modifier.weight(1f))
            StatPill("Habits", "${s.habitRate}%", Neo.Cyan, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill("Avg kcal", if (s.avgKcal > 0) "${s.avgKcal}" else "—", Neo.Amber, Modifier.weight(1f))
            StatPill("Water days", "${s.waterDays}/7", Neo.Blue, Modifier.weight(1f))
            StatPill("Challenges", "${s.challengesDone}", Neo.Magenta, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonField(well, { well = it; saved = false }, "🌟 What went well?", singleLine = false)
            NeonField(blocker, { blocker = it; saved = false }, "🧱 What got in the way?", singleLine = false)
            NeonField(focus, { focus = it; saved = false }, "🎯 One focus for next week", singleLine = false)
            NeonButton(if (saved) "Saved ✓" else "Save review", Modifier.fillMaxWidth(), color = Neo.Magenta, color2 = Neo.Violet) {
                vm.saveReview(ws, Review(well.trim(), blocker.trim(), focus.trim()))
                saved = true
            }
        }
    }
}

@Composable
private fun FearSlider(value: Float, color: Color, onChange: (Float) -> Unit) {
    Column {
        Row {
            Text("Fear level", color = Neo.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("${value.toInt()}/10", color = color, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 1f..10f,
            steps = 8,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = Color.White.copy(alpha = 0.1f),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun NewChallengeDialog(initial: String, onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    var title by remember { mutableStateOf(initial) }
    var fear by remember { mutableFloatStateOf(6f) }
    NeonDialog(
        "This week's challenge", onDismiss = onDismiss, confirmText = "Accept challenge", accent = Neo.Cyan,
        confirmEnabled = title.isNotBlank(),
        onConfirm = { onSave(title.trim(), fear.toInt()) },
    ) {
        NeonField(title, { title = it }, "Challenge")
        Text("How scary does it feel right now?", color = Neo.Dim, fontSize = 13.sp)
        FearSlider(fear, Neo.Red) { fear = it }
    }
}

@Composable
private fun CompleteChallengeDialog(ch: Challenge, onDismiss: () -> Unit, onSave: (Int, String) -> Unit) {
    var fear by remember { mutableFloatStateOf((ch.fearBefore - 3).coerceAtLeast(1).toFloat()) }
    var note by remember { mutableStateOf("") }
    NeonDialog(
        "You did it! 🎉", onDismiss = onDismiss, confirmText = "Claim +60 XP", accent = Neo.Lime,
        onConfirm = { onSave(fear.toInt(), note.trim()) },
    ) {
        Text(ch.title, color = Neo.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("Before you started it felt like ${ch.fearBefore}/10. How scary would it feel now?", color = Neo.Dim, fontSize = 13.sp)
        FearSlider(fear, Neo.Lime) { fear = it }
        NeonField(note, { note = it }, "What did you learn about yourself?", singleLine = false)
    }
}
