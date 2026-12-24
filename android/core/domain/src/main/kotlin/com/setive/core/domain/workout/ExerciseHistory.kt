package com.setive.core.domain.workout

import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.timer.durationText
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.floor

/** 종목 하나를 한 운동. 최근 순 */
fun historyOf(exerciseId: String, workouts: List<Workout>): List<Pair<Workout, WorkoutItem>> =
    workouts.mapNotNull { workout -> workout.items.firstOrNull { it.exerciseId == exerciseId }?.let { workout to it } }

/** 이 종목으로 완료한 세트가 있는지. 진행 중인 운동도 포함 */
fun Records.hasDone(exerciseId: String) =
    historyOf(exerciseId, workouts).isNotEmpty() || active?.items.orEmpty().any { item -> item.exerciseId == exerciseId && item.sets.any { it.done } }

/** 종목 상세의 나의 기록 한 칸 */
data class TopRecord(val label: String, val number: String, val unit: String, val tone: Tone)

/** 본 세트만 셈. 보조 중량은 도움을 가장 적게 받은 값 */
fun topRecords(exercise: Exercise, history: List<WorkoutItem>, unit: WeightUnit): List<TopRecord> {
    val sets = history.flatMap { it.sets }.filter { it.isMain }.ifEmpty { return emptyList() }
    val type = exercise.type
    return buildList {
        if (type.hasWeight) {
            val weights = sets.map { it.weightIn(unit) ?: 0.0 }
            val least = type == RecordType.AssistedWeight
            val best = if (least) weights.min() else weights.max()
            add(TopRecord(if (least) "최소 보조" else "최고 중량", trimmed(floor(best * 10 + 0.5) / 10), unit.label, Tone.Weight))
        }
        if (type.hasReps) {
            add(TopRecord("한 세트 최다", trimmed(sets.maxOf { it.repsCount ?: 0.0 }), "회", Tone.Reps))
        } else {
            add(TopRecord("최장 시간", durationText(sets.maxOf { it.secondsCount ?: 0.0 }.toInt()), "", Tone.Time))
        }
        add(TopRecord("완료한 세트", "${sets.size}", "세트", Tone.Done))
    }
}

/** 그래프의 점 하나. 같은 날 여러 번 했으면 하루로 묶음 */
data class TrendPoint(val at: Long, val value: TrendValue)

fun trendOf(
    exerciseId: String,
    metric: Metric,
    workouts: List<Workout>,
    unit: WeightUnit,
    today: LocalDate,
    /** 최근 3개월만 */
    recentOnly: Boolean,
    zone: ZoneId = ZoneId.systemDefault(),
): List<TrendPoint> {
    val from = if (recentOnly) today.withDayOfMonth(1).minusMonths(3).plusDays(today.dayOfMonth - 1L) else LocalDate.MIN
    return workouts.filter { dayOf(it.startAt, zone) >= from && it.mainSets(exerciseId).isNotEmpty() }
        .groupBy { dayOf(it.startAt, zone) }
        .toSortedMap()
        .mapNotNull { (_, day) -> metric.trend(day.flatMap { it.setsOf(exerciseId) }, unit)?.let { TrendPoint(day.first().startAt, it) } }
}
