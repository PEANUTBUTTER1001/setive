package com.setive.core.data

import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.domain.Messages
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.workout.ExerciseDraft
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.RoutineItem
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.bestsOf
import com.setive.core.domain.workout.changeSettings
import com.setive.core.domain.workout.errors
import com.setive.core.domain.workout.problem
import com.setive.core.domain.workout.toRoutine
import com.setive.core.domain.workout.SetField
import com.setive.core.domain.workout.normalized
import com.setive.core.domain.workout.totals
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 루틴, 종목, 지난 기록을 고친 결과 */
class RecordEditorTest {
    private var clock = 1_800_000_000_000L
    private val library = builtInLibrary()
    private val messages = Messages()
    private val timer = MemoryTimer { clock }
    private val bench = "e0"
    private val row = library.exercises.first { it.name == "바벨 로우" }.id
    private val routine = Routine("r", "상체", listOf(goal("a", bench, "60"), goal("b", row, "50")))
    private val old = workout("w1", clock - 5 * DAY, "50")
    private val recent = workout("w2", clock - 2 * DAY, "55")
    private val store = MemoryRecords(Records(listOf(routine), listOf(recent, old)), library)
    private val editor = RecordEditor(store, messages) { clock }
    private val session = WorkoutSession(store, timer, messages) { clock }

    private val state get() = store.state.value as RecordState.Ready
    private val records get() = state.records

    private fun goal(id: String, exercise: String, weight: String) = RoutineItem(id, exercise, List(3) { WorkoutSet("$id$it", weight = weight, reps = "8") })
    private fun workout(id: String, at: Long, weight: String) = Workout(
        id, "상체", at, at + 3_600_000, "r",
        items = listOf(WorkoutItem("$id-i", bench, List(3) { WorkoutSet("$id-$it", weight = weight, reps = "8", done = true, doneAt = at + it) })),
    )

    private fun draft(name: String, type: RecordType = RecordType.Weight) =
        ExerciseDraft(name, BodyPart.Chest, Equipment.Machine, type, listOf(BodyPart.Chest, BodyPart.Triceps), " 별명 , ,LP", "press")

    @Test
    fun onlyTheEditedExerciseUsesItsNewGoal() = runBlocking {
        val edited = routine.copy(items = routine.items.mapIndexed { i, item -> if (i == 0) item.copy(sets = item.sets.map { it.copy(weight = "070.0") }) else item })
        assertTrue(editor.saveRoutine(edited))
        val saved = records.routines.single()
        assertEquals(listOf(clock, 0L), saved.items.map { it.goalSetAt })
        assertEquals("70", saved.items[0].sets[0].weight)
        assertEquals("루틴을 저장했습니다", messages.current.value!!.text)
        // 값을 고치지 않고 저장하면 지난 기록을 계속 먼저 씀
        clock += 1000
        editor.saveRoutine(saved)
        assertEquals(saved, records.routines.single())

        session.startRoutine("r")
        assertEquals("70", records.active!!.items[0].sets[0].weight)
        assertTrue(records.active!!.items[0].newGoal)
        assertFalse(records.active!!.items[1].newGoal)
    }

    @Test
    fun addedExerciseStartsWithItsGoal() = runBlocking {
        assertTrue(editor.saveRoutine(routine.copy(items = routine.items + goal("new", bench, "50"))))
        assertEquals(List(routine.items.size) { 0L } + clock, records.routines.single().items.map { it.goalSetAt })
    }

    @Test
    fun routineNeedsANameAndAnExercise() {
        assertEquals("루틴 이름이 필요합니다", routine.copy(name = " ").problem())
        assertEquals("종목이 하나 이상 필요합니다", routine.copy(items = emptyList()).problem())
        assertNull(routine.problem())
    }

    @Test
    fun unreadableGoalsAreSavedAsBlank() = runBlocking {
        val sets = listOf("-5" to "8", "." to "0", "" to "", "20" to "-")
        editor.saveRoutine(Routine("n", "새 루틴", listOf(RoutineItem("x", bench, sets.mapIndexed { i, (w, r) -> WorkoutSet("s$i", weight = w, reps = r) }))))
        assertEquals(listOf("" to "8", "" to "", "" to "", "20" to ""), records.routines.first().items[0].sets.map { it.weight to it.reps })
        assertEquals(listOf("n", "r"), records.routines.map { it.id })
    }

    @Test
    fun failedSaveChangesNothing() = runBlocking {
        val before = records
        store.failing = true
        assertFalse(editor.saveRoutine(routine.copy(name = "바꿈")))
        assertNull(editor.saveExercise(draft("새 종목"), null))
        assertFalse(editor.saveWorkout(old.copy(note = "바꿈")))
        assertEquals(before, records)
        assertNull(messages.current.value)
    }

    @Test
    fun copiedAndDeletedRoutines() {
        editor.copyRoutine("r")
        val (first, copy) = records.routines
        assertEquals(routine, first)
        assertEquals("상체 복사본", copy.name)
        val ids = records.routines.flatMap { r -> listOf(r.id) + r.items.flatMap { i -> listOf(i.id) + i.sets.map { it.id } } }
        assertEquals(ids.size, ids.toSet().size)
        editor.deleteRoutine("r")
        assertEquals(listOf(copy), records.routines)
        assertEquals(2, records.workouts.size)
        messages.undo()
        assertEquals(listOf(routine, copy), records.routines)
    }

    @Test
    fun savedWorkoutBecomesARoutineWithoutANewGoal() = runBlocking {
        val made = recent.toRoutine()
        assertTrue(made.items.single().sets.none { it.done })
        editor.saveRoutine(made)
        assertEquals(recent.endAt, records.routines.first().items[0].goalSetAt)
    }

    @Test
    fun goalEditedWhileSavingARecordAsARoutineIsUsedNext() = runBlocking {
        val made = recent.toRoutine()
        editor.saveRoutine(made.copy(items = made.items.map { item -> item.copy(sets = item.sets.map { it.copy(weight = "65") }) }), made)
        session.startRoutine(made.id)
        assertEquals("65", records.active!!.items[0].sets[0].weight)
    }

    @Test
    fun typeIsLockedOnceASetIsDoneInTheRunningWorkout() = runBlocking {
        val id = editor.saveExercise(draft("랜드마인"), null)!!
        session.startFree()
        session.add(listOf(id))
        editor.saveExercise(draft("랜드마인", RecordType.Bodyweight), id)
        assertEquals(RecordType.Bodyweight, state.exercises[id].type)
        val item = records.active!!.items[0]
        session.type(item.id, item.sets[0].id, SetField.Reps, "8")
        session.check(item.id, item.sets[0].id)
        editor.saveExercise(draft("랜드마인", RecordType.Time), id)
        assertEquals(RecordType.Bodyweight, state.exercises[id].type)
    }

    @Test
    fun smallNumbersAreWrittenWithoutAnExponent() {
        assertEquals("0.0005", WorkoutSet("s", weight = "0.0005", reps = "8").normalized().weight)
        assertEquals("62.5", WorkoutSet("s", weight = "62.50", reps = "8").normalized().weight)
    }

    @Test
    fun exerciseNamesAreCheckedAndTypeIsLockedAfterARecord() = runBlocking {
        assertEquals("종목 이름이 필요합니다", editor.problem(draft("  "), null))
        assertEquals("같은 이름의 종목이 이미 있습니다", editor.problem(draft(" 바벨 벤치프레스 "), null))
        val id = editor.saveExercise(draft(" 랜드마인 "), null)!!
        val made = state.exercises[id]
        assertTrue(id.startsWith("c") && made.custom)
        assertEquals("랜드마인", made.name)
        assertEquals(listOf(BodyPart.Triceps), made.helpers)
        assertEquals(listOf("별명", "LP"), made.aliases)
        assertNull(editor.problem(draft("랜드마인"), id))
        assertNotNull(editor.problem(draft("랜드마인"), null))

        editor.saveExercise(draft("랜드마인", RecordType.Time), id)
        assertEquals(RecordType.Time, state.exercises[id].type)
        store.change { all -> all.copy(workouts = listOf(recent.copy(id = "w3", items = recent.items.map { it.copy(exerciseId = id) })) + all.workouts) }
        editor.saveExercise(draft("랜드마인 2", RecordType.Weight), id)
        assertEquals(RecordType.Time to "랜드마인 2", state.exercises[id].let { it.type to it.name })

        // 숨긴 종목은 목록에서만 빠지고 이름은 다시 쓸 수 있음
        editor.hideExercise(id)
        assertTrue(state.exercises.visible.none { it.id == id })
        assertEquals("랜드마인 2", state.exercises[id].name)
        assertNull(editor.problem(draft("랜드마인 2"), null))
        messages.undo()
        assertTrue(state.exercises.visible.any { it.id == id })
    }

    @Test
    fun restComesFromTheWorkoutThenTheExerciseThenTheDefault() {
        store.changeSettings { it.copy(restSec = 120) }
        session.startRoutine("r")
        val item = { records.active!!.items[0] }
        assertEquals(120, session.restSec(item()))
        editor.setRest(bench, 200)
        assertEquals(200, session.restSec(item()))
        session.setRest(item().id, 45)
        assertEquals(45, session.restSec(item()))
        session.setRest(item().id, null)
        editor.setRest(bench, null)
        assertEquals(120, session.restSec(item()))
    }

    @Test
    fun editedRecordChangesTotalsAndBests() = runBlocking {
        assertEquals(1, bestsOf(recent, records.workouts, state.exercises).count { it.label == "최고 중량" })
        val draft = old.copy(items = old.items.map { item -> item.copy(sets = item.sets.map { it.copy(weight = "90") }) })
        assertTrue(editor.saveWorkout(draft))
        assertEquals(90L * 8 * 3, records.workouts.last().totals(state.exercises, WeightUnit.Kg).volume)
        assertEquals(0, bestsOf(recent, records.workouts, state.exercises).size)
        assertNull(timer.timer.value)
        val broken = old.copy(items = old.items.map { item -> item.copy(sets = item.sets.mapIndexed { i, it -> if (i == 1) it.copy(reps = "0") else it }) })
        assertEquals(setOf("w1-1"), broken.errors(state.exercises).keys)
    }

    @Test
    fun deletedRecordComesBackInOrder() {
        editor.deleteWorkout("w2")
        assertEquals(listOf(old), records.workouts)
        messages.undo()
        assertEquals(listOf(recent, old), records.workouts)
    }

    @Test
    fun repeatingAWorkoutLeavesTheRecordAlone() {
        clock += 1000
        session.repeat("w2")
        val active = records.active!!
        assertEquals(clock, active.startAt)
        assertEquals("r", active.routineId)
        assertTrue(active.items[0].sets.none { it.done || it.doneAt != null || it.id in recent.items[0].sets.map { s -> s.id } })
        assertEquals(listOf(recent, old), records.workouts)
        session.discard(undo = false)
        editor.deleteRoutine("r")
        session.repeat("w2")
        assertNull(records.active!!.routineId)
    }

    private companion object {
        const val DAY = 86_400_000L
    }
}
