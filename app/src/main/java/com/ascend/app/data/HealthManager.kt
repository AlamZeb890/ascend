package com.ascend.app.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId

data class HcWorkout(val name: String, val start: Instant, val minutes: Int)
data class HcSleep(val start: Instant, val end: Instant) {
    val minutes: Long get() = Duration.between(start, end).toMinutes()
}

data class HealthSnapshot(
    val stepsToday: Long = 0,
    val distanceKm: Double = 0.0,
    val activeKcal: Double = 0.0,
    val restingHr: Long? = null,
    val avgHr: Long? = null,
    val steps7: List<Pair<LocalDate, Long>> = emptyList(),
    val workouts: List<HcWorkout> = emptyList(),
    val sleeps: List<HcSleep> = emptyList(),
    val weights: List<Pair<LocalDate, Double>> = emptyList(),
    val bloodPressure: Pair<Double, Double>? = null,
    val bpTime: Instant? = null,
    val syncedAt: Long = System.currentTimeMillis(),
) {
    val isEmpty: Boolean get() = stepsToday == 0L && workouts.isEmpty() && sleeps.isEmpty() && weights.isEmpty()
}

/** Reads watch data from Health Connect (Huawei Health -> Health Sync -> Health Connect). */
class HealthManager(private val context: Context) {

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(BloodPressureRecord::class),
    )

    fun sdkStatus(): Int = HealthConnectClient.getSdkStatus(context)

    private val client: HealthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun grantedPermissions(): Set<String> = client.permissionController.getGrantedPermissions()

    suspend fun snapshot(): HealthSnapshot {
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val todayStart = LocalDate.now().atStartOfDay(zone).toInstant()
        val today = TimeRangeFilter.between(todayStart, now)
        val weekAgo = LocalDate.now().minusDays(7).atStartOfDay(zone).toInstant()

        val steps = runCatching {
            client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), today))[StepsRecord.COUNT_TOTAL]
        }.getOrNull() ?: 0L

        val distance = runCatching {
            client.aggregate(AggregateRequest(setOf(DistanceRecord.DISTANCE_TOTAL), today))[DistanceRecord.DISTANCE_TOTAL]?.inKilometers
        }.getOrNull() ?: 0.0

        val active = runCatching {
            client.aggregate(AggregateRequest(setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL), today))[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories
        }.getOrNull() ?: 0.0

        val resting = runCatching {
            client.aggregate(
                AggregateRequest(setOf(RestingHeartRateRecord.BPM_AVG), TimeRangeFilter.between(weekAgo, now))
            )[RestingHeartRateRecord.BPM_AVG]
        }.getOrNull()

        val avgHr = runCatching {
            client.aggregate(AggregateRequest(setOf(HeartRateRecord.BPM_AVG), today))[HeartRateRecord.BPM_AVG]
        }.getOrNull()

        val steps7 = runCatching {
            val start = LocalDate.now().minusDays(6).atStartOfDay()
            val groups = client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(start, LocalDateTime.now()),
                    timeRangeSlicer = Period.ofDays(1),
                )
            )
            val byDay = groups.associate { it.startTime.toLocalDate() to (it.result[StepsRecord.COUNT_TOTAL] ?: 0L) }
            (6 downTo 0).map { i ->
                val d = LocalDate.now().minusDays(i.toLong())
                d to (byDay[d] ?: 0L)
            }
        }.getOrDefault(emptyList())

        val workouts = runCatching {
            client.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, TimeRangeFilter.between(weekAgo, now)))
                .records.map { r ->
                    HcWorkout(
                        name = r.title?.takeIf { it.isNotBlank() } ?: exerciseName(r.exerciseType),
                        start = r.startTime,
                        minutes = Duration.between(r.startTime, r.endTime).toMinutes().toInt(),
                    )
                }
        }.getOrDefault(emptyList())

        val sleeps = runCatching {
            client.readRecords(
                ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(weekAgo.minus(Duration.ofDays(1)), now))
            ).records.map { HcSleep(it.startTime, it.endTime) }
        }.getOrDefault(emptyList())

        val weights = runCatching {
            client.readRecords(
                ReadRecordsRequest(WeightRecord::class, TimeRangeFilter.between(now.minus(Duration.ofDays(90)), now))
            ).records.map { it.time.atZone(zone).toLocalDate() to it.weight.inKilograms }
        }.getOrDefault(emptyList())

        val bp = runCatching {
            client.readRecords(
                ReadRecordsRequest(BloodPressureRecord::class, TimeRangeFilter.between(now.minus(Duration.ofDays(30)), now))
            ).records.maxByOrNull { it.time }
        }.getOrNull()

        return HealthSnapshot(
            stepsToday = steps,
            distanceKm = distance,
            activeKcal = active,
            restingHr = resting,
            avgHr = avgHr,
            steps7 = steps7,
            workouts = workouts,
            sleeps = sleeps,
            weights = weights,
            bloodPressure = bp?.let { it.systolic.inMillimetersOfMercury to it.diastolic.inMillimetersOfMercury },
            bpTime = bp?.time,
        )
    }

    private fun exerciseName(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walk"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Run"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength"
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Gym"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Hike"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL -> "Swim"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        else -> "Workout"
    }
}
