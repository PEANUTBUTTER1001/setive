package com.setive.app

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.os.Looper
import android.os.SystemClock
import com.setive.core.data.builtInLibrary
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.timer.SavedTimerStorage
import com.setive.core.domain.Messages
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.ready
import com.setive.core.timer.TimerAlarm
import com.setive.core.timer.TimerEngine
import com.setive.core.timer.TimerNotifier
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 운동 시간을 재는 동안의 알림과, 끝난 뒤 휴식으로 이어지는 과정을 실제 타이머로 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class TimedSetTimerTest {
    private val context = RuntimeEnvironment.getApplication()
    private val library = builtInLibrary()
    private val store = MemoryRecords(Records(), library)
    private val scopes = mutableListOf<CoroutineScope>()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private lateinit var engine: TimerEngine
    private lateinit var session: WorkoutSession

    private val sets get() = store.ready!!.records.active!!.items[0].sets
    private fun ongoing(): Notification? = shadowOf(manager).getNotification(1)
    private fun ended(): Notification? = shadowOf(manager).getNotification(2)
    private val Notification.title get() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()
    private val Notification.text get() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()
    private fun clock() = 1_800_000_000_000L + SystemClock.elapsedRealtime()

    /** 앱을 새로 켬 */
    private fun launchApp() {
        engine = TimerEngine(SavedTimerStorage(context), TimerAlarm(context), TimerNotifier(context))
        session = WorkoutSession(store, engine, Messages(), ::clock)
        scopes += CoroutineScope(Dispatchers.Main).also { it.launch { session.watchTimed() } }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun pass(sec: Number) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis((sec.toDouble() * 1000).toLong()))

    @Before
    fun start() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        launchApp()
        session.startFree()
        session.add(listOf(library.exercises.first { it.name == "플랭크" }.id), open = true)
        val item = store.ready!!.records.active!!.items[0]
        store.change { it.copy(active = it.active!!.copy(items = listOf(item.copy(sets = listOf(item.sets[0].copy(id = "s0", seconds = "40"), item.sets[0].copy(id = "s1", seconds = "40")))))) }
        pass(1)
        session.startTimed(item.id, "s0")
    }

    @After
    fun stop() = scopes.forEach { it.cancel() }

    @Test
    fun notificationFollowsPreparationAndMeasuring() {
        assertEquals("준비 · 플랭크 1세트", ongoing()!!.title)
        assertEquals(listOf("일시정지", "+15초"), ongoing()!!.actions.map { it.title.toString() })
        pass(5.2)
        assertEquals("플랭크 1세트", ongoing()!!.title)
        engine.pause()
        assertEquals("멈춤 · 플랭크 1세트", ongoing()!!.title)
        assertEquals("00:40 남음", ongoing()!!.text)
        assertEquals(listOf("재개", "+15초"), ongoing()!!.actions.map { it.title.toString() })
    }

    @Test
    fun preparationFollowsTheSetting() {
        val item = store.ready!!.records.active!!.items[0].id
        engine.updateOptions { it.copy(prepareSec = 0) }
        // 이미 시작한 세트는 그대로
        assertEquals("준비 · 플랭크 1세트", ongoing()!!.title)
        engine.end()
        pass(1)
        session.startTimed(item, "s0")
        assertEquals("플랭크 1세트", ongoing()!!.title)
        pass(40.5)
        assertEquals("40" to true, sets[0].seconds to sets[0].done)
        engine.updateOptions { it.copy(prepareSec = 12) }
        // 앱을 다시 켜도 남음
        scopes.forEach { it.cancel() }
        launchApp()
        session.startTimed(item, "s1")
        pass(11)
        assertEquals("준비 · 플랭크 2세트", ongoing()!!.title)
        pass(1.2)
        assertEquals("플랭크 2세트", ongoing()!!.title)
        pass(40)
        assertTrue(sets[1].done)
    }

    /** 다른 앱을 보고 있을 때 */
    @Test
    fun endIsNotifiedAndRestBegins() {
        pass(45.5)
        assertEquals("40" to true, sets[0].seconds to sets[0].done)
        assertEquals("운동 시간 끝", ended()!!.title)
        assertEquals("플랭크 1세트 · 40초", ended()!!.text)
        assertFalse(engine.timer.value!!.timed)
        assertNotEquals("플랭크 1세트", ongoing()!!.title)
        assertEquals("휴식 종료", ongoing()!!.actions.last().title.toString())
        // 휴식이 끝나면 새 알림으로 바뀜
        pass(90)
        assertEquals("휴식 끝", ended()!!.title)
        assertNull(ongoing())
    }

    @Test
    fun noNotificationWhileTheAppIsOpen() {
        engine.setAppVisible(true)
        pass(45.5)
        assertTrue(sets[0].done)
        assertNull(ended())
        assertFalse(engine.timer.value!!.timed)
    }

    /** 앱이 꺼진 사이에 끝났고, 알람보다 사용자가 먼저 앱을 엶 */
    @Test
    fun theSetIsDoneOnceWhenTheAppWasClosed() {
        val end = clock() + 45_000
        scopes.forEach { it.cancel() }
        val old = engine
        old.pause()
        old.resume()
        SystemClock.setCurrentTimeMillis(SystemClock.uptimeMillis() + 75_000)
        launchApp()
        engine.setAppVisible(true)
        pass(0)
        assertEquals(end, sets[0].doneAt)
        assertEquals(1, sets.count { it.done })
        assertEquals(60, engine.timer.value!!.leftSec(engine.now()))
        val saved = SavedTimerStorage(context).load(engine.now(), System.currentTimeMillis())
        assertEquals(engine.timer.value, saved)
    }

    /** 작은 창에서 남은 시간보다 많이 줄여도 끝나지 않음 */
    @Test
    fun outsideTheAppTheTimerIsNotEndedByAdjusting() {
        pass(35)
        engine.pause()
        engine.adjust(-15)
        assertEquals(10, engine.timer.value!!.shownSec(engine.now()))
        assertFalse(sets[0].done)
    }
}
