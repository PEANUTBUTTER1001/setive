package com.setive.core.domain.workout

import com.setive.core.domain.Messages
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.timer.RestLabel
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerStatus
import kotlin.math.floor
import kotlinx.coroutines.flow.MutableStateFlow

enum class CheckResult {
    Ignored,
    /** 앞 세트를 먼저 해야 함 */
    OutOfTurn,
    Invalid,
    Done,
    Undone,
    /** 세트는 저장했고, 따로 켠 타이머를 세트 휴식으로 바꿀지 물어야 함 */
    AskRest,
}

/**
 * 진행 중인 운동의 모든 조작. 기록과 세트 휴식을 함께 바꾼다.
 * 메인 스레드에서만 호출한다. [clock]은 시계 시각(ms)
 */
class WorkoutSession(
    private val store: RecordStore,
    private val timer: TimerController,
    private val messages: Messages,
    private val clock: () -> Long,
) {
    /** 펼쳐 둔 종목 */
    val openItem = MutableStateFlow<String?>(null)
    val errors = MutableStateFlow<Map<String, SetError>>(emptyMap())

    private var lastCheck: Pair<String, Long>? = null

    private val active get() = store.ready?.records?.active
    private val exercises get() = store.ready?.exercises ?: Exercises(emptyList())
    private val unit get() = store.settings.unit
    private val history get() = store.ready?.records?.workouts.orEmpty()

    // 시작과 종료

    fun startRoutine(id: String) {
        val routine = store.ready?.records?.routines?.firstOrNull { it.id == id } ?: return
        begin(startRoutine(routine, history, exercises, unit, clock()))
    }

    fun startFree() = begin(startFree(clock()))

    /** 지난 운동과 같은 구성으로 새로 시작. 지난 기록은 그대로 둠 */
    fun repeat(id: String) {
        val records = store.ready?.records ?: return
        val workout = records.workouts.firstOrNull { it.id == id } ?: return
        begin(workout.again(records.routines, clock()))
    }

    private fun begin(workout: Workout) {
        messages.dropUndo()
        openItem.value = workout.items.firstOrNull()?.id
        errors.value = emptyMap()
        lastCheck = null
        store.change { it.copy(active = workout) }
    }

    /** 완료한 세트만 기록으로 저장하고 끝냄. [endAt]이 없으면 지금 끝낸 것으로 함. 저장하지 못하면 null이고 운동을 계속함 */
    suspend fun finish(newGoals: Set<String> = emptySet(), endAt: Long? = null): Workout? {
        val done = active?.let { it.finished(endAt?.coerceAtLeast(it.startAt) ?: clock()) } ?: return null
        val saved = store.commit { records ->
            records.copy(
                active = null,
                workouts = (records.workouts + done).recentFirst(),
                routines = records.routines.map { if (it.id == done.routineId) it.withGoals(done, newGoals, done.endAt!!) else it },
            )
        }
        if (!saved) return null
        messages.dismiss()
        close()
        return done
    }

    fun discard(undo: Boolean) {
        val workout = active ?: return
        store.change { it.copy(active = null) }
        close()
        if (!undo) return messages.dropUndo()
        messages.show("운동을 삭제했습니다") {
            if (active == null) {
                openItem.value = workout.next()?.item?.id
                store.change { it.copy(active = workout) }
            }
        }
    }

    private fun close() {
        errors.value = emptyMap()
        openItem.value = null
        if (timer.timer.value?.rest != null) timer.end()
    }

    /** 완료한 뒤에 값을 지운 세트. 있으면 그 칸에 오류를 표시하고 끝내지 않음 */
    fun showBrokenSet(): Boolean {
        active?.items?.forEach { item ->
            val exercise = exercises[item.exerciseId]
            item.sets.forEachIndexed { i, set ->
                val error = set.takeIf { it.done }?.error(exercise.type) ?: return@forEachIndexed
                openItem.value = item.id
                errors.value = mapOf(set.id to error)
                messages.show("${exercise.name} ${item.sets.slots()[i].name}: ${error.message}")
                return true
            }
        }
        return false
    }

    // 세트

    fun check(itemId: String, setId: String): CheckResult {
        val workout = active ?: return CheckResult.Ignored
        val item = workout.item(itemId) ?: return CheckResult.Ignored
        val index = item.sets.indexOfFirst { it.id == setId }
        val set = item.sets.getOrNull(index) ?: return CheckResult.Ignored
        val now = clock()
        // 빠른 두 번 누름은 한 번으로. 완료 뒤 화면이 바뀌어 다른 세트가 손가락 아래로 와도 무시
        lastCheck?.let { (id, at) -> if (now - at in 0 until if (id == setId) SAME_SET_MS else OTHER_SET_MS) return CheckResult.Ignored }
        val turn = item.sets.indexOfFirst { !it.done }
        if (!set.done && turn != index) {
            messages.show("${item.sets.slots()[turn].name}부터 완료할 수 있습니다")
            return CheckResult.OutOfTurn
        }
        val exercise = exercises[item.exerciseId]
        if (set.done) {
            lastCheck = setId to now
            edit(itemId) { sets -> sets.map { if (it.id == setId) it.copy(done = false, doneAt = null) else it } }
            if (timer.timer.value?.rest?.setId == setId) timer.end()
            return CheckResult.Undone
        }
        set.error(exercise.type)?.let {
            errors.value += setId to it
            return CheckResult.Invalid
        }
        lastCheck = setId to now
        errors.value -= setId
        val done = set.normalized().copy(done = true, doneAt = now)
        edit(itemId) { sets -> sets.map { if (it.id == setId) done else it } }
        val changed = active ?: return CheckResult.Ignored
        if (changed.item(itemId)!!.sets.all { it.done }) changed.next(openItem.value)?.let { openItem.value = it.item.id }
        announceBest(exercise, changed, done)

        val current = timer.timer.value
        val next = changed.item(itemId)!!.sets.getOrNull(index + 1)
        if (next?.kind == SetKind.Drop && !next.done) {
            // 쉬지 않고 이어 감. 남아 있던 세트 휴식은 끝내고 따로 켠 타이머는 유지
            if (current != null && (current.rest != null || current.status == TimerStatus.Over)) timer.end()
            return CheckResult.Done
        }
        if (!store.settings.autoRest) {
            if (current?.status == TimerStatus.Over) timer.end() else relabelRest()
            return CheckResult.Done
        }
        if (current != null && current.isLive && current.rest == null) return CheckResult.AskRest
        startRest(itemId, setId)
        return CheckResult.Done
    }

    private fun announceBest(exercise: Exercise, workout: Workout, set: WorkoutSet) {
        if (!store.settings.announceBest || !set.isMain) return
        val hits = bestMoments(exercise, workout, history).filter { it.set.id == set.id }
        if (hits.isNotEmpty()) messages.show("신기록 · " + hits.joinToString { "${it.label} ${it.value(unit).plain()}" }, isBest = true)
    }

    /** 입력칸에 글자를 쓸 때마다 호출 */
    fun type(itemId: String, setId: String, field: SetField, text: String) {
        errors.value -= setId
        editSet(itemId, setId) { it.typed(field, text, unit) }
    }

    /** 지금 할 세트의 값을 한 칸씩 바꿈. 완료 직후에 바뀐 버튼을 잘못 누른 것은 무시 */
    fun step(itemId: String, setId: String, field: SetField, up: Boolean) {
        if (clock() - (lastCheck?.second ?: 0) in 0 until OTHER_SET_MS) return
        val item = active?.item(itemId) ?: return
        val set = item.sets.firstOrNull { it.id == setId } ?: return
        val type = exercises[item.exerciseId].type
        val (now, size, least) = when (field) {
            SetField.Weight -> Triple(set.weightText(unit).toNumber(), unit.step, if (type == RecordType.Weight) 0.0 else 0.5)
            SetField.Reps -> Triple(set.repsCount, 1.0, 1.0)
            SetField.Seconds -> Triple(set.secondsCount, 5.0, 1.0)
        }
        type(itemId, setId, field, trimmed(maxOf(least, floor(((now ?: 0.0) + if (up) size else -size) * 100 + 0.5) / 100)))
    }

    fun setWeight(itemId: String, setId: String, weight: Double) = type(itemId, setId, SetField.Weight, trimmed(weight))

    fun addSet(itemId: String) = edit(itemId) { it.plusNext(blankFor(itemId)) }
    fun copySet(itemId: String, setId: String) = edit(itemId) { it.plusCopy(setId) }
    fun addDrop(itemId: String, setId: String) = edit(itemId) { it.plusDrop(setId) }
    fun setKind(itemId: String, setId: String, kind: SetKind) = edit(itemId) { it.withKind(setId, kind) }

    fun addWarmup(itemId: String) {
        openItem.value = itemId
        edit(itemId) { it.plusWarmup(blankFor(itemId)) }
    }

    private fun blankFor(itemId: String) = blankSet(exercises[active?.item(itemId)?.exerciseId.orEmpty()], unit)

    fun removeSet(itemId: String, setId: String) = undoable("세트를 삭제했습니다") {
        if (timer.timer.value?.rest?.setId == setId) timer.end()
        edit { workout ->
            workout.changeSets(itemId) { it.without(setId) }.let { it.copy(items = it.items.filter { item -> item.sets.isNotEmpty() }) }
        }
    }

    // 종목

    fun open(itemId: String) {
        openItem.value = itemId
        relabelRest()
    }

    /** 고른 순서대로 끝에 추가. 할 세트가 남은 종목이 없으면 추가한 종목을 펼침 */
    fun add(exerciseIds: List<String>, open: Boolean = false) {
        val before = active ?: return
        val added = exerciseIds.map { prefill(newId(), exercises[it], lastTime(it, history), unit) }
        if (added.isEmpty()) return
        val left = before.next(openItem.value) != null
        edit { it.copy(items = it.items + added) }
        if (open || !left) openItem.value = added.first().id
        relabelRest()
    }

    fun moveItem(itemId: String, by: Int) = edit { it.move(itemId, by) }

    fun removeItem(itemId: String) = undoable("종목을 뺐습니다") {
        if (timer.timer.value?.rest?.itemId == itemId) timer.end()
        edit { it.copy(items = it.items.filter { item -> item.id != itemId }) }
        openItem.value = active?.let { (it.next(openItem.value)?.item ?: it.items.firstOrNull())?.id }
    }

    fun setRest(itemId: String, sec: Int?) = edit { it.change(itemId) { item -> item.copy(restSec = sec) } }

    /** [itemId]가 없으면 운동 전체의 메모 */
    fun setNote(itemId: String?, note: String) = edit { workout ->
        if (itemId == null) workout.copy(note = note) else workout.change(itemId) { it.copy(note = note) }
    }

    // 휴식

    /** 이 운동에서 정한 시간, 종목의 기본값, 공통 기본값 순 */
    fun restSec(item: WorkoutItem?) = item?.restSec ?: store.ready?.records?.defaultRest(item?.exerciseId) ?: store.settings.restSec

    /** 세트를 완료한 뒤의 휴식 */
    fun startRest(itemId: String, setId: String) {
        timer.start(restSec(active?.item(itemId)), label(itemId, setId))
    }

    /** 세트와 관계없이 바로 쉼 */
    fun startRest() {
        val item = active?.let { it.item(openItem.value) ?: it.next(openItem.value)?.item }
        timer.start(restSec(item), label(item?.id, null))
    }

    /** 휴식 알림을 눌러 들어왔을 때 쉬던 종목을 펼침 */
    fun openResting() {
        val item = active?.item(timer.timer.value?.rest?.itemId) ?: return
        if (item.sets.any { !it.done }) open(item.id)
    }

    private fun relabelRest() {
        val rest = timer.timer.value?.rest ?: return
        timer.relabel(label(rest.itemId, rest.setId))
    }

    private fun label(itemId: String?, setId: String?): RestLabel {
        val workout = active ?: return RestLabel(itemId, setId, "휴식", NOTHING_LEFT)
        val item = workout.item(itemId)
        val title = when {
            item == null -> workout.name
            item.sets.any { it.id == setId && it.kind == SetKind.Warmup } -> "${exercises[item.exerciseId].name} 워밍업"
            else -> "${exercises[item.exerciseId].name} ${item.sets.doneCount}" + if (workout.routineId != null) "/${item.sets.mainCount}" else "세트 완료"
        }
        val next = workout.next(openItem.value)?.let { "${exercises[it.item.exerciseId].name} ${it.slot.name} 차례" } ?: NOTHING_LEFT
        return RestLabel(itemId, setId, title, next)
    }

    // 공통

    private fun edit(itemId: String, block: (List<WorkoutSet>) -> List<WorkoutSet>) = edit { it.changeSets(itemId, block) }

    private fun editSet(itemId: String, setId: String, block: (WorkoutSet) -> WorkoutSet) =
        edit(itemId) { sets -> sets.map { if (it.id == setId) block(it) else it } }

    private fun edit(block: (Workout) -> Workout) {
        messages.dropUndo()
        store.change { records -> records.copy(active = records.active?.let(block)) }
        relabelRest()
    }

    private fun undoable(text: String, act: () -> Unit) {
        val before = active ?: return
        val open = openItem.value
        val resting = timer.timer.value
        act()
        messages.show(text) {
            if (active?.id != before.id) return@show
            store.change { it.copy(active = before) }
            openItem.value = open
            resting?.let(timer::restore)
            relabelRest()
        }
    }

    private companion object {
        const val SAME_SET_MS = 600L
        const val OTHER_SET_MS = 400L
        const val NOTHING_LEFT = "남은 세트 없음"
    }
}
