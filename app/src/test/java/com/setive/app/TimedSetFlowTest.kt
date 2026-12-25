package com.setive.app

import android.app.Application
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import com.setive.core.data.builtInLibrary
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.domain.Messages
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.ready
import com.setive.feature.workout.Start
import com.setive.feature.workout.WorkoutSheet
import com.setive.feature.workout.WorkoutViewModel
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 운동 시간을 재는 동안 화면이 묻는 것과 보여 주는 것 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class TimedSetFlowTest {
    private var now = 1_800_000_000_000L
    private val clock = object : Clock() {
        override fun instant(): Instant = Instant.ofEpochMilli(now)
        override fun getZone(): ZoneId = ZoneId.of("Asia/Seoul")
        override fun withZone(zone: ZoneId) = this
    }
    private val library = builtInLibrary()
    private val timer = MemoryTimer { now }
    private val messages = Messages()
    private val store = MemoryRecords(Records(), library)
    private val session = WorkoutSession(store, timer, messages, clock::millis)
    private val app = CoroutineScope(Dispatchers.Main)

    private val items get() = store.ready!!.records.active!!.items
    private val sheet get() = viewModel.sheet.value
    private lateinit var viewModel: WorkoutViewModel

    private fun open(saved: SavedStateHandle = SavedStateHandle()) = WorkoutViewModel(store, timer, messages, session, clock, saved).also { idle() }
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun pass(sec: Int) {
        now += sec * 1000L
        timer.expire()
        idle()
    }

    private fun request(item: Int, set: Int = 0) {
        now += 1000
        viewModel.request(Start.Timed(items[item].id, items[item].sets[set].id))
        idle()
    }

    @Before
    fun start() {
        app.launch { session.watchTimed() }
        session.startFree()
        session.add(listOf("플랭크", "사이드 플랭크").map { name -> library.exercises.first { it.name == name }.id }, open = true)
        store.change { all ->
            all.copy(active = all.active!!.copy(items = all.active!!.items.mapIndexed { i, item -> item.copy(sets = List(if (i == 0) 1 else 2) { item.sets[0].copy(id = "$i-$it", seconds = "40") }) }))
        }
        viewModel = open()
    }

    @After
    fun stop() = app.cancel()

    @Test
    fun finishSheetIsAskedAgainWhenTheSetEnds() {
        request(0)
        viewModel.requestFinish()
        assertEquals(WorkoutSheet.FinishEmpty, sheet)
        pass(45)
        assertEquals(1, (sheet as WorkoutSheet.Finish).done)
        request(1)
        viewModel.requestFinish()
        pass(45)
        assertEquals(2, (sheet as WorkoutSheet.Finish).done)
    }

    @Test
    fun theNextExerciseStaysOpenAfterReturning() {
        val old = SavedStateHandle(mapOf("open_item" to items[0].id))
        request(0)
        pass(45)
        assertEquals(items[1].id, session.openItem.value)
        open(old)
        assertEquals(items[1].id, session.openItem.value)
    }

    @Test
    fun undoingAnotherDeletionDoesNotBringBackAStoppedTimer() {
        request(0)
        session.removeSet(items[1].id, "1-1")
        now += 1000
        session.stopByButton()
        assertNull(timer.timer.value)
        messages.undo()
        assertNull(timer.timer.value)
        assertEquals(2, items[1].sets.size)
        assertFalse(items[0].sets[0].done)
    }

    @Test
    fun otherTimersAreAskedFirst() {
        viewModel.request(Start.Timer(180))
        request(0)
        val asked = sheet as WorkoutSheet.StartTimed
        assertFalse(asked.timed)
        assertFalse(timer.timer.value!!.timed)
        viewModel.replaceTimer(asked.start)
        assertTrue(timer.timer.value!!.timed)
        // 재는 중에는 다른 세트, 휴식, 새 타이머가 먼저 끝내지 않음
        request(1)
        assertTrue((sheet as WorkoutSheet.StartTimed).timed)
        viewModel.sheet.value = null
        viewModel.request(Start.Rest)
        assertEquals("재고 있는 세트를 먼저 끝내야 합니다", messages.current.value!!.text)
        viewModel.request(Start.Timer(60))
        assertEquals(WorkoutSheet.NewTimer(60, timed = true), sheet)
        assertEquals("0-0", timer.timer.value!!.rest!!.setId)
    }

    @Test
    fun setRestEndsWithoutAsking() {
        request(0)
        pass(45)
        assertFalse(timer.timer.value!!.timed)
        request(1)
        assertNull(sheet)
        assertEquals("1-0", timer.timer.value!!.rest!!.setId)
    }
}
