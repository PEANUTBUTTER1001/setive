package com.setive.core.domain.health

import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.workout.Period
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.Span
import com.setive.core.domain.workout.TextPart
import com.setive.core.domain.workout.Tone
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.lengthText
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.floor
import kotlin.math.roundToInt

/** 한 기간의 걸음수와 유산소. 세트·볼륨과 섞지 않음 */
data class ActivityTotals(
    /** 하루 평균 걸음수. 자료가 없으면 null */
    val steps: Int?,
    val goalDays: Int,
    val cardioCount: Int,
    val cardioMs: Long,
    val liftMs: Long,
)

/** 이전 기간의 값. 견줄 수 없으면 null */
data class ActivityBefore(val steps: Int?, val cardioMs: Long?)

/** 한 종류의 유산소 운동과 그중 최고 기록. 이른 순서 */
data class CardioBests(
    val type: Activity,
    val workouts: List<WatchWorkout>,
    val farthest: WatchWorkout?,
    val longest: WatchWorkout?,
    /** 1km를 넘게 달린 운동 가운데 평균이 가장 빠른 것 */
    val fastest: WatchWorkout?,
) {
    val oxygen get() = workouts.filter { it.oxygen != null }
}

/**
 * 워치에서 읽은 자료를 Setive의 기록과 맞춰 정리함.
 * 여러 앱이 남긴 같은 운동은 하나만 쓰고, 기록과 겹치는 운동은 [others]에서 뺌
 */
class WatchActivity(data: HealthData, private val records: Records, private val now: Long, private val zone: ZoneId = ZoneId.systemDefault()) {
    private val settings = records.health
    private val steps = data.steps
    private val today = dayOf(now, zone)

    /** 이른 순서 */
    val workouts: List<WatchWorkout> = unique(data.workouts)

    /** Setive에 없는 운동 */
    val others: List<WatchWorkout> = workouts.filter { it.overlapping().isEmpty() && records.active?.let { active -> overlaps(it, active.startAt, now) } != true }

    private fun WatchWorkout.overlapping() = records.workouts.filter { overlaps(this, it.startAt, it.endAt ?: it.startAt) }

    fun stepsOn(day: LocalDate): Int? = steps[day]

    fun reachedGoal(day: LocalDate) = settings.stepGoal > 0 && (steps[day] ?: 0) >= settings.stepGoal

    fun othersOn(day: LocalDate) = others.filter { dayOf(it.startAt, zone) == day }

    /** 날마다 걷기를 뺀 다른 운동의 수 */
    val marks: Map<LocalDate, Int> by lazy { others.filter { it.type != Activity.Walk }.groupingBy { dayOf(it.startAt, zone) }.eachCount() }

    /** [workout]과 같은 때에 워치로 잰 운동 */
    fun during(workout: Workout) = workouts.filter { overlaps(it, workout.startAt, workout.endAt ?: workout.startAt) }

    fun cardioDuring(workout: Workout) = during(workout).filter { it.type.cardio }

    /** 워치에만 있는 최근 7일의 근력 운동 가운데 마지막. 운동 중이거나 안내를 끄면 없음 */
    val missed: WatchWorkout? by lazy {
        if (!settings.remindMissed || records.active != null) return@lazy null
        others.lastOrNull { it.type == Activity.Lift && dayOf(it.startAt, zone) >= today.minusDays(MISSED_DAYS) && it.startAt !in settings.skipped }
    }

    /** 하루 평균은 끝난 날로만 내고, 오늘뿐이면 오늘 걸음수. 근력 시간에서 겹친 유산소는 뺌. [before]보다 먼저 시작한 운동만 */
    fun totals(span: Span, before: Long = Long.MAX_VALUE): ActivityTotals {
        val days = steps.filterKeys { it >= span.from && it < span.until && it <= today }
        val counted = days.filterKeys { it < today }.ifEmpty { days }
        fun inside(at: Long) = at < before && dayOf(at, zone).let { it >= span.from && it < span.until }
        val cardio = workouts.filter { it.type.cardio && inside(it.startAt) }
        val lifted = records.workouts.filter { inside(it.startAt) }.sumOf { workout ->
            val end = workout.endAt ?: workout.startAt
            val shared = cardio.filter { overlaps(it, workout.startAt, end) }.sumOf { minOf(end, it.endAt) - maxOf(workout.startAt, it.startAt) }
            maxOf(0, workout.durationMs - shared)
        }
        return ActivityTotals(
            steps = counted.values.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            goalDays = days.keys.count(::reachedGoal),
            cardioCount = cardio.size,
            cardioMs = cardio.sumOf { it.durationMs },
            liftMs = lifted + others.filter { it.type == Activity.Lift && inside(it.startAt) }.sumOf { it.durationMs },
        )
    }

    /** 바로 앞 기간. 진행 중인 기간은 같은 만큼 지난 때까지와 견줌. 앞 기간의 처음부터 자료가 있을 때만 */
    fun before(period: Period, back: Int): ActivityBefore {
        val last = period.span(today, back + 1)
        if ((firstDay ?: LocalDate.MAX) > last.from) return ActivityBefore(null, null)
        if (back > 0 || period == Period.Day) return totals(last).let { ActivityBefore(it.steps.takeIf { back > 0 }, it.cardioMs) }
        val from = period.span(today, back).from
        val passed = ChronoUnit.DAYS.between(from, today)
        val sameDays = if (passed == 0L) null else totals(last.copy(until = minOf(last.until, last.from.plusDays(passed))))
        return ActivityBefore(sameDays?.steps, totals(last, start(last.from) + now - start(from)).cardioMs)
    }

    /** 자료가 시작되는 날. 걸음수는 날마다 있으므로 먼저 따름 */
    private val firstDay = steps.keys.minOrNull() ?: workouts.firstOrNull()?.let { dayOf(it.startAt, zone) }

    private fun start(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()

    /** 기록이 있는 유산소 종류 */
    val cardioTypes: List<Activity> by lazy { Activity.entries.filter { type -> type.cardio && workouts.any { it.type == type } } }

    fun bests(type: Activity): CardioBests {
        val all = workouts.filter { it.type == type }
        val far = all.filter { (it.meters ?: 0.0) > 0 }
        return CardioBests(
            type, all,
            farthest = far.maxByOrNull { it.meters!! },
            longest = all.maxByOrNull { it.durationMs },
            fastest = if (type.hasPace) far.filter { it.meters!! >= KILOMETER }.maxByOrNull { it.meters!! / it.durationMs } else null,
        )
    }

    /** 시간으로 기록하는 종목에 넣을 워치 운동의 시간(초). 세트가 하나이고 값이 다를 때만 */
    fun fillSeconds(workout: Workout, item: WorkoutItem, exercise: Exercise): Int? {
        val types = fills[exercise.name].takeIf { !exercise.custom } ?: return null
        val set = item.sets.singleOrNull() ?: return null
        val watched = cardioDuring(workout).firstOrNull { it.type in types } ?: return null
        return (watched.durationMs / 1000.0).roundToInt().takeIf { it.toDouble() != set.secondsCount }
    }

    private companion object {
        const val MISSED_DAYS = 7L
        val fills = mapOf("러닝머신" to setOf(Activity.Treadmill, Activity.Run), "실내 자전거" to setOf(Activity.Bike))
    }
}

private const val KILOMETER = 1000.0

/** 짧은 쪽의 절반 이상이 겹치면 같은 운동 */
internal fun overlaps(watched: WatchWorkout, startAt: Long, endAt: Long) =
    (minOf(watched.endAt, endAt) - maxOf(watched.startAt, startAt)) * 2 >= minOf(watched.durationMs, endAt - startAt)

private val WatchWorkout.richness get() = listOfNotNull(meters, calories, heartRate).size

/** 여러 앱이 같은 운동을 남겼으면 내용이 많은 것 하나만. 내용이 같으면 긴 것 */
internal fun unique(workouts: List<WatchWorkout>): List<WatchWorkout> = workouts.groupBy { it.type }.values.flatMap { same ->
    same.sortedWith(compareByDescending<WatchWorkout> { it.richness }.thenByDescending { it.durationMs })
        .fold(mutableListOf<WatchWorkout>()) { kept, it -> kept.apply { if (none { other -> overlaps(other, it.startAt, it.endAt) }) add(it) } }
}.sortedBy { it.startAt }

/** 여러 앱이 함께 남긴 운동. 어느 쪽의 내용이 많은지 알아야 고를 수 있음 */
internal fun doubled(workouts: List<WatchWorkout>): Set<String> = workouts.groupBy { it.type }.values.flatMap { same ->
    val sorted = same.sortedBy { it.startAt }
    sorted.flatMapIndexed { i, it ->
        sorted.asSequence().drop(i + 1).takeWhile { next -> next.startAt < it.endAt }.filter { next -> overlaps(it, next.startAt, next.endAt) }.flatMap { next -> listOf(it.id, next.id) }.toList()
    }
}.toSet()

/** 한 시점의 속도 */
data class Speed(val at: Long, val metersPerSec: Double)

/**
 * 1km마다 걸린 시간(초). 마지막에 남은 거리는 뺌.
 * 속도를 이어 붙인 거리가 잰 거리와 10% 넘게 다르면 믿을 수 없으므로 비움. 오래 끊긴 동안은 멈춘 것으로 봄
 */
fun kilometerTimes(speeds: List<Speed>, startAt: Long, endAt: Long, meters: Double?): List<Int> {
    val points = speeds.filter { it.at in startAt..<endAt }.sortedBy { it.at }
    val steps = points.mapIndexed { i, point ->
        val ms = (points.getOrNull(i + 1)?.at ?: endAt) - point.at
        ms to if (ms > SPEED_GAP_MS) 0.0 else point.metersPerSec * ms / 1000
    }
    val total = steps.sumOf { it.second }
    if (total <= 0 || meters != null && total !in meters * 0.9..meters * 1.1) return emptyList()
    val scale = if (meters != null) meters / total else 1.0
    val times = mutableListOf<Int>()
    var walked = 0.0
    var last = startAt.toDouble()
    steps.forEachIndexed { i, (ms, step) ->
        val length = step * scale
        while (length > 0 && walked + length + ROUNDING >= KILOMETER * (times.size + 1)) {
            val at = points[i].at + ms * ((KILOMETER * (times.size + 1) - walked) / length)
            times += ((at - last) / 1000).roundToInt()
            last = at
        }
        walked += length
    }
    return times
}

private const val SPEED_GAP_MS = 30_000L

/** 소수를 이어 더하며 생기는 오차(m). 딱 5km를 달려도 마지막 1km가 빠지지 않게 함 */
private const val ROUNDING = 0.01

/** 5.3km */
fun kilometersText(meters: Double) = BigDecimal(meters / KILOMETER).setScale(1, RoundingMode.HALF_UP).toPlainString() + "km"

/** 6분 35초 */
fun splitText(seconds: Double): String = floor(seconds + 0.5).toInt().let { "${it / 60}분 ${it % 60}초" }

/** 1km를 가는 데 걸린 시간. 달리기에만 씀 */
val WatchWorkout.paceText get() = meters?.takeIf { type.hasPace && it > 0 }?.let { splitText(durationMs / it) }

/** 35분 · 5.3km · 평균 심박 148 */
fun WatchWorkout.summary(): List<TextPart> = buildList {
    add(TextPart(lengthText(durationMs), Tone.Time))
    meters?.takeIf { it > 0 }?.let { add(TextPart(" · ${kilometersText(it)}")) }
    heartRate?.let {
        add(TextPart(" · 평균 심박 "))
        add(TextPart("$it", Tone.Heart))
    }
}

/** 함께 묶은 걷기. 31분 · 2.4km */
fun List<WatchWorkout>.walkSummary(): List<TextPart> = buildList {
    add(TextPart(lengthText(this@walkSummary.sumOf { it.durationMs }), Tone.Time))
    this@walkSummary.sumOf { it.meters ?: 0.0 }.takeIf { it > 0 }?.let { add(TextPart(" · ${kilometersText(it)}")) }
}

/** 자료를 남긴 앱. Samsung Health 제공 */
fun List<WatchWorkout>.sourceText() = map { it.app }.distinct().joinToString(", ") + " 제공"
