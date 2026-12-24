package com.setive.core.data

import com.setive.core.data.prototype.FixedSettings
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.domain.Messages
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.workout.CheckResult
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.RoutineItem
import com.setive.core.domain.workout.SetField
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.bestsOf
import com.setive.core.domain.workout.next
import com.setive.core.domain.workout.totals
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 기획안의 인수 시나리오 가운데 운동 한 회에 관한 것 */
class WorkoutScenarioTest {
    private var clock = 1_800_000_000_000L
    private val library = builtInLibrary()
    private val timer = MemoryTimer { clock }
    private val messages = Messages()
    private val settings = FixedSettings()
    private val bench = "e0"
    private val row = library.exercises.first { it.name == "바벨 로우" }.id

    private val routine = Routine("r", "상체", listOf(item("a", bench, 3, "60", "8"), item("b", row, 2, "50", "10")))
    private val store = MemoryRecords(Records(routines = listOf(routine)), library)
    private val session = WorkoutSession(store, timer, settings, messages) { clock }

    private val state get() = store.state.value as RecordState.Ready
    private val active get() = state.records.active!!
    private fun sets(i: Int = 0) = active.items[i].sets
    private val resting get() = timer.timer.value

    private fun item(id: String, exercise: String, sets: Int, weight: String, reps: String, goalSetAt: Long = 0) =
        RoutineItem(id, exercise, List(sets) { WorkoutSet("$id$it", weight = weight, reps = reps) }, goalSetAt = goalSetAt)

    private fun check(set: Int, item: Int = 0): CheckResult {
        clock += 1000
        return session.check(active.items[item].id, sets(item)[set].id)
    }

    private fun finish(vararg goals: String): Workout {
        clock += 1000
        return runBlocking { session.finish(goals.toSet()) }!!
    }

    @Test
    fun at02PrefilledSetIsDoneInOneTapAndAnEditedGoalWins() {
        session.startRoutine("r")
        assertEquals("60", sets()[0].weight)
        assertEquals(CheckResult.Done, check(0))
        assertEquals("바벨 벤치프레스 1/3", resting!!.rest!!.title)
        assertEquals("바벨 벤치프레스 2세트 차례", resting!!.rest!!.next)
        assertEquals(90, resting!!.initialSec)
        // 오늘 값이 다음 운동에 채워짐
        session.type(active.items[0].id, sets()[1].id, SetField.Weight, "65")
        check(1)
        finish()
        clock += 86_400_000
        session.startRoutine("r")
        assertEquals(listOf("60", "65"), sets().take(2).map { it.weight })
        assertTrue(sets().none { it.done })
        session.discard(undo = false)
        // 마지막 운동 뒤에 목표를 고치면 목표가 우선
        clock += 1000
        store.change { it.copy(routines = listOf(routine.copy(items = listOf(item("a", bench, 3, "70", "5", clock), routine.items[1])))) }
        clock += 1000
        session.startRoutine("r")
        assertEquals(listOf("70" to "5", "70" to "5", "70" to "5"), sets().map { it.weight to it.reps })
    }

    @Test
    fun at05QuickTapsUndoAndUnrelatedTimers() {
        session.startRoutine("r")
        val item = active.items[0].id
        assertEquals(CheckResult.Done, session.check(item, sets()[0].id))
        val id = resting!!.id
        clock += 500
        assertEquals(CheckResult.Ignored, session.check(item, sets()[0].id))
        clock -= 101
        assertEquals(CheckResult.Ignored, session.check(item, sets()[1].id))
        assertEquals(id, resting!!.id)
        assertEquals(1, sets().count { it.done })
        clock += 1
        assertEquals(CheckResult.Done, session.check(item, sets()[1].id))
        // 앞 세트를 취소해도 지금 도는 휴식은 다른 세트의 것이므로 유지
        assertEquals(CheckResult.Undone, check(0))
        assertNotNull(resting)
        assertEquals(CheckResult.Undone, check(1))
        assertNull(resting)
    }

    @Test
    fun setsAreDoneInOrderAndOnlyWithValues() {
        session.startRoutine("r")
        assertEquals(CheckResult.OutOfTurn, check(1))
        assertEquals("1세트부터 완료할 수 있습니다", messages.current.value!!.text)
        for (reps in listOf("", "0", "-3")) {
            session.type(active.items[0].id, sets()[0].id, SetField.Reps, reps)
            assertEquals(reps, CheckResult.Invalid, check(0))
            assertEquals(setOf(sets()[0].id), session.errors.value.keys)
        }
        session.type(active.items[0].id, sets()[0].id, SetField.Reps, "8")
        assertEquals(emptyMap<Any, Any>(), session.errors.value)
        assertEquals(CheckResult.Done, check(0))
        assertNull(timer.timer.value!!.rest!!.setId.takeIf { it != sets()[0].id })
    }

    @Test
    fun at07SeparateTimerIsKeptUntilTheUserDecides() {
        timer.start(120)
        timer.end()
        assertNull(state.records.active)
        assertEquals(emptyList<Any>(), state.records.workouts)
        timer.start(120)
        session.startRoutine("r")
        assertEquals(CheckResult.AskRest, check(0))
        // 물어보기 전에 세트는 이미 저장됨
        assertTrue(sets()[0].done)
        assertNull(resting!!.rest)
        session.startRest(active.items[0].id, sets()[0].id)
        assertEquals("바벨 벤치프레스 1/3", resting!!.rest!!.title)
        // 운동을 끝내면 세트 휴식은 끝나고, 따로 켠 타이머는 이어짐
        finish()
        assertNull(resting)
        session.startRoutine("r")
        timer.start(120)
        check(0)
        finish()
        assertEquals(TimerStatus.Running, resting!!.status)
    }

    @Test
    fun at13WarmupsDoNotCount() {
        fun once(warmup: Boolean): Workout {
            session.startRoutine("r")
            if (warmup) {
                session.addWarmup(active.items[0].id)
                val set = sets().first()
                assertEquals(SetKind.Warmup, set.kind)
                session.type(active.items[0].id, set.id, SetField.Weight, "100")
                session.type(active.items[0].id, set.id, SetField.Reps, "20")
                check(0)
                assertEquals("바벨 벤치프레스 워밍업", resting!!.rest!!.title)
            }
            check(if (warmup) 1 else 0)
            return finish()
        }
        val plain = once(warmup = false)
        val warm = once(warmup = true)
        fun totals(w: Workout) = w.totals(state.exercises, WeightUnit.Kg)
        assertEquals(totals(plain), totals(warm))
        assertEquals(emptyList<Any>(), bestsOf(warm, state.records.workouts, state.exercises))
        session.startRoutine("r")
        assertEquals("60", sets().first { it.isMain }.weight)
    }

    @Test
    fun at14DropSetsRunWithoutRest() {
        session.startRoutine("r")
        check(0)
        assertNotNull(resting)
        val item = active.items[0].id
        session.addDrop(item, sets()[1].id)
        session.addDrop(item, sets()[2].id)
        assertEquals(listOf(SetKind.Main, SetKind.Main, SetKind.Drop, SetKind.Drop, SetKind.Main), sets().map { it.kind })
        check(1)
        assertNull("남아 있던 휴식을 끝냄", resting)
        check(2)
        assertNull(resting)
        check(3)
        assertEquals("바벨 벤치프레스 2/3", resting!!.rest!!.title)
        assertEquals(2, finish().totals(state.exercises, WeightUnit.Kg).sets)
    }

    @Test
    fun removingIsUndoneTogetherWithTheRest() {
        session.startRoutine("r")
        check(0)
        val before = active
        val rest = resting
        session.removeSet(active.items[0].id, sets()[0].id)
        assertNull(resting)
        assertEquals(2, sets().size)
        messages.undo()
        assertEquals(before, active)
        assertEquals(rest, resting)

        session.removeItem(active.items[0].id)
        assertEquals(1, active.items.size)
        assertNull(resting)
        messages.undo()
        assertEquals(before, active)
        assertEquals(before.items[0].id, session.openItem.value)
        assertNotNull(resting)

        session.discard(undo = true)
        assertNull(state.records.active)
        messages.undo()
        assertEquals(before, active)

        // 삭제한 뒤 다른 값을 고쳤으면 그 값을 잃지 않도록 되돌리기를 거둠
        session.removeSet(active.items[0].id, sets()[0].id)
        session.type(active.items[0].id, sets()[0].id, SetField.Reps, "12")
        assertNull(messages.current.value)
        assertEquals("12", sets()[0].reps)
    }

    @Test
    fun finishKeepsOnlyDoneSetsAndChosenGoals() {
        session.startRoutine("r")
        session.type(active.items[0].id, sets()[0].id, SetField.Weight, "80")
        check(0)
        session.type(active.items[1].id, sets(1)[0].id, SetField.Weight, "55")
        check(0, item = 1)
        val done = finish(bench)
        assertEquals(listOf(1, 1), done.items.map { it.sets.size })
        assertNull(state.records.active)
        val saved = state.records.routines[0]
        assertEquals("80", saved.items[0].sets[0].weight)
        assertEquals("60", saved.items[0].sets[1].weight)
        assertEquals("50", saved.items[1].sets[0].weight)
    }

    @Test
    fun failedFinishKeepsTheWorkoutAndItsRest() {
        session.startRoutine("r")
        check(0)
        store.failing = true
        assertNull(runBlocking { session.finish() })
        assertTrue(state.saveFailed)
        assertTrue(sets()[0].done)
        assertNotNull(resting)
        store.failing = false
        assertNotNull(runBlocking { session.finish() })
        assertNull(resting)
    }

    @Test
    fun aDoneSetEmptiedLaterStopsTheFinish() {
        session.startRoutine("r")
        assertFalse(session.showBrokenSet())
        check(0)
        session.type(active.items[0].id, sets()[0].id, SetField.Reps, "")
        session.open(active.items[1].id)
        assertTrue(session.showBrokenSet())
        assertEquals(active.items[0].id, session.openItem.value)
        assertEquals(setOf(sets()[0].id), session.errors.value.keys)
    }

    @Test
    fun withoutAutoRestTheTimerIsLeftAlone() {
        settings.settings.value = Settings(autoRest = false)
        session.startRoutine("r")
        assertEquals(CheckResult.Done, check(0))
        assertNull(resting)
        session.startRest()
        assertEquals(active.items[0].id, resting!!.rest!!.itemId)
        check(1)
        assertEquals("바벨 벤치프레스 2/3", resting!!.rest!!.title)
    }

    @Test
    fun restFollowsTheExerciseAndNamesTheNextOne() {
        session.startRoutine("r")
        session.setRest(active.items[0].id, 150)
        repeat(3) { check(it) }
        assertEquals(150, resting!!.initialSec)
        assertEquals("바벨 로우 1세트 차례", resting!!.rest!!.next)
        assertEquals(active.items[1].id, session.openItem.value)
        repeat(2) { check(it, item = 1) }
        assertEquals("남은 세트 없음", resting!!.rest!!.next)
        assertNull(active.next())
    }

    @Test
    fun recoveredRecordsAreMerged() {
        session.startRoutine("r")
        check(0)
        val old = state.records
        val new = Records(active = old.active!!.copy(id = "new", items = emptyList()))
        val merged = new.mergedWith(old)
        assertEquals("new", merged.active!!.id)
        // 되찾은 진행 중 운동은 마지막 세트를 완료한 때에 끝낸 것으로 남김
        assertEquals(old.active!!.id, merged.workouts.single().id)
        assertEquals(clock, merged.workouts.single().endAt)
        assertEquals(old.active, Records().mergedWith(old).active)
    }
}
