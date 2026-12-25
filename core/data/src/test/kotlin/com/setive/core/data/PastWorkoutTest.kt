package com.setive.core.data

import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.domain.Messages
import com.setive.core.domain.workout.Metric
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.RoutineItem
import com.setive.core.domain.workout.Span
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.WorkoutTime
import com.setive.core.domain.workout.bestsOf
import com.setive.core.domain.workout.endDayText
import com.setive.core.domain.workout.gainsOf
import com.setive.core.domain.workout.historyOf
import com.setive.core.domain.workout.inSpan
import com.setive.core.domain.workout.lastTime
import com.setive.core.domain.workout.lateFinish
import com.setive.core.domain.workout.lateFinishText
import com.setive.core.domain.workout.pastWorkout
import com.setive.core.domain.workout.previousSets
import com.setive.core.domain.workout.routineTurns
import com.setive.core.domain.workout.startRoutine
import com.setive.core.domain.workout.timeInput
import com.setive.core.domain.workout.timeOf
import com.setive.core.domain.workout.totalsOf
import com.setive.core.domain.workout.trimmed
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 지난 운동 추가, 날짜와 시간 수정, 종료를 잊은 운동 */
class PastWorkoutTest {
    private val zone = ZoneId.systemDefault()
    private val library = builtInLibrary()
    private val bench = "e0"
    private val row = library.exercises.first { it.name == "바벨 로우" }.id
    private val squat = library.exercises.first { it.name == "바벨 스쿼트" }.id
    private val now = at("2026-12-24T21:00:30")
    private val today = LocalDate.of(2026, 12, 24)

    // 목표는 두 기록보다 나중에 고침
    private val routine = Routine(
        "r", "상체",
        listOf(goal("a", bench, "70", now), goal("b", row, "50", now), RoutineItem("c", squat, listOf(WorkoutSet("c0")))),
    )
    private val old = workout("old", "2026-12-10T19:00:15", "50")
    private val recent = workout("recent", "2026-12-20T19:00:15", "60")
    private val messages = Messages()
    private val timer = MemoryTimer { now }
    private val store = MemoryRecords(Records(listOf(routine), listOf(recent, old)), library)
    private val editor = RecordEditor(store, messages) { now }
    private val state get() = store.state.value as RecordState.Ready
    private val records get() = state.records

    private fun at(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()
    private fun goal(id: String, exercise: String, weight: String, setAt: Long) =
        RoutineItem(id, exercise, List(3) { WorkoutSet("$id$it", weight = weight, reps = "8") }, goalSetAt = setAt)

    private fun workout(id: String, start: String, weight: String) = Workout(
        id, "상체", at(start), at(start) + 3_600_000, "r",
        items = listOf(WorkoutItem("$id-i", bench, List(3) { WorkoutSet("$id-$it", weight = weight, reps = "8", done = true, doneAt = at(start) + it) })),
    )

    private fun past(day: LocalDate, routine: Routine? = this.routine, now: Long = this.now) =
        pastWorkout(day, routine, records.workouts, state.exercises, WeightUnit.Kg, now)

    private fun time(of: Workout, day: String, start: String, end: String): WorkoutTime {
        val (startHour, startMinute) = start.split(':')
        val (endHour, endMinute) = end.split(':')
        return of.timeOf(of.timeInput().copy(day = LocalDate.parse(day), startHour = startHour, startMinute = startMinute, endHour = endHour, endMinute = endMinute), now)
    }

    @Test
    fun defaultTimesDependOnTheDay() {
        past(today).let { assertEquals(now - 3_600_000 to now, it.startAt to it.endAt) }
        past(LocalDate.of(2026, 12, 15)).let { assertEquals(at("2026-12-15T18:00:00") to at("2026-12-15T19:00:00"), it.startAt to it.endAt) }
        // 자정을 막 넘겼어도 고른 날에 시작
        val midnight = at("2026-12-24T00:20:00")
        past(today, now = midnight).let { assertEquals(at("2026-12-24T00:00:00") to midnight, it.startAt to it.endAt) }
    }

    @Test
    fun valuesComeFromTheRecordBeforeThatDayThenTheGoal() {
        val draft = past(LocalDate.of(2026, 12, 15))
        assertEquals("상체" to "r", draft.name to draft.routineId)
        assertEquals(List(3) { "50" to "8" }, draft.items[0].sets.map { it.weight to it.reps })
        assertEquals(List(3) { "50" to "8" }, draft.items[1].sets.map { it.weight to it.reps })
        assertEquals(listOf("" to ""), draft.items[2].sets.map { it.weight to it.reps })
        assertTrue(draft.items.flatMap { it.sets }.all { it.done && it.doneAt == null })
        assertTrue(draft.items.none { it.newGoal })
        // 그날보다 뒤의 기록은 쓰지 않음
        assertEquals("70", past(LocalDate.of(2026, 12, 1)).items[0].sets[0].weight)
        assertEquals("60", past(today).items[0].sets[0].weight)
        past(today, null).let { assertEquals(Triple("자유 운동", null, 0), Triple(it.name, it.routineId, it.items.size)) }
    }

    @Test
    fun addedWorkoutCountsOnItsDay() = runBlocking {
        val session = WorkoutSession(store, timer, messages) { now }
        session.startFree()
        val before = records
        val draft = past(LocalDate.of(2026, 12, 15)).let { it.copy(items = listOf(it.items[0].copy(sets = it.items[0].sets.map { set -> set.copy(weight = "055.0", reps = "10") }))) }
        assertTrue(editor.saveWorkout(draft))
        assertEquals("운동을 추가했습니다", messages.current.value!!.text)
        assertEquals(listOf("recent", draft.id, "old"), records.workouts.map { it.id })
        assertEquals(before.active, records.active)
        assertEquals(before.routines, records.routines)
        assertNull(timer.timer.value)

        val added = records.workouts[1]
        val day = totalsOf(records.workouts.inSpan(Span(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 16))), state.exercises, WeightUnit.Kg)
        assertEquals(1, day.workouts.size)
        // 55kg × 10회 × 3세트
        assertEquals(1650L, day.volume)
        assertEquals(3_600_000L, day.durationMs)
        assertEquals(listOf("최고 중량", "한 세트 볼륨"), bestsOf(added, records.workouts, state.exercises).map { it.label })
        // 20일에는 55kg을 넘은 60kg만 신기록. 한 세트 볼륨은 480kg으로 550kg보다 적음
        assertEquals(listOf("최고 중량"), bestsOf(recent, records.workouts, state.exercises).map { it.label })
        assertEquals(listOf("55", "55", "55"), previousSets(recent, bench, records.workouts)!!.map { it.weight })
        assertEquals("recent", lastTime(bench, records.workouts)!!.workout.id)
        assertEquals(setOf("recent", added.id, "old"), historyOf(bench, records.workouts).map { it.first.id }.toSet())
    }

    @Test
    fun movedRecordIsReorderedAndCountedOnItsNewDay() = runBlocking {
        assertEquals(1, bestsOf(recent, records.workouts, state.exercises).count { it.label == "최고 중량" })
        val moved = time(old, "2026-12-22", "07:05", "08:00") as WorkoutTime.Valid
        assertTrue(editor.saveWorkout(old.copy(startAt = moved.startAt, endAt = moved.endAt)))
        assertEquals("기록을 수정했습니다", messages.current.value!!.text)
        assertEquals(listOf("old", "recent"), records.workouts.map { it.id })
        // 앞선 기록이 없어졌으므로 20일은 신기록이 아니고, 다음 운동은 옮긴 기록을 먼저 봄
        assertEquals(emptyList<Any>(), bestsOf(recent, records.workouts, state.exercises))
        assertEquals("50", lastTime(bench, records.workouts)!!.sets[0].weight)
        val days = listOf(10, 22).map { totalsOf(records.workouts.inSpan(Span(LocalDate.of(2026, 12, it), LocalDate.of(2026, 12, it + 1))), state.exercises, WeightUnit.Kg) }
        assertEquals(listOf(0L, 1200L), days.map { it.volume })
        assertEquals(55 * 60_000L, days[1].durationMs)
    }

    /** 목표를 60kg으로 바꾸며 끝낸 운동의 종료 시각과 중량을 고친 뒤 채우는 값 */
    @Test
    fun correctedRecordComesBeforeTheGoalSetWhenItFinished() = runBlocking {
        val end = recent.endAt!!
        fun first() = startRoutine(records.routines[0], records.workouts, state.exercises, WeightUnit.Kg, now).items[0].let { it.sets[0].weight to it.newGoal }
        store.change { it.copy(routines = listOf(routine.copy(items = listOf(goal("a", bench, "60", end), goal("b", row, "50", now))))) }
        assertEquals("60" to false, first())

        fun corrected(endAt: Long) = recent.copy(endAt = endAt, items = recent.items.map { item -> item.copy(sets = item.sets.map { it.copy(weight = "62.5") }) })
        listOf(end - 1_800_000, end + 1_800_000, end - 2_400_000).forEach { endAt ->
            assertTrue(editor.saveWorkout(corrected(endAt)))
            assertEquals("62.5" to false, first())
        }
        // 다른 때 고친 목표는 그대로
        assertEquals(listOf(end - 2_400_000, now), records.routines[0].items.map { it.goalSetAt })

        // 기록을 고친 뒤 루틴에서 바꾼 목표는 먼저 씀
        val edited = records.routines[0].let { r -> r.copy(items = r.items.map { item -> if (item.id == "a") item.copy(sets = item.sets.map { it.copy(weight = "65") }) else item }) }
        assertTrue(editor.saveRoutine(edited))
        assertEquals("65" to true, first())
        assertTrue(editor.saveWorkout(corrected(end - 3_000_000)))
        assertEquals("65" to true, first())
    }

    @Test
    fun failedSaveKeepsTheGoalTime() = runBlocking {
        store.change { it.copy(routines = listOf(routine.copy(items = listOf(goal("a", bench, "60", recent.endAt!!))))) }
        val before = records
        store.failing = true
        assertFalse(editor.saveWorkout(recent.copy(endAt = recent.endAt!! - 1_800_000)))
        assertEquals(before, records)
    }

    @Test
    fun laterAddedWorkoutComesAfterOneWithTheSameStart() = runBlocking {
        val day = LocalDate.of(2026, 12, 22)
        fun add(weight: String): Workout {
            val draft = past(day).let { it.copy(items = listOf(it.items[0].copy(sets = it.items[0].sets.map { set -> set.copy(weight = weight) }))) }
            assertTrue(runBlocking { editor.saveWorkout(draft) })
            return records.workouts.first { it.id == draft.id }
        }
        fun labels(workout: Workout) = bestsOf(workout, records.workouts, state.exercises).map { it.label }
        val heavy = add("65")
        assertEquals("65", past(day).items[0].sets[0].weight)
        Thread.sleep(2)
        val light = add("62.5")
        assertEquals(heavy.startAt, light.startAt)
        assertEquals(listOf("최고 중량", "한 세트 볼륨"), labels(heavy))
        assertEquals(emptyList<String>(), labels(light))
        assertEquals("65", previousSets(light, bench, records.workouts)!![0].weight)
        assertEquals("60", previousSets(heavy, bench, records.workouts)!![0].weight)
        assertEquals(listOf(light.id, heavy.id, "recent", "old"), records.workouts.map { it.id })
        assertEquals("62.5", lastTime(bench, records.workouts)!!.sets[0].weight)

        // 앞의 기록을 고쳐 저장하거나 지웠다 되돌려도 순서 유지
        val order = records.workouts.map { it.id }
        assertTrue(editor.saveWorkout(heavy.copy(note = "메모")))
        assertEquals(order, records.workouts.map { it.id })
        editor.deleteWorkout(light.id)
        messages.current.value!!.undo!!()
        assertEquals(order, records.workouts.map { it.id })

        // 늘어난 점도 먼저 추가한 운동과 견줌
        Thread.sleep(2)
        val more = add("64")
        assertEquals(listOf("62.5"), gainsOf(more, records.workouts, state.exercises, WeightUnit.Kg, emptyList()).filter { it.metric == Metric.TopWeight }.map { trimmed(it.before.value) })
    }

    @Test
    fun routineDoneLaterAtTheSameStartIsNotNext() = runBlocking {
        val other = routine.copy(id = "r2", name = "하체", items = listOf(goal("d", bench, "70", 0)))
        store.change { it.copy(routines = listOf(routine, other), workouts = emptyList()) }
        val day = LocalDate.of(2026, 12, 22)
        listOf(other, routine).forEach {
            assertTrue(editor.saveWorkout(past(day, it)))
            Thread.sleep(2)
        }
        assertEquals(listOf("r2", "r"), routineTurns(records.routines, records.workouts).map { it.routine.id })
    }

    @Test
    fun failedAddKeepsRecords() = runBlocking {
        val before = records
        store.failing = true
        assertFalse(editor.saveWorkout(past(today)))
        assertEquals(before, records)
        assertNull(messages.current.value)
    }

    @Test
    fun untouchedTimesKeepTheirSeconds() {
        assertEquals(WorkoutTime.Valid(recent.startAt, recent.endAt!!), recent.timeOf(recent.timeInput(), now))
        assertEquals(WorkoutTime.Valid(at("2026-12-20T19:00:15"), at("2026-12-20T20:30:00")), time(recent, "2026-12-20", "19:00", "20:30"))
        assertEquals(WorkoutTime.Valid(at("2026-12-19T19:00:15"), at("2026-12-19T20:00:15")), time(recent, "2026-12-19", "19:00", "20:00"))
        // 1분이 안 되는 운동도 그대로
        listOf(0L, 20_000L).forEach { length ->
            val short = recent.copy(endAt = recent.startAt + length)
            assertEquals(WorkoutTime.Valid(short.startAt, short.endAt!!), short.timeOf(short.timeInput(), now))
        }
    }

    @Test
    fun earlierEndMeansTheNextDay() {
        val late = time(recent, "2026-12-20", "23:30", "0:40") as WorkoutTime.Valid
        assertEquals(at("2026-12-20T23:30:00") to at("2026-12-21T00:40:00"), late.startAt to late.endAt)
        assertEquals("다음 날 ", endDayText(late.startAt, late.endAt))
        assertEquals("", endDayText(recent.startAt, recent.endAt!!))
        assertEquals("2일 뒤 ", endDayText(recent.startAt, at("2026-12-22T01:00:00")))
        assertEquals("23" to "40", recent.copy(startAt = late.startAt, endAt = late.endAt).timeInput().let { it.startHour to it.endMinute })
    }

    @Test
    fun impossibleTimesAreExplained() {
        val range = WorkoutTime.Invalid("00:00부터 23:59까지 입력할 수 있습니다")
        listOf("24:00" to "20:00", "19:60" to "20:00", ":00" to "20:00", "19:00" to "20:").forEach { (start, end) -> assertEquals(range, time(recent, "2026-12-20", start, end)) }
        assertEquals(WorkoutTime.Invalid("시작과 종료 시각이 같습니다"), time(recent, "2026-12-20", "19:30", "19:30"))
        val future = WorkoutTime.Invalid("지금보다 늦은 시각으로 저장할 수 없습니다")
        assertEquals(future, time(recent, "2026-12-24", "20:00", "21:01"))
        assertEquals(future, time(recent, "2026-12-24", "22:00", "21:00"))
        assertEquals(future, time(recent, "2026-12-25", "10:00", "11:00"))
        assertTrue(time(recent, "2026-12-24", "20:00", "21:00") is WorkoutTime.Valid)
    }

    @Test
    fun forgottenFinishOffersTheLastSetTime() {
        val doneAt = now - 3_600_000
        fun active(last: Long) = recent.copy(items = recent.items.map { item -> item.copy(sets = item.sets.mapIndexed { i, set -> set.copy(doneAt = last - i) }) })
        assertNull(active(doneAt).lateFinish(now))
        assertEquals(doneAt - 1, active(doneAt - 1).lateFinish(now))
        assertNull(Workout("x", "빈 운동", 0).lateFinish(now))
        assertEquals("마지막 세트를 19:52에 완료했습니다.", lateFinishText(at("2026-12-24T19:52:00"), now))
        assertEquals("마지막 세트를 12월 23일 수 19:00에 완료했습니다.", lateFinishText(at("2026-12-23T19:00:00"), now))
    }

    @Test
    fun finishUsesTheChosenTime() = runBlocking {
        fun start() = store.change { it.copy(active = recent.copy(id = "a", startAt = now - 7_200_000, endAt = null)) }
        val session = WorkoutSession(store, timer, messages) { now }
        start()
        assertEquals(now - 5_000_000, session.finish(endAt = now - 5_000_000)!!.endAt)
        store.change { it.copy(workouts = it.workouts.filter { w -> w.id != "a" }) }
        start()
        assertEquals(now, session.finish()!!.endAt)
        store.change { it.copy(workouts = it.workouts.filter { w -> w.id != "a" }) }
        // 휴대폰 시계가 바뀌었어도 시작보다 먼저 끝나지 않음
        start()
        val done = session.finish(endAt = 5)
        assertNotNull(done)
        assertEquals(done!!.startAt, done.endAt)
    }
}
