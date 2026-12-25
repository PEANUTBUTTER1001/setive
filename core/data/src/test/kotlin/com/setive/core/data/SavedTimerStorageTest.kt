package com.setive.core.data

import android.content.Context
import com.setive.core.data.timer.SavedTimerStorage
import com.setive.core.domain.timer.RestLabel
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.timer.TimerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SavedTimerStorageTest {
    private val context = RuntimeEnvironment.getApplication()
    private val storage = SavedTimerStorage(context)

    @Test
    fun restIsRestoredWithItsLabel() {
        val rest = RestLabel("item", "set", "바벨 벤치프레스 2/4", "바벨 벤치프레스 3세트 차례")
        val timer = RestTimer.start(7, 90, 1_000, rest)
        storage.save(timer, 1_000, 50_000)
        assertEquals(timer, SavedTimerStorage(context).load(5_000, 54_000))
        // 세트와 관계없이 켠 휴식
        val manual = timer.copy(rest = rest.copy(itemId = null, setId = null))
        storage.save(manual, 1_000, 50_000)
        assertEquals(manual, storage.load(5_000, 54_000))
        // 이어서 따로 켠 타이머에는 앞 휴식의 이름이 남지 않음
        storage.save(RestTimer.start(8, 60, 5_000), 5_000, 54_000)
        assertNull(storage.load(6_000, 55_000)!!.rest)
        storage.save(null, 6_000, 55_000)
        assertNull(storage.load(6_000, 55_000))
    }

    @Test
    fun timedSetIsRestored() {
        val timer = RestTimer.start(9, 40, 1_000, RestLabel("item", "set", "플랭크 1세트", ""), timed = true)
        storage.save(timer, 1_000, 50_000)
        assertEquals(timer, storage.load(5_000, 54_000))
        // 완료하기 전에 앱이 꺼져도 끝난 시각이 남음
        storage.save(timer.over(), 60_000, 109_000)
        assertEquals(46_000, storage.load(70_000, 119_000)!!.endAt)
        storage.save(RestTimer.start(10, 90, 5_000), 5_000, 54_000)
        assertEquals(false, storage.load(6_000, 55_000)!!.timed)
    }

    @Test
    fun prepareTimeIsKept() {
        assertEquals(5, storage.loadOptions().prepareSec)
        storage.saveOptions(TimerOptions(prepareSec = 0))
        assertEquals(0, SavedTimerStorage(context).loadOptions().prepareSec)
        val timer = RestTimer.start(9, 40, 1_000, RestLabel("item", "set", "플랭크 1세트", ""), timed = true, prepareSec = 12)
        storage.save(timer, 1_000, 50_000)
        assertEquals(timer, SavedTimerStorage(context).load(5_000, 54_000))
    }

    /** 세트 휴식이 생기기 전 앱이 저장한 값 */
    @Test
    fun timerSavedByTheEarlierAppIsReadAsASeparateTimer() {
        val boot = android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.BOOT_COUNT, 0)
        context.getSharedPreferences("timer", Context.MODE_PRIVATE).edit()
            .putLong("id", 3).putInt("initial", 120).putInt("span", 135).putString("status", "Paused")
            .putLong("endAt", 9_000).putLong("left", 42_000).putBoolean("noteOff", true).putBoolean("windowOff", true)
            .putInt("boot", boot).putLong("wallEndAt", 99_000)
            .putBoolean("autoWindow", true).putBoolean("windowHintSeen", true).putBoolean("notificationAsked", true)
            .commit()
        assertEquals(
            RestTimer(3, 120, 135, TimerStatus.Paused, 9_000, 42_000, notificationDismissed = true, windowDismissed = true),
            storage.load(1_000, 57_000),
        )
        assertEquals(TimerOptions(autoWindow = true, windowHintSeen = true, notificationAsked = true), storage.loadOptions())
    }
}
