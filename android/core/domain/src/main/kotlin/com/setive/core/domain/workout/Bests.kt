package com.setive.core.domain.workout

import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.timer.durationText
import kotlin.math.floor

/** 신기록과 그래프에 쓰는 지표 */
enum class Metric { TopWeight, SetVolume, Volume, TopReps, AssistedReps, TopTime }

private val RecordType.bestMetrics
    get() = when (this) {
        RecordType.Weight -> listOf(Metric.TopWeight, Metric.SetVolume)
        RecordType.Bodyweight -> listOf(Metric.TopReps)
        RecordType.AddedWeight -> listOf(Metric.TopWeight)
        RecordType.AssistedWeight -> listOf(Metric.AssistedReps)
        RecordType.Time -> listOf(Metric.TopTime)
    }

/** 변화를 보여 줄 지표 */
val RecordType.trendMetrics
    get() = if (this == RecordType.Weight) listOf(Metric.TopWeight, Metric.Volume) else bestMetrics

fun Metric.label(type: RecordType) = when (this) {
    Metric.TopWeight -> if (type == RecordType.AddedWeight) "최고 추가 중량" else "최고 중량"
    Metric.SetVolume -> "한 세트 볼륨"
    Metric.Volume -> "볼륨"
    Metric.TopReps, Metric.AssistedReps -> "한 세트 최다 횟수"
    Metric.TopTime -> "최장 시간"
}

private val WorkoutSet.kg get() = weightIn(WeightUnit.Kg) ?: 0.0
private val WorkoutSet.count get() = repsCount ?: 0.0

private fun Metric.value(set: WorkoutSet) = when (this) {
    Metric.TopWeight -> set.kg
    Metric.SetVolume, Metric.Volume -> set.kg * set.count
    Metric.TopTime -> set.secondsCount ?: 0.0
    Metric.TopReps, Metric.AssistedReps -> set.count
}

/** kg과 lb를 환산하며 생긴 반올림 차이는 신기록으로 보지 않음 */
private fun Metric.tolerance(a: WorkoutSet, b: WorkoutSet) = when {
    a.unit == b.unit -> 1e-6
    this == Metric.TopWeight -> 0.06
    this == Metric.SetVolume -> 0.06 * maxOf(a.count, b.count)
    else -> 1e-6
}

/** 신기록인지. 보조 중량은 도움을 더 받지 않고 횟수가 늘어야 함 */
private fun Metric.beats(set: WorkoutSet, best: WorkoutSet) =
    if (this == Metric.AssistedReps) {
        set.count > best.count && set.kg <= best.kg + Metric.TopWeight.tolerance(set, best)
    } else {
        value(set) > value(best) + tolerance(set, best)
    }

/** 비교 기준이 될 만큼 더 높은 기록인지 */
private fun Metric.tops(set: WorkoutSet, best: WorkoutSet) =
    if (this == Metric.AssistedReps) set.count > best.count || (set.count == best.count && set.kg < best.kg) else value(set) > value(best)

/** 완료 시각이 모두 있으면 완료한 순서, 없으면 적힌 순서 */
internal fun Workout.mainSets(exerciseId: String): List<WorkoutSet> {
    val sets = items.filter { it.exerciseId == exerciseId }.flatMap { it.sets }.filter { it.isMain && it.done }
    return if (sets.all { it.doneAt != null }) sets.sortedBy { it.doneAt } else sets
}

data class Best(val exercise: Exercise, val metric: Metric, val set: WorkoutSet) {
    val label get() = metric.label(exercise.type)

    fun value(unit: WeightUnit): List<TextPart> = when (metric) {
        Metric.TopWeight -> listOf(TextPart((if (exercise.type == RecordType.AddedWeight) "+" else "") + set.weightText(unit) + unit.label, Tone.Weight))
        Metric.SetVolume, Metric.Volume -> listOf(TextPart(grouped(floor((set.weightIn(unit) ?: 0.0) * set.count + 0.5).toLong()) + unit.label, Tone.Weight))
        Metric.TopTime -> listOf(TextPart(durationText(set.secondsCount?.toInt() ?: 0), Tone.Time))
        Metric.TopReps -> listOf(TextPart("${set.reps}회", Tone.Reps))
        Metric.AssistedReps -> listOf(TextPart("${set.reps}회", Tone.Reps), TextPart(" (보조 ${set.weightText(unit)}${unit.label})"))
    }
}

/** 이 운동에서 앞선 기록을 넘은 모든 순간. 처음 하는 종목은 비교할 기록이 없어 제외 */
fun bestMoments(exercise: Exercise, workout: Workout, history: List<Workout>): List<Best> {
    val old = history.filter { it.id != workout.id && it.startAt < workout.startAt }.flatMap { it.mainSets(exercise.id) }
    if (old.isEmpty()) return emptyList()
    val sets = workout.mainSets(exercise.id)
    return exercise.type.bestMetrics.flatMap { metric ->
        var best = old.reduce { best, set -> if (metric.tops(set, best)) set else best }
        sets.mapNotNull { set ->
            val hit = metric.beats(set, best)
            if (metric.tops(set, best)) best = set
            if (hit) Best(exercise, metric, set) else null
        }
    }
}

private val Workout.exerciseIds get() = items.map { it.exerciseId }.distinct()

/** 종목과 지표마다 가장 높은 신기록 하나 */
fun bestsOf(workout: Workout, history: List<Workout>, exercises: Exercises): List<Best> =
    workout.exerciseIds.flatMap { id -> bestMoments(exercises[id], workout, history).associateBy { it.metric }.values }

/** 운동 하나의 지표 값. 최고값은 본 세트만, 볼륨은 드롭까지 */
data class TrendValue(val value: Double, val assisted: Double? = null)

internal fun Metric.trend(sets: List<WorkoutSet>, unit: WeightUnit): TrendValue? {
    val done = sets.filter { it.done }
    val mains = done.filter { it.isMain }.ifEmpty { return null }
    if (this == Metric.Volume) {
        val sum = done.filter { it.kind != SetKind.Warmup }.sumOf { (it.weightIn(unit) ?: 0.0) * it.count }
        return TrendValue(floor(sum + 0.5))
    }
    val best = mains.reduce { best, set -> if (tops(set, best)) set else best }
    return TrendValue(
        if (this == Metric.TopWeight) best.weightText(unit).toNumber() ?: 0.0 else value(best),
        if (this == Metric.AssistedReps) floor((best.weightIn(unit) ?: 0.0) * 10 + 0.5) / 10 else null,
    )
}

/** 직전 같은 종목보다 늘어난 지표 */
data class Gain(val exercise: Exercise, val metric: Metric, val before: TrendValue, val now: TrendValue) {
    private val grown = now.value - before.value
    internal val rate = if (before.value == 0.0) 1.0 else grown / before.value

    /** 바벨 벤치프레스 최고 중량이 2.5kg 늘었습니다 */
    fun sentence(unit: WeightUnit): List<TextPart> {
        val label = metric.label(exercise.type)
        val amount = when (metric) {
            Metric.TopReps, Metric.AssistedReps -> trimmed(grown) + "회"
            Metric.TopTime -> durationText(grown.toInt())
            else -> withCommas(trimmed(grown)) + unit.label
        }
        return listOf(TextPart("${exercise.name} $label${subject(label)} "), TextPart(amount, Tone.Done), TextPart(" 늘었습니다"))
    }

    fun beforeText(unit: WeightUnit) = metric.text(before, exercise.type, unit)
    fun nowText(unit: WeightUnit) = TextPart(metric.text(now, exercise.type, unit), metric.tone)
}

val Metric.tone get() = when (this) {
    Metric.TopReps, Metric.AssistedReps -> Tone.Reps
    Metric.TopTime -> Tone.Time
    else -> Tone.Weight
}

/** 67.5kg, +10kg, 3,000kg, 15회 (보조 20kg), 2분 */
fun Metric.text(at: TrendValue, type: RecordType, unit: WeightUnit) = when (this) {
    Metric.TopWeight -> (if (type == RecordType.AddedWeight) "+" else "") + trimmed(at.value) + unit.label
    Metric.SetVolume, Metric.Volume -> grouped(at.value.toLong()) + unit.label
    Metric.TopTime -> durationText(at.value.toInt())
    Metric.TopReps -> trimmed(at.value) + "회"
    Metric.AssistedReps -> trimmed(at.value) + "회 (보조 ${trimmed(at.assisted ?: 0.0)}${unit.label})"
}

private fun withCommas(number: String) = number.substringBefore('.').toLong().let(::grouped) + number.dropWhile { it != '.' }

private fun subject(word: String) = if ((word.last() - '가') % 28 > 0) "이" else "가"

/** 직전 같은 종목보다 늘어난 점. 신기록으로 보여 준 지표는 빼고 최대 3개, 종목이 겹치지 않는 것부터 */
fun gainsOf(workout: Workout, history: List<Workout>, exercises: Exercises, unit: WeightUnit, bests: List<Best>): List<Gain> {
    val gains = workout.exerciseIds.flatMap { id ->
        val exercise = exercises[id]
        val before = history.firstOrNull { it.id != workout.id && it.startAt < workout.startAt && it.mainSets(id).isNotEmpty() }
            ?: return@flatMap emptyList()
        exercise.type.trendMetrics.mapNotNull { metric ->
            if (bests.any { it.exercise.id == id && it.metric == metric }) return@mapNotNull null
            val a = metric.trend(before.setsOf(id), unit) ?: return@mapNotNull null
            val b = metric.trend(workout.setsOf(id), unit) ?: return@mapNotNull null
            // 단위 환산으로 생긴 차이는 늘어난 것으로 보지 않음
            val margin = when (metric) {
                Metric.TopWeight -> 0.05
                Metric.Volume -> maxOf(0.5, a.value * 6e-4)
                else -> 0.0
            }
            val moreHelp = metric == Metric.AssistedReps && (b.assisted ?: 0.0) > (a.assisted ?: 0.0) + 0.05
            if (b.value <= a.value + margin || moreHelp) null else Gain(exercise, metric, a, b)
        }
    }.sortedByDescending { it.rate }
    val first = gains.distinctBy { it.exercise.id }
    return (first + (gains - first.toSet())).take(3)
}

internal fun Workout.setsOf(exerciseId: String) = items.filter { it.exerciseId == exerciseId }.flatMap { it.sets }

/** 직전 같은 종목 기록 */
fun previousSets(workout: Workout, exerciseId: String, history: List<Workout>): List<WorkoutSet>? =
    history.firstOrNull { it.id != workout.id && it.startAt < workout.startAt && it.mainSets(exerciseId).isNotEmpty() }
        ?.items?.firstOrNull { item -> item.exerciseId == exerciseId && item.sets.any { it.isMain } }?.sets
