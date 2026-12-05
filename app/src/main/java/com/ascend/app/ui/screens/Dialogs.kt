package com.ascend.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascend.app.ui.AppViewModel
import com.ascend.app.ui.components.*
import com.ascend.app.ui.theme.Neo

@Composable
fun MealDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var save by remember { mutableStateOf(true) }
    NeonDialog(
        "Log a meal", onDismiss = onDismiss, confirmText = "Add meal", accent = Neo.Amber,
        confirmEnabled = name.isNotBlank() && (kcal.toIntOrNull() ?: -1) >= 0,
        onConfirm = {
            vm.logMeal(name.trim(), kcal.toIntOrNull() ?: 0, protein.toIntOrNull() ?: 0, save)
            onDismiss()
        },
    ) {
        NeonField(name, { name = it }, "Meal (e.g. Chicken shawarma)")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonField(kcal, { kcal = it }, "Calories", Modifier.weight(1f), number = true)
            NeonField(protein, { protein = it }, "Protein (g)", Modifier.weight(1f), number = true)
        }
        Toggle("Save to quick-add meals", save, Neo.Amber) { save = it }
    }
}

@Composable
fun WorkoutDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val types = listOf("Gym", "Walk", "Run", "Cycling", "Yoga", "Swim", "HIIT", "Sport", "Other")
    var type by remember { mutableStateOf("Gym") }
    var minutes by remember { mutableStateOf("45") }
    var note by remember { mutableStateOf("") }
    NeonDialog(
        "Log a workout", onDismiss = onDismiss, confirmText = "Add workout", accent = Neo.Lime,
        confirmEnabled = (minutes.toIntOrNull() ?: 0) > 0,
        onConfirm = {
            vm.addWorkout(type, minutes.toIntOrNull() ?: 0, note.trim())
            onDismiss()
        },
    ) {
        Text("Workouts recorded on your watch sync automatically. Use this for anything else.", color = Neo.Dim, fontSize = 12.sp)
        ChipRow(types, type, Neo.Lime) { type = it }
        NeonField(minutes, { minutes = it }, "Minutes", number = true)
        NeonField(note, { note = it }, "Notes (e.g. Chest day, 5 km)")
    }
}

@Composable
fun WeightDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var kg by remember { mutableStateOf("") }
    NeonDialog(
        "Log weight", onDismiss = onDismiss, confirmText = "Save", accent = Neo.Lime,
        confirmEnabled = (kg.replace(',', '.').toDoubleOrNull() ?: 0.0) > 20.0,
        onConfirm = {
            kg.replace(',', '.').toDoubleOrNull()?.let { vm.logWeight(it) }
            onDismiss()
        },
    ) {
        NeonField(kg, { kg = it }, "Weight (kg)", number = true)
        Text("Tip: weigh yourself in the morning, before breakfast, for a consistent trend.", color = Neo.Dim, fontSize = 12.sp)
    }
}

@Composable
fun SettingsDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val d = vm.data.value
    val context = LocalContext.current
    var name by remember { mutableStateOf(d.userName) }
    var why by remember { mutableStateOf(d.why) }
    var water by remember { mutableStateOf("${d.waterGoal}") }
    var kcal by remember { mutableStateOf("${d.calorieGoal}") }
    var protein by remember { mutableStateOf("${d.proteinGoal}") }
    var steps by remember { mutableStateOf("${d.stepGoal}") }
    var workouts by remember { mutableStateOf("${d.workoutGoal}") }
    var goalWeight by remember { mutableStateOf(if (d.goalWeight > 0) "${d.goalWeight}" else "") }

    NeonDialog(
        "Settings & goals", onDismiss = onDismiss, confirmText = "Save",
        onConfirm = {
            vm.update { cur ->
                cur.copy(
                    userName = name.trim().ifBlank { cur.userName },
                    why = why.trim().ifBlank { cur.why },
                    waterGoal = water.toIntOrNull()?.coerceAtLeast(250) ?: cur.waterGoal,
                    calorieGoal = kcal.toIntOrNull()?.coerceAtLeast(500) ?: cur.calorieGoal,
                    proteinGoal = protein.toIntOrNull()?.coerceAtLeast(1) ?: cur.proteinGoal,
                    stepGoal = steps.toIntOrNull()?.coerceAtLeast(500) ?: cur.stepGoal,
                    workoutGoal = workouts.toIntOrNull()?.coerceAtLeast(1) ?: cur.workoutGoal,
                    goalWeight = goalWeight.replace(',', '.').toDoubleOrNull() ?: 0.0,
                )
            }
            onDismiss()
        },
    ) {
        NeonField(name, { name = it }, "Your name")
        NeonField(why, { why = it }, "Your why", singleLine = false)
        Label("Daily goals")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonField(water, { water = it }, "Water (ml)", Modifier.weight(1f), number = true)
            NeonField(steps, { steps = it }, "Steps", Modifier.weight(1f), number = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonField(kcal, { kcal = it }, "Calories", Modifier.weight(1f), number = true)
            NeonField(protein, { protein = it }, "Protein (g)", Modifier.weight(1f), number = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonField(workouts, { workouts = it }, "Workouts / week", Modifier.weight(1f), number = true)
            NeonField(goalWeight, { goalWeight = it }, "Goal weight (kg)", Modifier.weight(1f), number = true)
        }
        Label("Your data")
        Text("Everything is stored privately on this phone. Export a backup any time.", color = Neo.Dim, fontSize = 12.sp)
        GhostButton("Export backup (JSON)", color = Neo.Cyan, small = true) {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Ascend backup")
                putExtra(Intent.EXTRA_TEXT, vm.exportJson())
            }
            runCatching { context.startActivity(Intent.createChooser(send, "Export Ascend data")) }
        }
    }
}

@Composable
fun Toggle(label: String, on: Boolean, color: Color, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().pressable { onChange(!on) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Neo.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        val shape = RoundedCornerShape(50)
        Box(
            Modifier
                .width(48.dp)
                .height(28.dp)
                .clip(shape)
                .background(if (on) color.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.08f))
                .border(1.dp, if (on) color else Color.White.copy(alpha = 0.15f), shape)
                .padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.size(22.dp).clip(shape).background(if (on) color else Neo.Dim))
        }
    }
}
