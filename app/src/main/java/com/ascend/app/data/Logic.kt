package com.ascend.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class PaceStatus { DONE, AHEAD, ON_TRACK, BEHIND, OVERDUE }

data class Pace(val status: PaceStatus, val label: String, val perWeek: Double, val daysLeft: Long)

data class Achievement(val emoji: String, val title: String, val desc: String, val unlocked: Boolean)

data class WeekSummary(
    val studyMinutes: Int,
    val studyUnits: Int,
    val workouts: Int,
    val avgKcal: Int,
    val waterDays: Int,
    val habitRate: Int,
    val challengesDone: Int,
)

object Logic {
    private val dayFmt = DateTimeFormatter.ofPattern("d MMM")

    fun fmtDay(day: Long): String = LocalDate.ofEpochDay(day).format(dayFmt)

    fun fmtNum(v: Double): String = if (v == floor(v)) v.toInt().toString() else String.format("%.1f", v)

    fun weekStart(day: Long): Long = LocalDate.ofEpochDay(day).with(DayOfWeek.MONDAY).toEpochDay()

    // ---------- Habits ----------

    fun success(h: Habit, day: Long): Boolean? {
        val v = h.entries[day] ?: return null
        return when (h.mode) {
            HabitMode.CHECK -> v >= 1.0
            HabitMode.GOAL -> v >= h.target
            HabitMode.LIMIT -> v <= h.target
        }
    }

    /**
     * Consecutive successful days. Today only counts once it's a success (an unlogged
     * today never breaks a streak). One "grace day" per 7 days keeps a long streak alive.
     */
    fun streak(h: Habit, today: Long = todayDay()): Int {
        var d = if (success(h, today) == true) today else today - 1
        var streak = 0
        var lastGrace: Long? = null
        var guard = 0
        while (guard++ < 3650) {
            if (success(h, d) == true) {
                streak++
            } else {
                val g = lastGrace
                if (g == null || g - d >= 7) lastGrace = d else break
            }
            d--
        }
        return streak
    }

    fun last(h: Habit, days: Int, today: Long = todayDay()): List<Boolean?> =
        (days - 1 downTo 0).map { success(h, today - it) }

    // ---------- Learning ----------

    fun pace(c: Course, today: Long = todayDay()): Pace {
        val remaining = c.totalUnits - c.doneUnits
        val daysLeft = c.targetDay - today
        if (remaining <= 0) return Pace(PaceStatus.DONE, "Completed 🏆", 0.0, daysLeft)
        if (daysLeft < 0) return Pace(PaceStatus.OVERDUE, "Past target · $remaining ${c.unitLabel} left", remaining.toDouble(), daysLeft)
        val perWeek = remaining.toDouble() / maxOf(1L, daysLeft) * 7.0
        val span = maxOf(1L, c.targetDay - c.startDay)
        val elapsed = (today - c.startDay).coerceIn(0L, span)
        val expected = c.totalUnits * elapsed.toDouble() / span
        val diff = c.doneUnits - expected
        return when {
            diff >= 1.0 -> Pace(PaceStatus.AHEAD, "${diff.roundToInt()} ahead of plan ⚡", perWeek, daysLeft)
            diff <= -1.0 -> Pace(PaceStatus.BEHIND, "${(-diff).roundToInt()} ${c.unitLabel} behind plan", perWeek, daysLeft)
            else -> Pace(PaceStatus.ON_TRACK, "On track ✓", perWeek, daysLeft)
        }
    }

    // ---------- XP & levels ----------

    fun xp(d: AppData): Int {
        val study = d.courses.sumOf { it.doneUnits } * 10 + d.courses.sumOf { it.totalMinutes } / 5
        val courseDone = d.courses.count { it.isComplete } * 150
        val habits = d.habits.sumOf { h -> h.entries.keys.count { success(h, it) == true } } * 5
        val workouts = d.workouts.size * 15
        val water = d.water.count { it.value >= d.waterGoal } * 5
        val challenges = d.challenges.count { it.done } * 60
        val reviews = d.reviews.size * 25
        return study + courseDone + habits + workouts + water + challenges + reviews
    }

    fun level(xp: Int): Int = floor(sqrt(xp / 60.0)).toInt() + 1
    fun xpForLevel(level: Int): Int = (level - 1) * (level - 1) * 60

    fun levelProgress(xp: Int): Float {
        val l = level(xp)
        val a = xpForLevel(l)
        val b = xpForLevel(l + 1)
        return ((xp - a).toFloat() / (b - a)).coerceIn(0f, 1f)
    }

    fun title(level: Int): String = when {
        level >= 20 -> "Legend"
        level >= 15 -> "Ascendant"
        level >= 10 -> "Vanguard"
        level >= 6 -> "Challenger"
        level >= 3 -> "Explorer"
        else -> "Initiate"
    }

    // ---------- Comfort zone ----------

    val challengeIdeas = listOf(
        "Take a cold shower", "Start a talk with a stranger", "Eat alone at a restaurant",
        "Speak up first in a meeting", "Try a sport you've never played", "Post something you created",
        "Wake up at 5:30 for 3 days", "Phone-free day", "Ask for honest feedback",
        "Learn & cook a new dish", "Go to an event alone", "Record yourself speaking for 2 min",
        "Say no to something you'd usually accept", "Sign up for a class", "Run further than ever before",
    )

    fun ideasForWeek(ws: Long): List<String> {
        val r = kotlin.random.Random(ws)
        return challengeIdeas.shuffled(r).take(6)
    }

    // ---------- Review & insights ----------

    fun weekSummary(d: AppData, ws: Long, hcWorkouts: Int): WeekSummary {
        val days = (ws..ws + 6)
        val logs = d.courses.flatMap { it.logs }.filter { it.day in days }
        val mealDays = d.meals.filter { it.day in days }.groupBy { it.day }
        val avg = if (mealDays.isEmpty()) 0 else mealDays.values.map { m -> m.sumOf { it.kcal } }.average().roundToInt()
        var hits = 0
        var total = 0
        d.habits.forEach { h -> days.forEach { day -> success(h, day)?.let { total++; if (it) hits++ } } }
        return WeekSummary(
            studyMinutes = logs.sumOf { it.minutes },
            studyUnits = logs.sumOf { it.units },
            workouts = d.workouts.count { it.day in days } + hcWorkouts,
            avgKcal = avg,
            waterDays = days.count { (d.water[it] ?: 0) >= d.waterGoal },
            habitRate = if (total == 0) 0 else hits * 100 / total,
            challengesDone = d.challenges.count { it.done && (it.doneDay ?: -1L) in days },
        )
    }

    fun insights(d: AppData, hc: HealthSnapshot?): List<String> {
        val out = mutableListOf<String>()
        val zone = ZoneId.systemDefault()

        // Sleep vs study
        hc?.sleeps?.takeIf { it.size >= 4 }?.let { sleeps ->
            val studyByDay = d.courses.flatMap { it.logs }.groupBy { it.day }.mapValues { e -> e.value.sumOf { it.minutes } }
            val good = mutableListOf<Int>()
            val poor = mutableListOf<Int>()
            sleeps.forEach { s ->
                val day = s.end.atZone(zone).toLocalDate().toEpochDay()
                val mins = studyByDay[day] ?: 0
                if (s.minutes >= 420) good.add(mins) else poor.add(mins)
            }
            if (good.size >= 2 && poor.size >= 2) {
                val g = good.average()
                val p = poor.average()
                if (p > 0 && g > p * 1.15) out.add("😴 After 7h+ sleep you study ${((g / p - 1) * 100).roundToInt()}% longer.")
                else if (g > 0 && p > g * 1.15) out.add("😴 Interesting: you study more after short nights. Watch for burnout.")
            }
        }

        // Strongest habit
        d.habits.map { it to streak(it) }.maxByOrNull { it.second }?.takeIf { it.second >= 3 }?.let {
            out.add("🔥 Strongest habit: ${it.first.name} with a ${it.second}-day streak.")
        }

        // Top trigger
        d.habits.flatMap { it.slips }.groupingBy { it.trigger }.eachCount().maxByOrNull { it.value }?.takeIf { it.value >= 2 }?.let {
            out.add("⚠️ Your most common slip trigger is \"${it.key}\" (${it.value}×). Plan a swap for that moment.")
        }

        // Closest course
        d.courses.filter { !it.isComplete && it.progress > 0.5f }.maxByOrNull { it.progress }?.let {
            out.add("🎯 ${it.name} is ${(it.progress * 100).roundToInt()}% done. The finish line is close!")
        }

        // Fear drop
        val done = d.challenges.filter { it.done && it.fearAfter != null }
        if (done.isNotEmpty()) {
            val drop = done.map { it.fearBefore - (it.fearAfter ?: it.fearBefore) }.average()
            out.add("🧊 On average, fear dropped by ${fmtNum((drop * 10).roundToInt() / 10.0)} points once you acted.")
        }

        if (out.isEmpty()) out.add("✨ Keep logging. Personal insights unlock after a few days of data.")
        return out
    }

    fun achievements(d: AppData): List<Achievement> {
        val anyLog = d.courses.any { it.logs.isNotEmpty() } || d.workouts.isNotEmpty() || d.habits.any { it.entries.isNotEmpty() }
        val bestStreak = d.habits.maxOfOrNull { streak(it) } ?: 0
        val doneCh = d.challenges.count { it.done }
        val studyMin = d.courses.sumOf { it.totalMinutes }
        val waterDays = d.water.count { it.value >= d.waterGoal }
        return listOf(
            Achievement("🚀", "Liftoff", "Log anything for the first time", anyLog),
            Achievement("🔥", "Week Warrior", "7-day habit streak", bestStreak >= 7),
            Achievement("💎", "Unbreakable", "30-day habit streak", bestStreak >= 30),
            Achievement("🧠", "Deep Focus", "10 hours of study", studyMin >= 600),
            Achievement("📚", "Scholar", "Finish a course", d.courses.any { it.isComplete }),
            Achievement("🧊", "Comfort Breaker", "Complete a challenge", doneCh >= 1),
            Achievement("🦁", "Fearless", "Complete 5 challenges", doneCh >= 5),
            Achievement("💧", "Hydro Hero", "Hit water goal 7 times", waterDays >= 7),
            Achievement("🏋️", "Iron Will", "Log 10 workouts", d.workouts.size >= 10),
            Achievement("🪞", "Reflector", "Write 4 weekly reviews", d.reviews.size >= 4),
        )
    }
}
