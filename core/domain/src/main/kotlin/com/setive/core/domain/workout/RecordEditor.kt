package com.setive.core.domain.workout

import com.setive.core.domain.Messages
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.health.BodyWeight
import java.time.LocalDate

/** 저장할 수 없는 이유. 문제가 없으면 null */
fun Routine.problem(): String? = when {
    name.isBlank() -> "루틴 이름이 필요합니다"
    items.isEmpty() -> "종목이 하나 이상 필요합니다"
    else -> null
}

/** 고쳐서 저장하려는 기록에서 잘못 적은 세트 */
fun Workout.errors(exercises: Exercises): Map<String, SetError> =
    items.flatMap { item -> item.sets.mapNotNull { set -> set.error(exercises[item.exerciseId].type)?.let { set.id to it } } }.toMap()

/** 목표로 저장할 세트. 비워 둔 칸은 그대로 두고, 숫자로 읽을 수 없거나 범위를 벗어난 값은 비움 */
internal fun WorkoutSet.goal(type: RecordType): WorkoutSet {
    fun String.keep(least: Double, whole: Boolean) = toNumber()?.takeIf { it >= least && (!whole || it % 1 == 0.0) }?.let { this }.orEmpty()
    return copy(
        weight = if (type.hasWeight) weight.keep(0.0, whole = false) else "",
        reps = if (type.hasReps) reps.keep(1.0, whole = true) else "",
        seconds = if (type.hasTime) seconds.keep(1.0, whole = true) else "",
        done = false,
        doneAt = null,
    ).normalized()
}

/** 끝낸 운동을 새 루틴의 초안으로 바꿈 */
fun Workout.toRoutine() = Routine(
    newId(), name,
    items.map { item ->
        RoutineItem(newId(), item.exerciseId, item.sets.map { it.copy(id = newId(), done = false, doneAt = null) }, item.restSec, endAt ?: 0)
    },
)

/** 운동을 끝내며 정한 목표는 그 운동의 종료 시각을 따라감. 그대로 두면 고친 기록보다 나중에 정한 목표로 보임 */
private fun Routine.moveGoals(from: Long, to: Long) =
    if (items.none { it.goalSetAt == from }) this else copy(items = items.map { if (it.goalSetAt == from) it.copy(goalSetAt = to) else it })

/** 종목을 만들거나 고칠 때 적는 내용 */
data class ExerciseDraft(
    val name: String,
    val part: BodyPart,
    val equipment: Equipment,
    val type: RecordType,
    val helpers: List<BodyPart>,
    /** 쉼표로 이은 다른 이름 */
    val aliases: String,
    val motion: String,
)

/** 루틴, 종목, 지난 기록을 고치는 조작. 메인 스레드에서만 호출 */
class RecordEditor(private val store: RecordStore, private val messages: Messages, private val clock: () -> Long) {
    private val records get() = store.ready?.records ?: Records()
    private val exercises get() = store.ready?.exercises ?: Exercises(emptyList())

    // 루틴

    /** 고친 종목은 다음 운동에서 새 목표를 먼저 씀. [start]는 고치기 전의 내용. 저장하지 못하면 false */
    suspend fun saveRoutine(draft: Routine, start: Routine? = null): Boolean {
        val old = records.routines.firstOrNull { it.id == draft.id } ?: start
        val unit = store.settings.unit
        val now = clock()
        val routine = draft.copy(
            name = draft.name.trim(),
            items = draft.items.map { item ->
                val type = exercises[item.exerciseId].type
                fun goals(sets: List<WorkoutSet>) = sets.map { it.kind to if (it.error(type) == null) it.normalized().text(type, unit) else it.reps }
                val before = old?.items?.firstOrNull { it.id == item.id }
                val changed = if (before == null) item.goalSetAt == 0L else goals(before.sets) != goals(item.sets)
                item.copy(
                    goalSetAt = if (changed) now else item.goalSetAt,
                    sets = item.sets.map { it.goal(type) },
                )
            },
        )
        val saved = store.commit { all ->
            val at = all.routines.indexOfFirst { it.id == routine.id }
            all.copy(routines = if (at < 0) listOf(routine) + all.routines else all.routines.map { if (it.id == routine.id) routine else it })
        }
        if (saved) messages.show("루틴을 저장했습니다")
        return saved
    }

    fun copyRoutine(id: String) {
        val source = records.routines.firstOrNull { it.id == id } ?: return
        val copy = source.copy(
            id = newId(),
            name = "${source.name} 복사본".take(NAME_LENGTH),
            items = source.items.map { item -> item.copy(id = newId(), sets = item.sets.map { it.copy(id = newId()) }) },
        )
        store.change { all -> all.copy(routines = all.routines.flatMap { if (it.id == id) listOf(it, copy) else listOf(it) }) }
        messages.show("루틴을 복제했습니다")
    }

    fun deleteRoutine(id: String) {
        val at = records.routines.indexOfFirst { it.id == id }
        val routine = records.routines.getOrNull(at) ?: return
        store.change { it.copy(routines = it.routines - routine) }
        messages.show("루틴을 삭제했습니다. 지난 기록은 유지됩니다.") {
            store.change { all -> all.copy(routines = all.routines.toMutableList().apply { add(minOf(at, size), routine) }) }
        }
    }

    fun addStarter(starter: Starter) {
        val before = records.routines
        val all = before.plus(starter, exercises, store.settings.unit)
        val added = all.take(all.size - before.size)
        store.change { it.copy(routines = added + it.routines) }
        messages.show(if (added.size > 1) "루틴 ${added.size}개를 추가했습니다" else "루틴을 추가했습니다") {
            store.change { it.copy(routines = it.routines - added.toSet()) }
        }
    }

    // 종목

    /** [id]가 없으면 새 종목 */
    fun problem(draft: ExerciseDraft, id: String?): String? = when {
        draft.name.isBlank() -> "종목 이름이 필요합니다"
        exercises.visible.any { it.name == draft.name.trim() && it.id != id } -> "같은 이름의 종목이 이미 있습니다"
        else -> null
    }

    /** 저장한 종목의 번호. 저장하지 못하면 null */
    suspend fun saveExercise(draft: ExerciseDraft, id: String?): String? {
        val key = id ?: "c${newId()}"
        fun fill(old: Exercise?) = Exercise(
            id = key,
            name = draft.name.trim(),
            part = draft.part,
            equipment = draft.equipment,
            // 기록이 있는 종목의 기록 방식을 바꾸면 지난 값을 읽을 수 없음
            type = old?.type?.takeIf { records.hasDone(key) } ?: draft.type,
            english = old?.english.orEmpty(),
            helpers = draft.helpers.filter { it != draft.part },
            aliases = draft.aliases.split(',').map { it.trim() }.filter { it.isNotEmpty() },
            motion = draft.motion,
            custom = true,
            archived = old?.archived == true,
        )
        val saved = store.commit { all ->
            all.copy(customExercises = if (id == null) listOf(fill(null)) + all.customExercises else all.customExercises.map { if (it.id == id) fill(it) else it })
        }
        return key.takeIf { saved }
    }

    fun hideExercise(id: String) {
        archive(id, true)
        messages.show("목록에서 숨겼습니다. 지난 기록은 유지됩니다.") { archive(id, false) }
    }

    fun showExercise(id: String) {
        archive(id, false)
        messages.show("목록에 되돌렸습니다")
    }

    private fun archive(id: String, hidden: Boolean) =
        store.change { all -> all.copy(customExercises = all.customExercises.map { if (it.id == id) it.copy(archived = hidden) else it }) }

    /** [sec]가 없으면 공통 기본값을 씀 */
    fun setRest(exerciseId: String, sec: Int?) =
        store.change { it.copy(restByExercise = if (sec == null) it.restByExercise - exerciseId else it.restByExercise + (exerciseId to sec)) }

    // 지난 기록

    /** 없던 기록이면 추가함. 잘못 적은 세트와 종목이 없는 기록은 부르는 쪽에서 먼저 거름. 저장하지 못하면 false */
    suspend fun saveWorkout(draft: Workout): Boolean {
        val workout = draft.copy(note = draft.note.trim(), items = draft.items.map { item -> item.copy(sets = item.sets.map { it.normalized() }) })
        val isNew = records.workouts.none { it.id == workout.id }
        val saved = store.commit { all ->
            val oldEnd = all.workouts.firstOrNull { it.id == workout.id }?.endAt
            all.copy(
                // 날짜를 바꾸면 순서도 바뀜
                workouts = (all.workouts.filter { it.id != workout.id } + workout).recentFirst(),
                routines = if (oldEnd == null || oldEnd == workout.endAt) all.routines else all.routines.map { it.moveGoals(oldEnd, workout.endAt!!) },
            )
        }
        if (saved) messages.show(if (isNew) "운동을 추가했습니다" else "기록을 수정했습니다")
        return saved
    }

    /** [watched]는 같은 때에 워치로 잰 운동의 시작 시각. 직접 삭제한 운동은 홈에서 다시 알리지 않음 */
    fun deleteWorkout(id: String, watched: Set<Long> = emptySet()) {
        val workout = records.workouts.firstOrNull { it.id == id } ?: return
        val skipped = watched - records.health.skipped
        store.change { it.copy(workouts = it.workouts - workout, health = it.health.copy(skipped = it.health.skipped + skipped)) }
        messages.show("기록을 삭제했습니다") {
            store.change { all -> all.copy(workouts = (all.workouts + workout).recentFirst(), health = all.health.copy(skipped = all.health.skipped - skipped)) }
        }
    }

    // 체중

    /** 같은 날에 다시 저장하면 바꿈. 저장하지 못하면 false */
    suspend fun saveWeight(weight: BodyWeight): Boolean {
        val isNew = records.weights.none { it.day == weight.day }
        val saved = store.commit { it.withWeight(weight) }
        if (saved) messages.show(if (isNew) "체중을 기록했습니다" else "체중을 수정했습니다")
        return saved
    }

    fun deleteWeight(day: LocalDate) {
        val weight = records.weights.firstOrNull { it.day == day } ?: return
        store.change { it.copy(weights = it.weights - weight) }
        messages.show("체중 기록을 삭제했습니다") { store.change { it.withWeight(weight) } }
    }

    private companion object {
        const val NAME_LENGTH = 40
    }
}
