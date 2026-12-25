package com.setive.core.data

import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.domain.Messages
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.workout.CheckResult
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.SetField
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.changeSettings
import com.setive.core.domain.workout.ready
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** 시간으로 기록하는 세트를 재고 완료하는 규칙 */
class TimedSetTest {
    private var clock = 1_800_000_000_000L
    private val library = builtInLibrary()
    private val timer = MemoryTimer { clock }
    private val messages = Messages()
    private val plank = library.exercises.first { it.name == "플랭크" }.id
    private val store = MemoryRecords(Records(), library)
    private val session = WorkoutSession(store, timer, messages) { clock }
    private val app = CoroutineScope(Dispatchers.Unconfined)

    private val active get() = store.ready!!.records.active!!
    private val item get() = active.items[0]
    private val sets get() = item.sets
    private val now get() = timer.timer.value

    @Before
    fun planks() {
        app.launch { session.watchTimed() }
        begin(session, store)
    }

    @After
    fun stop() = app.cancel()

    /** 플랭크 40초 두 세트 */
    private fun begin(session: WorkoutSession, store: RecordStore, seconds: String = "40") {
        session.startFree()
        session.add(listOf(plank), open = true)
        store.change { all ->
            val it = all.active!!.items[0]
            all.copy(active = all.active!!.copy(items = listOf(it.copy(sets = listOf(it.sets[0].copy(id = "s0", seconds = seconds), it.sets[0].copy(id = "s1", seconds = "40"))))))
        }
    }

    private fun pass(sec: Number) {
        clock += (sec.toDouble() * 1000).toLong()
        timer.expire()
    }

    private fun start(set: Int = 0) {
        clock += 1000
        session.startTimed(item.id, sets[set].id)
    }

    /** 첫 세트의 완료를 취소 */
    private fun undo() {
        clock += 1000
        assertEquals(CheckResult.Undone, session.check(item.id, "s0"))
    }

    @Test
    fun startsAfterFiveSecondsOfPreparation() {
        start()
        assertTrue(now!!.timed)
        assertTrue(now!!.isPreparing(clock))
        assertEquals(5, now!!.shownSec(clock))
        assertEquals("플랭크 1세트", now!!.rest!!.title)
        pass(5)
        assertFalse(now!!.isPreparing(clock))
        assertEquals(40, now!!.shownSec(clock))
    }

    @Test
    fun valuesThatCannotBeTimedAreRefused() {
        for ((text, message) in listOf("" to "시간은 1초 이상이어야 합니다", "0" to "시간은 1초 이상이어야 합니다", "3601" to "60분까지 잴 수 있습니다")) {
            session.type(item.id, "s0", SetField.Seconds, text)
            assertFalse(text, session.canTime(item.id, "s0"))
            assertEquals(text, message, session.errors.value["s0"]!!.message)
            start()
            assertNull(text, now)
        }
        session.type(item.id, "s0", SetField.Seconds, "3600")
        assertTrue(session.canTime(item.id, "s0"))
        // 지금 할 세트만 잼
        assertFalse(session.canTime(item.id, "s1"))
        assertTrue(session.errors.value.isEmpty())
    }

    @Test
    fun aFullSetIsDoneByItselfAndRestBegins() {
        start()
        pass(45)
        assertTrue(sets[0].done)
        assertEquals("40", sets[0].seconds)
        assertEquals(clock, sets[0].doneAt)
        assertFalse(now!!.timed)
        assertEquals("s0", now!!.rest!!.setId)
        assertEquals(90, now!!.leftSec(clock))
        // 완료는 한 번만
        val id = now!!.id
        pass(1)
        assertEquals(id, now!!.id)
        assertEquals(1, sets.count { it.done })
    }

    @Test
    fun stoppingEarlyRecordsTheMeasuredTimeAndCanBeUndone() {
        start()
        pass(5 + 25.9)
        session.stopByButton()
        assertEquals("25" to true, sets[0].seconds to sets[0].done)
        assertEquals("s0", now!!.rest!!.setId)
        assertNotNull(messages.current.value!!.undo)
        messages.undo()
        assertEquals("40" to false, sets[0].seconds to sets[0].done)
        assertNull(sets[0].doneAt)
        assertNull(now)
    }

    @Test
    fun theCheckButtonAlsoStops() {
        start()
        pass(5 + 25)
        assertEquals(CheckResult.Done, session.check(item.id, "s0"))
        assertEquals("25" to true, sets[0].seconds to sets[0].done)
    }

    @Test
    fun stoppingBeforeOneSecondLeavesNoRecord() {
        for (sec in listOf(3.0, 5.9)) {
            start()
            pass(sec)
            session.stopByButton()
            assertNull("$sec", now)
            assertEquals("$sec", "40" to false, sets[0].seconds to sets[0].done)
        }
    }

    @Test
    fun aSecondTapRightAfterTheStartIsIgnored() {
        start()
        pass(0.5)
        session.stopByButton()
        assertTrue(now!!.timed)
    }

    @Test
    fun adjustedAndPausedTimeIsCounted() {
        start()
        pass(10)
        session.adjustTimer(15)
        assertEquals(50, now!!.shownSec(clock))
        timer.pause()
        pass(100)
        assertEquals(50, now!!.shownSec(clock))
        timer.resume()
        pass(50)
        assertEquals("55" to true, sets[0].seconds to sets[0].done)
    }

    @Test
    fun removingMoreThanIsLeftStopsAtTheMeasuredTime() {
        start()
        pass(5 + 30)
        session.adjustTimer(-15)
        assertEquals("30" to true, sets[0].seconds to sets[0].done)
        assertFalse(now!!.timed)
    }

    @Test
    fun theGoalCannotBeRemovedWhilePreparing() {
        session.type(item.id, "s0", SetField.Seconds, "20")
        start()
        session.adjustTimer(-15)
        assertEquals(5, now!!.spanSec)
        session.adjustTimer(-15)
        assertEquals(5, now!!.spanSec)
        assertEquals(5, now!!.shownSec(clock))
        pass(10)
        assertEquals("5" to true, sets[0].seconds to sets[0].done)
    }

    @Test
    fun aLateAlarmCountsFromTheTimeItShouldHaveEnded() {
        start()
        val end = clock + 45_000
        pass(45 + 30)
        assertEquals(end, sets[0].doneAt)
        assertEquals(60, now!!.leftSec(clock))
    }

    @Test
    fun aVeryLateAlarmLeavesNoRest() {
        start()
        val end = clock + 45_000
        pass(45 + 200)
        assertEquals(end, sets[0].doneAt)
        assertNull(now)
    }

    @Test
    fun existingRulesDecideTheRest() {
        // 다음이 드롭 세트면 쉬지 않음
        session.setKind(item.id, "s1", SetKind.Drop)
        start()
        pass(45)
        assertTrue(sets[0].done)
        assertNull(now)
        // 자동 휴식을 끔
        undo()
        store.changeSettings { it.copy(autoRest = false) }
        session.setKind(item.id, "s1", SetKind.Main)
        start()
        assertTrue(now!!.timed)
        pass(45)
        assertTrue(sets[0].done)
        assertNull(now)
    }

    @Test
    fun startingEndsTheRestOfTheLastSet() {
        start()
        pass(45)
        pass(20)
        start(1)
        assertTrue(now!!.timed)
        assertEquals("s1", now!!.rest!!.setId)
        assertEquals("플랭크 2세트", now!!.rest!!.title)
    }

    @Test
    fun theValueIsLockedWhileTiming() {
        start()
        session.type(item.id, "s0", SetField.Seconds, "10")
        session.step(item.id, "s0", SetField.Seconds, up = true)
        assertEquals("40", sets[0].seconds)
    }

    @Test
    fun anotherSetDoneMeanwhileDoesNotEndTheTimer() {
        session.add(listOf("e0"))
        val other = active.items[1]
        session.type(other.id, other.sets[0].id, SetField.Weight, "60")
        session.type(other.id, other.sets[0].id, SetField.Reps, "8")
        start()
        pass(10)
        assertEquals(CheckResult.Done, session.check(other.id, other.sets[0].id))
        assertTrue(now!!.timed)
        assertEquals("s0", now!!.rest!!.setId)
        pass(35)
        assertTrue(sets[0].done)
    }

    @Test
    fun deletingTheSetEndsTheTimerAndUndoBringsItBack() {
        for (delete in listOf({ session.removeSet(item.id, "s0") }, { session.removeItem(item.id) })) {
            start()
            pass(10)
            delete()
            assertNull(now)
            pass(5)
            messages.undo()
            assertEquals(30, now!!.shownSec(clock))
            assertFalse(sets[0].done)
            session.adjustTimer(-15)
            pass(15)
            assertTrue(sets[0].done)
            undo()
            session.type(item.id, "s0", SetField.Seconds, "40")
        }
    }

    @Test
    fun undoingADeletionAfterTheEndCompletesTheSet() {
        start()
        val end = clock + 45_000
        pass(10)
        session.removeSet(item.id, "s0")
        pass(40)
        messages.undo()
        timer.expire()
        assertEquals("40" to true, sets[0].seconds to sets[0].done)
        assertEquals(end, sets[0].doneAt)
    }

    @Test
    fun endingTheWorkoutEndsTheTimer() {
        start()
        pass(10)
        session.discard(undo = false)
        assertNull(now)
        begin(session, store)
        start()
        pass(45)
        start(1)
        pass(10)
        assertEquals(1, runBlocking { session.finish() }!!.items[0].sets.size)
        assertNull(now)
    }

    /** 앱이 꺼진 사이에 끝났으면 기록을 읽은 뒤에 완료 */
    @Test
    fun theSetIsDoneOnceRecordsAreRead() {
        start()
        clock += 60_000
        val saved = store.ready!!.records
        val measured = now!!.over()
        app.cancel()
        val reading = MemoryRecords(Records(), library, LoadProblem.Unavailable)
        val again = WorkoutSession(reading, timer, messages) { clock }
        timer.timer.value = measured
        val scope = CoroutineScope(Dispatchers.Unconfined)
        scope.launch { again.watchTimed() }
        // 기록 파일을 열지 못한 동안에는 기다림
        assertTrue(now!!.awaitsFinish)
        reading.change { saved }
        assertTrue(reading.ready!!.records.active!!.items[0].sets[0].done)
        assertEquals(75, now!!.leftSec(clock))
        runBlocking { again.settleTimed() }
        // 완료를 저장한 뒤 타이머를 저장하지 못하고 꺼졌어도 다시 완료하지 않음
        val doneAt = reading.ready!!.records.active!!.items[0].sets[0].doneAt
        timer.timer.value = measured
        assertNull(now)
        assertEquals(doneAt, reading.ready!!.records.active!!.items[0].sets[0].doneAt)
        scope.cancel()
    }

    @Test
    fun aBestTimeIsAnnouncedWithUndo() {
        start()
        pass(45)
        runBlocking { session.finish() }
        clock += 86_400_000
        begin(session, store, "90")
        start()
        pass(5 + 60)
        session.stopByButton()
        val message = messages.current.value!!
        assertTrue(message.isBest)
        assertNotNull(message.undo)
        assertEquals(TimerStatus.Running, now!!.status)
    }
}
