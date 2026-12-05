package com.ascend.app.ui

import android.app.Application
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ascend.app.data.AppData
import com.ascend.app.data.Challenge
import com.ascend.app.data.Course
import com.ascend.app.data.CourseLog
import com.ascend.app.data.Habit
import com.ascend.app.data.HabitKind
import com.ascend.app.data.HabitMode
import com.ascend.app.data.HealthManager
import com.ascend.app.data.HealthSnapshot
import com.ascend.app.data.Meal
import com.ascend.app.data.Repository
import com.ascend.app.data.Review
import com.ascend.app.data.SavedMeal
import com.ascend.app.data.ScreenTimeManager
import com.ascend.app.data.ScreenUsage
import com.ascend.app.data.Slip
import com.ascend.app.data.Workout
import com.ascend.app.data.todayDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class HcState { CHECKING, UNAVAILABLE, UPDATE_REQUIRED, NEEDS_PERMISSION, READY }

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)
    val health = HealthManager(app)
    val screen = ScreenTimeManager(app)

    private val _data = MutableStateFlow(repo.load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private val _hc = MutableStateFlow<HealthSnapshot?>(null)
    val hc: StateFlow<HealthSnapshot?> = _hc.asStateFlow()

    private val _hcState = MutableStateFlow(HcState.CHECKING)
    val hcState: StateFlow<HcState> = _hcState.asStateFlow()

    private val _screenAccess = MutableStateFlow(false)
    val screenAccess: StateFlow<Boolean> = _screenAccess.asStateFlow()

    private val _screenToday = MutableStateFlow<ScreenUsage?>(null)
    val screenToday: StateFlow<ScreenUsage?> = _screenToday.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val saveLock = Mutex()

    fun update(block: (AppData) -> AppData) {
        _data.update(block)
        viewModelScope.launch(Dispatchers.IO) {
            saveLock.withLock { repo.save(_data.value) }
        }
    }

    fun exportJson(): String = repo.export(_data.value)

    // ---------------- Sync ----------------

    fun refresh() {
        viewModelScope.launch {
            _syncing.value = true
            runCatching { refreshHealth() }
            runCatching { refreshScreen() }
            _syncing.value = false
        }
    }

    private suspend fun refreshHealth() {
        when (health.sdkStatus()) {
            HealthConnectClient.SDK_AVAILABLE -> Unit
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> { _hcState.value = HcState.UPDATE_REQUIRED; return }
            else -> { _hcState.value = HcState.UNAVAILABLE; return }
        }
        val granted = runCatching { health.grantedPermissions() }.getOrDefault(emptySet())
        if (granted.isEmpty()) {
            _hcState.value = HcState.NEEDS_PERMISSION
            return
        }
        _hcState.value = HcState.READY
        val snap = withContext(Dispatchers.IO) { health.snapshot() }
        _hc.value = snap
        syncBedtime(snap)
    }

    /** "In bed by 23:00" habit is filled from watch sleep data. */
    private fun syncBedtime(snap: HealthSnapshot) {
        if (snap.sleeps.isEmpty()) return
        val zone = ZoneId.systemDefault()
        val byNight = snap.sleeps.groupBy { s ->
            val start = s.start.atZone(zone)
            val date = if (start.hour < 12) start.toLocalDate().minusDays(1) else start.toLocalDate()
            date.toEpochDay()
        }.mapValues { (_, list) ->
            val main = list.maxBy { it.minutes }
            val t = main.start.atZone(zone)
            val onTime = t.hour in 12..22 || (t.hour == 23 && t.minute == 0)
            if (onTime) 1.0 else 0.0
        }
        update { d ->
            d.copy(habits = d.habits.map { h -> if (h.auto == "bedtime") h.copy(entries = h.entries + byNight) else h })
        }
    }

    private suspend fun refreshScreen() {
        val ok = screen.hasAccess()
        _screenAccess.value = ok
        if (!ok) return
        val usage = withContext(Dispatchers.IO) {
            (0L..6L).associate { i ->
                val day = LocalDate.now().minusDays(i)
                day.toEpochDay() to screen.usageFor(day)
            }
        }
        _screenToday.value = usage[todayDay()]
        val hours = usage.mapValues { (_, u) -> (u.hours * 10).roundToInt() / 10.0 }
        update { d ->
            d.copy(habits = d.habits.map { h -> if (h.auto == "screen_time") h.copy(entries = h.entries + hours) else h })
        }
    }

    // ---------------- Learning ----------------

    fun addCourse(c: Course) = update { it.copy(courses = it.courses + c) }
    fun deleteCourse(id: String) = update { d -> d.copy(courses = d.courses.filterNot { it.id == id }) }

    fun addLog(courseId: String, log: CourseLog) = update { d ->
        d.copy(courses = d.courses.map { c -> if (c.id == courseId) c.copy(logs = c.logs + log) else c })
    }

    fun deleteLog(courseId: String, logId: String) = update { d ->
        d.copy(courses = d.courses.map { c -> if (c.id == courseId) c.copy(logs = c.logs.filterNot { it.id == logId }) else c })
    }

    // ---------------- Habits ----------------

    fun addHabit(h: Habit) = update { it.copy(habits = it.habits + h) }
    fun deleteHabit(id: String) = update { d -> d.copy(habits = d.habits.filterNot { it.id == id }) }

    private fun editHabit(id: String, f: (Habit) -> Habit) = update { d ->
        d.copy(habits = d.habits.map { if (it.id == id) f(it) else it })
    }

    fun toggleCheck(id: String) {
        val t = todayDay()
        editHabit(id) { h ->
            if ((h.entries[t] ?: 0.0) >= 1.0) h.copy(entries = h.entries - t) else h.copy(entries = h.entries + (t to 1.0))
        }
    }

    fun setHabitValue(id: String, value: Double) {
        val t = todayDay()
        editHabit(id) { it.copy(entries = it.entries + (t to value.coerceAtLeast(0.0))) }
    }

    fun addSlip(id: String, trigger: String) {
        val t = todayDay()
        editHabit(id) { h ->
            val entries = if (h.kind == HabitKind.BREAK && h.mode == HabitMode.CHECK) h.entries + (t to 0.0) else h.entries
            h.copy(slips = h.slips + Slip(t, trigger), entries = entries)
        }
    }

    // ---------------- Health ----------------

    fun addWater(ml: Int) {
        val t = todayDay()
        update { d -> d.copy(water = d.water + (t to ((d.water[t] ?: 0) + ml).coerceAtLeast(0))) }
    }

    fun logMeal(name: String, kcal: Int, protein: Int, saveAsFavorite: Boolean) = update { d ->
        val saved = if (saveAsFavorite && d.savedMeals.none { it.name.equals(name, true) })
            d.savedMeals + SavedMeal(name, kcal, protein) else d.savedMeals
        d.copy(meals = d.meals + Meal(day = todayDay(), name = name, kcal = kcal, protein = protein), savedMeals = saved)
    }

    fun deleteMeal(id: String) = update { d -> d.copy(meals = d.meals.filterNot { it.id == id }) }
    fun deleteSavedMeal(name: String) = update { d -> d.copy(savedMeals = d.savedMeals.filterNot { it.name == name }) }

    fun addWorkout(type: String, minutes: Int, note: String) = update { d ->
        d.copy(workouts = d.workouts + Workout(day = todayDay(), type = type, minutes = minutes, note = note))
    }

    fun deleteWorkout(id: String) = update { d -> d.copy(workouts = d.workouts.filterNot { it.id == id }) }

    fun logWeight(kg: Double) = update { d -> d.copy(weights = d.weights + (todayDay() to kg)) }

    // ---------------- Growth ----------------

    fun addChallenge(title: String, fear: Int) = update { d ->
        d.copy(challenges = d.challenges + Challenge(title = title, createdDay = todayDay(), fearBefore = fear))
    }

    fun completeChallenge(id: String, fearAfter: Int, note: String) = update { d ->
        d.copy(challenges = d.challenges.map {
            if (it.id == id) it.copy(done = true, doneDay = todayDay(), fearAfter = fearAfter, note = note) else it
        })
    }

    fun deleteChallenge(id: String) = update { d -> d.copy(challenges = d.challenges.filterNot { it.id == id }) }

    fun saveReview(weekStart: Long, r: Review) = update { d -> d.copy(reviews = d.reviews + (weekStart to r)) }
}
