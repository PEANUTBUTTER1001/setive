package com.setive.core.domain.workout

import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.floor

/** 통계 기간. [shown]은 추이에 한 번에 보여 주는 수 */
enum class Period(val label: String, val shown: Int, val now: String, val previous: String, val before: String) {
    Day("일간", 7, "오늘", "어제", "전날"),
    Week("주간", 6, "이번 주", "지난주", "전주"),
    Month("월간", 6, "이번 달", "지난달", "전달"),
    ;

    /** [back]번째 전 기간. 끝 날짜는 포함하지 않음. 한 주는 일요일에 시작 */
    fun span(today: LocalDate, back: Int): Span = when (this) {
        Day -> today.minusDays(back.toLong()).let { Span(it, it.plusDays(1)) }
        Week -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)).minusWeeks(back.toLong()).let { Span(it, it.plusWeeks(1)) }
        Month -> today.withDayOfMonth(1).minusMonths(back.toLong()).let { Span(it, it.plusMonths(1)) }
    }

    /** 12월 24일 목, 12월 20일–26일, 2026년 12월 */
    fun name(today: LocalDate, back: Int): String {
        val (from, until) = span(today, back)
        val last = until.minusDays(1)
        return when (this) {
            Day -> dateText(from)
            Week -> "${monthDay(from)}–" + if (from.month == last.month) "${last.dayOfMonth}일" else monthDay(last)
            Month -> "${from.year}년 ${from.monthValue}월"
        }
    }

    /** 추이 막대 아래의 짧은 이름 */
    fun tick(today: LocalDate, back: Int): String {
        val from = span(today, back).from
        return when (this) {
            Day -> "${WEEKDAYS[from.dayOfWeek.value % 7]}\n${from.dayOfMonth}"
            Week -> "${from.monthValue}/${from.dayOfMonth}"
            Month -> "${from.monthValue}월"
        }
    }
}

data class Span(val from: LocalDate, val until: LocalDate)

/** 12월 24일 */
fun monthDay(day: LocalDate) = "${day.monthValue}월 ${day.dayOfMonth}일"

/** 한 기간의 합계. 운동은 시작한 날짜에 넣고 완료한 세트만 셈 */
data class PeriodTotals(
    val workouts: List<Workout>,
    /** 운동한 날 수 */
    val days: Int,
    val durationMs: Long,
    val sets: Int,
    val reps: Int,
    val volume: Long,
    val hasVolume: Boolean,
    val parts: Map<BodyPart, PartTotals>,
) {
    val minutes get() = floor(durationMs / 60_000.0 + 0.5).toLong()

    /** 많이 쓴 부위부터 */
    val rankedParts get() = parts.entries.sortedWith(compareByDescending<Map.Entry<BodyPart, PartTotals>> { it.value.main }.thenByDescending { it.value.helping }.thenBy { it.key })
}

/** 부위 하나의 세트 수. 주로 쓴 것과 함께 쓴 것을 따로 셈 */
data class PartTotals(val main: Int, val helping: Int, val exercises: List<PartExercise>)

data class PartExercise(val exercise: Exercise, val helping: Boolean, val sets: Int, val reps: Double, val volume: Double, val seconds: Double)

fun List<Workout>.inSpan(span: Span, zone: ZoneId = ZoneId.systemDefault()) = filter { dayOf(it.startAt, zone).let { day -> day >= span.from && day < span.until } }

fun totalsOf(workouts: List<Workout>, exercises: Exercises, unit: WeightUnit, zone: ZoneId = ZoneId.systemDefault()): PeriodTotals {
    val totals = workouts.map { it.totals(exercises, unit) }
    val uses = workouts.flatMap { it.items }.flatMap { item ->
        val exercise = exercises[item.exerciseId]
        val sets = item.sets.filter { it.done && it.kind != SetKind.Warmup }
        if (sets.mainCount == 0) return@flatMap emptyList()
        val use = PartExercise(
            exercise, false, sets.mainCount,
            reps = if (exercise.type.hasReps) sets.sumOf { it.repsCount ?: 0.0 } else 0.0,
            volume = if (exercise.type == RecordType.Weight) sets.sumOf { (it.weightIn(unit) ?: 0.0) * (it.repsCount ?: 0.0) } else 0.0,
            seconds = if (exercise.type.hasTime) sets.sumOf { it.secondsCount ?: 0.0 } else 0.0,
        )
        listOf(exercise.part to use) + exercise.helpers.map { it to use.copy(helping = true) }
    }
    return PeriodTotals(
        workouts = workouts,
        days = workouts.map { dayOf(it.startAt, zone) }.distinct().size,
        durationMs = workouts.sumOf { it.durationMs },
        sets = totals.sumOf { it.sets },
        reps = totals.sumOf { it.reps },
        volume = totals.sumOf { it.volume },
        hasVolume = totals.any { it.hasVolume },
        parts = uses.groupBy({ it.first }, { it.second }).mapValues { (_, list) ->
            PartTotals(
                main = list.filter { !it.helping }.sumOf { it.sets },
                helping = list.filter { it.helping }.sumOf { it.sets },
                exercises = list.groupBy { it.exercise.id }.values.map { same ->
                    same.first().copy(sets = same.sumOf { it.sets }, reps = same.sumOf { it.reps }, volume = same.sumOf { it.volume }, seconds = same.sumOf { it.seconds })
                }.sortedWith(compareBy<PartExercise> { it.helping }.thenByDescending { it.sets }),
            )
        },
    )
}

/**
 * 비교할 이전 기간의 합계. 아직 끝나지 않은 이번 주와 이번 달은 지난 기간의 같은 시점까지만 더해
 * 덜 지난 기간이 줄어든 것처럼 보이지 않게 함
 */
fun previousTotals(
    workouts: List<Workout>, exercises: Exercises, unit: WeightUnit, period: Period, back: Int, now: Long, zone: ZoneId = ZoneId.systemDefault(),
): PeriodTotals {
    val today = dayOf(now, zone)
    val span = period.span(today, back + 1)
    val before = workouts.inSpan(span, zone)
    if (back > 0 || period == Period.Day) return totalsOf(before, exercises, unit, zone)
    fun start(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val until = start(span.from) + now - start(period.span(today, 0).from)
    return totalsOf(before.filter { it.startAt < until }, exercises, unit, zone)
}

/** 추이 막대에 쓰는 값 */
enum class StatMetric(val label: String, val tone: Tone) {
    Sets("세트", Tone.Done),
    Volume("볼륨", Tone.Weight),
    Time("시간", Tone.Time),
    ;

    fun of(totals: PeriodTotals): Long = when (this) {
        Sets -> totals.sets.toLong()
        Volume -> totals.volume
        Time -> totals.minutes
    }

    fun text(value: Long, unit: WeightUnit) = when (this) {
        Sets -> "${value}세트"
        Volume -> grouped(value) + unit.label
        Time -> minutesText(value)
    }

    /** 막대 위에 쓰는 짧은 값. 1.2만, 1.5시간 */
    fun shortText(value: Long) = when {
        this == Volume && value >= 10_000 -> trimmed(floor(value / 1e3 + 0.5) / 10) + "만"
        this == Time && value >= 60 -> trimmed(floor(value / 6.0 + 0.5) / 10) + "시간"
        this == Time -> "${value}분"
        else -> grouped(value)
    }
}

fun minutesText(minutes: Long) = if (minutes > 0) lengthText(minutes * 60_000) else "0분"
