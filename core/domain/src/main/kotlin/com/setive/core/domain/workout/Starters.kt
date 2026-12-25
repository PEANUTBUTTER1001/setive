package com.setive.core.domain.workout

/** 가져오면 내 루틴으로 복사되는 기본 루틴 */
data class Starter(val id: String, val name: String, val note: String, val days: List<StarterDay>)

data class StarterDay(val name: String, val items: List<StarterItem>) {
    val setCount get() = items.sumOf { it.sets }
}

/** [amount]는 횟수. 시간 종목은 초 */
data class StarterItem(val exerciseId: String, val sets: Int, val amount: Int)

/** 이름이 겹치면 뒤에 번호를 붙여 내 루틴 맨 앞에 추가. 중량은 비워 둠 */
fun List<Routine>.plus(starter: Starter, exercises: Exercises, unit: WeightUnit): List<Routine> {
    val names = map { it.name }.toMutableSet()
    val added = starter.days.map { day ->
        val name = generateSequence(1) { it + 1 }.map { if (it == 1) day.name else "${day.name} $it" }.first { it !in names }
        names += name
        Routine(
            newId(), name,
            day.items.map { item ->
                val exercise = exercises[item.exerciseId]
                val amount = item.amount.toString()
                RoutineItem(
                    newId(), item.exerciseId,
                    List(item.sets) {
                        blankSet(exercise, unit).let { if (exercise.type.hasTime) it.copy(seconds = amount) else it.copy(reps = amount) }
                    },
                )
            },
        )
    }
    return added + this
}
