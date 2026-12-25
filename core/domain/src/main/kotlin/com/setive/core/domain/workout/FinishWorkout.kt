package com.setive.core.domain.workout

/** 기록으로 남길 모양. 완료한 세트와 그런 세트가 있는 종목만 남김 */
fun Workout.finished(now: Long): Workout = copy(
    endAt = now,
    items = items.map { item -> item.copy(sets = item.sets.onlyDone().map { it.normalized() }, newGoal = false) }.filter { it.sets.isNotEmpty() },
)

/** 고른 종목만 오늘 기록을 다음 목표로 바꿈. 오늘 하지 않은 자리의 목표는 그대로 둠 */
fun Routine.withGoals(finished: Workout, exerciseIds: Set<String>, now: Long): Routine {
    val left = exerciseIds.toMutableSet()
    return copy(
        items = items.map { item ->
            val today = finished.items.firstOrNull { it.exerciseId == item.exerciseId }
            if (today == null || !left.remove(item.exerciseId)) return@map item
            val done = today.sets.slots().zip(today.sets.map { it.copy(id = newId(), done = false, doneAt = null) })
            val kept = item.sets.slots().zip(item.sets).filter { (slot, _) -> done.none { it.first.key == slot.key } }
            val order = compareBy<Pair<Slot, WorkoutSet>>({ it.first.group }, { it.first.number }, { it.first.drop })
            item.copy(sets = (done + kept).sortedWith(order).map { it.second }.fixKinds(), goalSetAt = now)
        },
    )
}
