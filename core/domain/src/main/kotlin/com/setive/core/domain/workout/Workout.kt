package com.setive.core.domain.workout

import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.floor

private val counter = AtomicInteger()

/** 이 휴대폰에서 겹치지 않는 번호. 프로토타입의 백업 파일과 같은 형식 */
fun newId(): String = "x" + System.currentTimeMillis().toString(36) + counter.getAndIncrement().toString(36)

/** 운동 한 회. [endAt]이 없으면 진행 중 */
data class Workout(
    val id: String,
    val name: String,
    val startAt: Long,
    val endAt: Long? = null,
    val routineId: String? = null,
    val note: String = "",
    val items: List<WorkoutItem> = emptyList(),
) {
    val durationMs get() = (endAt ?: startAt) - startAt
}

data class WorkoutItem(
    val id: String,
    val exerciseId: String,
    val sets: List<WorkoutSet>,
    /** 이 운동에서만 쓰는 휴식 시간 */
    val restSec: Int? = null,
    val note: String = "",
    /** 지난 기록보다 나중에 고친 루틴 목표를 가져옴 */
    val newGoal: Boolean = false,
)

data class Routine(val id: String, val name: String, val items: List<RoutineItem>) {
    val setCount get() = items.sumOf { it.sets.mainCount }
}

data class RoutineItem(
    val id: String,
    val exerciseId: String,
    val sets: List<WorkoutSet>,
    val restSec: Int? = null,
    /** 사용자가 목표를 마지막으로 고친 시각. 고친 적이 없으면 0 */
    val goalSetAt: Long = 0,
)

val Workout.anyDone get() = items.any { item -> item.sets.any { it.done } }
val Workout.doneCount get() = items.sumOf { it.sets.doneCount }
val Workout.mainCount get() = items.sumOf { it.sets.mainCount }

fun Workout.item(id: String?) = items.firstOrNull { it.id == id }

fun Workout.change(itemId: String, block: (WorkoutItem) -> WorkoutItem) =
    copy(items = items.map { if (it.id == itemId) block(it) else it })

fun Workout.changeSets(itemId: String, block: (List<WorkoutSet>) -> List<WorkoutSet>) =
    change(itemId) { it.copy(sets = block(it.sets)) }

fun Workout.move(itemId: String, by: Int): Workout {
    val from = items.indexOfFirst { it.id == itemId }
    val to = from + by
    if (from < 0 || to !in items.indices) return this
    return copy(items = items.toMutableList().apply { add(to, removeAt(from)) })
}

/** 다음에 할 세트 */
data class NextSet(val item: WorkoutItem, val index: Int) {
    val set get() = item.sets[index]
    val slot get() = item.sets.slots()[index]

    /** 쉬지 않고 이어서 할 드롭 세트인지 */
    val isDropNow get() = set.kind == SetKind.Drop && index > 0 && item.sets[index - 1].done
}

/** 펼쳐 둔 종목부터 찾고, 남은 세트가 없으면 처음으로 돌아감 */
fun Workout.next(openItem: String? = null): NextSet? {
    val from = items.indexOfFirst { it.id == openItem }.coerceAtLeast(0)
    return (items.drop(from) + items.take(from)).firstNotNullOfOrNull { item ->
        item.sets.indexOfFirst { !it.done }.takeIf { it >= 0 }?.let { NextSet(item, it) }
    }
}

/** 화면에 보여 주는 합계. 세트는 본 세트만, 횟수와 볼륨은 드롭까지 */
data class Totals(val sets: Int, val reps: Int, val volume: Long, val hasVolume: Boolean)

fun Workout.totals(exercises: Exercises, unit: WeightUnit): Totals {
    var sets = 0
    var reps = 0.0
    var volume = 0.0
    var weighed = false
    items.forEach { item ->
        val type = exercises[item.exerciseId].type
        item.sets.filter { it.done && it.kind != SetKind.Warmup }.forEach { set ->
            if (set.isMain) sets++
            if (type.hasReps) reps += set.repsCount ?: 0.0
            if (type == RecordType.Weight) {
                volume += (set.weightIn(unit) ?: 0.0) * (set.repsCount ?: 0.0)
                weighed = true
            }
        }
    }
    return Totals(sets, reps.toInt(), floor(volume + 0.5).toLong(), weighed)
}

/** 부위별로 쓴 정도(세트 수). 함께 쓴 부위는 절반으로 셈 */
fun partSets(items: List<Pair<Exercise, Int>>): Map<BodyPart, Double> = buildMap {
    items.filter { it.second > 0 }.forEach { (exercise, sets) ->
        merge(exercise.part, sets.toDouble(), Double::plus)
        exercise.helpers.forEach { merge(it, sets / 2.0, Double::plus) }
    }
}

/** 종목 번호로 찾는 목록. 사용자가 만든 종목이 앞 */
class Exercises(val all: List<Exercise>) {
    private val byId = all.associateBy { it.id }

    /** 목록에 없는 번호여도 기록은 보여 줌 */
    operator fun get(id: String): Exercise = byId[id] ?: Exercise(
        id, "알 수 없는 종목", BodyPart.FullBody, Equipment.Bodyweight, RecordType.Weight,
    )

    /** 고를 수 있는 종목 */
    val visible get() = all.filter { !it.archived }
}

/** 종목마다 가장 큰 세트를 1로 본 세트 기록의 크기. 워밍업은 뺌 */
fun Workout.setSizes(exercises: Exercises): List<List<Float>> = items.map { item ->
    val type = exercises[item.exerciseId].type
    val sizes = item.sets.filter { it.kind != SetKind.Warmup }.map { it.magnitude(type) }
    val max = maxOf(1.0, sizes.maxOrNull() ?: 0.0)
    sizes.map { (it / max).toFloat() }
}

/** 부위별로 쓴 정도 */
fun Workout.partSets(exercises: Exercises) = partSets(items.map { exercises[it.exerciseId] to it.sets.mainCount })
fun Routine.partSets(exercises: Exercises) = partSets(items.map { exercises[it.exerciseId] to it.sets.mainCount })
