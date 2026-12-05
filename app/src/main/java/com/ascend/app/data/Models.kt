package com.ascend.app.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()
fun todayDay(): Long = LocalDate.now().toEpochDay()

@Serializable
enum class HabitKind { BUILD, BREAK }

/** CHECK = yes/no, GOAL = reach at least target, LIMIT = stay at or under target */
@Serializable
enum class HabitMode { CHECK, GOAL, LIMIT }

@Serializable
data class CourseLog(
    val id: String = newId(),
    val day: Long,
    val units: Int,
    val minutes: Int,
    val note: String = "",
    val takeaway: String = "",
)

@Serializable
data class Course(
    val id: String = newId(),
    val name: String,
    val platform: String = "",
    val totalUnits: Int,
    val unitLabel: String = "lessons",
    val startDay: Long,
    val targetDay: Long,
    val colorIdx: Int = 0,
    val logs: List<CourseLog> = emptyList(),
) {
    val doneUnits: Int get() = logs.sumOf { it.units }.coerceIn(0, totalUnits.coerceAtLeast(0))
    val progress: Float get() = if (totalUnits <= 0) 0f else doneUnits.toFloat() / totalUnits
    val totalMinutes: Int get() = logs.sumOf { it.minutes }
    val isComplete: Boolean get() = totalUnits > 0 && doneUnits >= totalUnits
}

@Serializable
data class Slip(val day: Long, val trigger: String)

@Serializable
data class Habit(
    val id: String = newId(),
    val name: String,
    val icon: String,
    val kind: HabitKind,
    val mode: HabitMode,
    val target: Double = 1.0,
    val unit: String = "",
    /** "screen_time" or "bedtime" = filled in automatically */
    val auto: String? = null,
    val entries: Map<Long, Double> = emptyMap(),
    val slips: List<Slip> = emptyList(),
)

@Serializable
data class Meal(
    val id: String = newId(),
    val day: Long,
    val name: String,
    val kcal: Int,
    val protein: Int = 0,
)

@Serializable
data class SavedMeal(val name: String, val kcal: Int, val protein: Int = 0)

@Serializable
data class Workout(
    val id: String = newId(),
    val day: Long,
    val type: String,
    val minutes: Int,
    val note: String = "",
)

@Serializable
data class Challenge(
    val id: String = newId(),
    val title: String,
    val createdDay: Long,
    val fearBefore: Int,
    val fearAfter: Int? = null,
    val done: Boolean = false,
    val doneDay: Long? = null,
    val note: String = "",
)

@Serializable
data class Review(val wentWell: String = "", val blocker: String = "", val focus: String = "")

@Serializable
data class AppData(
    val onboarded: Boolean = false,
    val userName: String = "",
    val why: String = "Become 1% better every day.",
    val courses: List<Course> = emptyList(),
    val habits: List<Habit> = defaultHabits(),
    val water: Map<Long, Int> = emptyMap(),
    val waterGoal: Int = 3000,
    val meals: List<Meal> = emptyList(),
    val savedMeals: List<SavedMeal> = defaultSavedMeals(),
    val calorieGoal: Int = 2000,
    val proteinGoal: Int = 120,
    val weights: Map<Long, Double> = emptyMap(),
    val goalWeight: Double = 0.0,
    val workouts: List<Workout> = emptyList(),
    val stepGoal: Int = 8000,
    val workoutGoal: Int = 4,
    val challenges: List<Challenge> = emptyList(),
    val reviews: Map<Long, Review> = emptyMap(),
)

fun defaultHabits(): List<Habit> = listOf(
    Habit(name = "Screen time", icon = "📱", kind = HabitKind.BREAK, mode = HabitMode.LIMIT, target = 3.0, unit = "h", auto = "screen_time"),
    Habit(name = "Sugar", icon = "🍬", kind = HabitKind.BREAK, mode = HabitMode.LIMIT, target = 1.0, unit = "servings"),
    Habit(name = "In bed by 23:00", icon = "🌙", kind = HabitKind.BUILD, mode = HabitMode.CHECK, auto = "bedtime"),
    Habit(name = "Read 20 minutes", icon = "📖", kind = HabitKind.BUILD, mode = HabitMode.CHECK),
)

fun defaultSavedMeals(): List<SavedMeal> = listOf(
    SavedMeal("Oats & banana", 350, 12),
    SavedMeal("Chicken & rice", 600, 45),
    SavedMeal("Greek yogurt", 150, 15),
    SavedMeal("Eggs (3) & toast", 380, 22),
    SavedMeal("Protein shake", 180, 25),
)
