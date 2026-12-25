package com.setive.core.domain.workout

import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Exercise

/** 이 종목을 본 세트까지 한 가장 최근 운동. [workouts]는 최근 순 */
data class LastTime(val workout: Workout, val sets: List<WorkoutSet>)

fun lastTime(exerciseId: String, workouts: List<Workout>, except: String? = null): LastTime? =
    workouts.firstNotNullOfOrNull { workout ->
        if (workout.id == except) return@firstNotNullOfOrNull null
        workout.items.firstOrNull { item -> item.exerciseId == exerciseId && item.sets.any { it.isMain } }
            ?.let { LastTime(workout, it.sets) }
    }

/**
 * 시작할 때 채우는 세트. 줄 구성은 루틴 목표, 지난 기록, 빈 세트 3개 순으로 정하고
 * 값은 같은 자리의 세트에서만 가져온다. 마지막 운동 뒤에 목표를 고쳤으면 목표 값이 먼저다.
 */
fun prefill(
    itemId: String,
    exercise: Exercise,
    last: LastTime?,
    unit: WeightUnit,
    goal: RoutineItem? = null,
): WorkoutItem {
    val goals = goal?.sets?.ifEmpty { null }
    val useGoal = goals != null && last != null && goal.goalSetAt > (last.workout.endAt ?: 0)
    val base = goals ?: last?.sets ?: List(DEFAULT_SETS) { blankSet(exercise, unit) }
    val before = last?.sets?.bySlot().orEmpty()
    val sets = base.zip(base.slots()).map { (set, slot) ->
        val past = before[slot.key]
        val target = set.takeIf { goals != null }
        val sources = (if (useGoal) listOf(target, past) else listOf(past, target)).filterNotNull()
        val weighed = sources.firstOrNull { it.weight.isNotEmpty() }?.takeIf { exercise.type.hasWeight }
        WorkoutSet(
            id = newId(),
            kind = set.kind,
            weight = weighed?.weight.orEmpty(),
            unit = weighed?.unit ?: if (exercise.type.hasWeight) unit else WeightUnit.Kg,
            reps = if (exercise.type.hasReps) sources.firstOrNull { it.reps.isNotEmpty() }?.reps.orEmpty() else "",
            seconds = if (exercise.type.hasTime) sources.firstOrNull { it.seconds.isNotEmpty() }?.seconds.orEmpty() else "",
        )
    }
    return WorkoutItem(itemId, exercise.id, sets, goal?.restSec, newGoal = useGoal)
}

private const val DEFAULT_SETS = 3

fun startRoutine(routine: Routine, workouts: List<Workout>, exercises: Exercises, unit: WeightUnit, now: Long) = Workout(
    newId(), routine.name, now, routineId = routine.id,
    items = routine.items.map { prefill(newId(), exercises[it.exerciseId], lastTime(it.exerciseId, workouts), unit, it) },
)

fun startFree(now: Long) = Workout(newId(), "자유 운동", now)

/** 같은 종목과 값으로 새로 시작할 운동. 지운 루틴과는 연결하지 않음 */
fun Workout.again(routines: List<Routine>, now: Long) = Workout(
    newId(), name, now,
    routineId = routineId?.takeIf { id -> routines.any { it.id == id } },
    items = items.map { item ->
        WorkoutItem(newId(), item.exerciseId, item.sets.map { it.copy(id = newId(), done = false, doneAt = null) }, item.restSec)
    },
)

/** 가장 오래 쉰 루틴부터. 한 번도 하지 않은 루틴이 맨 앞 */
data class RoutineTurn(val routine: Routine, val last: Workout?)

fun routineTurns(routines: List<Routine>, workouts: List<Workout>): List<RoutineTurn> =
    routines.map { routine -> RoutineTurn(routine, workouts.firstOrNull { it.routineId == routine.id }) }
        .sortedWith(compareBy(nullsFirst(workoutOrder)) { it.last })

/** 운동 중에 바로 고를 종목. 자주 한 순서이고 이미 추가한 종목은 뺌 */
fun Records.frequentExercises(exercises: Exercises, part: BodyPart?, limit: Int = 5): List<Exercise> {
    val used = workouts.flatMap { it.items }.groupingBy { it.exerciseId }.eachCount()
    val added = active?.items.orEmpty().map { it.exerciseId }.toSet()
    return exercises.visible.filter { it.id !in added && (part == null || it.part == part) }.sortedByDescending { used[it.id] ?: 0 }.take(limit)
}
