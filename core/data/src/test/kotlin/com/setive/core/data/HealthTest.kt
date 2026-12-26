package com.setive.core.data

import androidx.health.connect.client.records.ExerciseSessionRecord
import com.setive.core.data.prototype.MemoryHealth
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.domain.Messages
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.Health
import com.setive.core.domain.health.HealthAccess
import com.setive.core.domain.health.HealthApp
import com.setive.core.domain.health.HealthData
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.health.HealthSettings
import com.setive.core.domain.health.LastData
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.ready
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 건강 데이터를 켜고 끄는 흐름과, 읽지 못했을 때의 동작 */
class HealthTest {
    private val zone = ZoneId.of("Asia/Seoul")
    private val today = LocalDate.of(2026, 12, 24)
    private fun start(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
    private val now = start(today) + 21 * 3_600_000L
    private val month = start(today.minusDays(30))

    private val source = MemoryHealth(HealthAccess(HealthApp.Ready))
    private val store = MemoryRecords(Records(), builtInLibrary())
    private val messages = Messages()
    private val health = Health(source, store, messages, { now }, CoroutineScope(Dispatchers.Unconfined)) { zone }
    private val settings get() = store.ready!!.records.health
    private val shown get() = health.state.value.shown(settings)
    private val steps = HealthData(steps = mapOf(today to 5000), synced = LastData(now - 1, "앱"))

    private fun allow(vararg items: HealthItem, history: Boolean = false) {
        source.access = HealthAccess(HealthApp.Ready, items.toSet(), history)
    }

    @Test
    fun allowedItemsAreReadFromThirtyDaysBefore() {
        health.refresh()
        assertNull(source.asked)
        source.data = steps
        allow(HealthItem.Steps)
        health.answered()
        assertEquals(HealthSettings(on = true, since = month), settings)
        assertEquals(month to setOf(HealthItem.Steps), source.asked)
        assertEquals(steps, shown)
        assertEquals("걸음수와 워치 운동을 표시합니다", messages.current.value!!.text)
        health.answeredHistory()
        assertEquals("이전 기록은 설정의 건강 데이터에서 ‘읽을 정보’를 눌러 허용할 수 있습니다", messages.current.value!!.text)
        allow(HealthItem.Steps, history = true)
        health.answeredHistory()
        assertEquals(start(today.minusYears(3)), source.asked!!.first)
        assertEquals("이전 기록도 표시합니다", messages.current.value!!.text)
    }

    @Test
    fun connectingWithoutDataSaysSo() {
        allow(HealthItem.Steps)
        health.answered()
        assertEquals("연결했습니다. 데이터가 들어오면 표시합니다", messages.current.value!!.text)
        assertNull(shown.last)
    }

    /** 휴대폰은 두 번 거절하면 권한 창을 다시 열지 않음 */
    @Test
    fun denialsAreCountedAndGrantingInThePhoneSettingsConnects() {
        health.answered()
        health.answered()
        assertEquals(HealthSettings(denied = 2), settings)
        allow(HealthItem.Steps)
        health.refresh()
        assertEquals(HealthSettings(on = true, since = month), settings)
    }

    @Test
    fun turningOffInTheAppHidesDataUntilTurnedOn() {
        source.data = steps
        allow(HealthItem.Steps)
        health.answered()
        health.turnOff()
        assertEquals(HealthData(), shown)
        health.refresh()
        assertFalse(settings.on)
        assertEquals(HealthData(), health.state.value.data)
        health.turnOn()
        assertEquals(steps, shown)
    }

    @Test
    fun revokedPermissionDisconnects() {
        source.data = steps
        allow(HealthItem.Steps)
        health.answered()
        store.change { it.copy(health = it.health.copy(stepGoal = 8000)) }
        allow()
        health.refresh()
        assertEquals(HealthSettings(stepGoal = 8000), settings)
        assertEquals(HealthData(), shown)
    }

    /** 자료가 없는 날은 0걸음, 읽지 못했거나 허용하지 않았으면 표시하지 않음 */
    @Test
    fun missingStepsAreZeroOnlyAfterReading() {
        fun steps() = health.state.value.stepsOrZero(today, settings)
        assertNull(steps())
        allow(HealthItem.Steps)
        source.data = null
        health.answered()
        assertNull(steps())
        source.data = HealthData()
        health.refresh()
        assertEquals(0, steps())
        source.data = this.steps
        health.refresh()
        assertEquals(5000, steps())
        source.data = null
        health.refresh()
        assertEquals(5000, steps())
        health.turnOff()
        assertNull(steps())
        allow(HealthItem.Exercise)
        source.data = HealthData()
        health.turnOn()
        assertNull(steps())
    }

    /** 권한을 거둔 뒤 읽지 못해도 거둔 정보를 계속 보여 주지 않음 */
    @Test
    fun withdrawnItemsAreHiddenEvenWhenTheReadFails() {
        source.data = steps
        allow(HealthItem.Steps, HealthItem.Exercise)
        health.answered()
        source.data = null
        allow(HealthItem.Steps, HealthItem.Exercise, HealthItem.HeartRate)
        health.refresh()
        assertEquals(steps, shown)
        allow(HealthItem.Exercise)
        health.refresh()
        assertEquals(HealthData(), shown)
    }

    /** 이어서 한 두 운동의 최대산소섭취량이 섞이지 않음 */
    @Test
    fun oxygenBelongsToTheWorkoutJustBefore() {
        val minute = 60_000L
        val runs = listOf(0L..30 * minute, 40 * minute..70 * minute)
        assertEquals(listOf(0, 0, 1, 1, null), listOf(30, 35, 40, 130, 131).map { measuredIn(it * minute, runs) })
        assertNull(measuredIn(-1, runs))
    }

    /** 읽지 못해도 기록은 그대로이고 앞서 읽은 자료를 계속 보여 줌 */
    @Test
    fun failedReadsKeepWhatWasShown() {
        source.data = steps
        allow(HealthItem.Steps)
        health.answered()
        val records = store.ready!!.records
        source.data = null
        health.refresh()
        assertEquals(steps, shown)
        source.access = null
        health.refresh()
        assertEquals(steps, shown)
        assertEquals(records, store.ready!!.records)
        // Health Connect를 지우면 스위치는 그대로 두고 자료만 감춤
        source.access = HealthAccess(HealthApp.Missing)
        health.refresh()
        assertTrue(settings.on)
        assertEquals(HealthData(), shown)
    }

    @Test
    fun exerciseTypesAreGrouped() {
        assertEquals(Activity.Lift, activity(ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING))
        assertEquals(Activity.Treadmill, activity(ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL))
        assertEquals(Activity.Row, activity(ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE))
        assertEquals(Activity.Stairs, activity(ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE))
        assertEquals(Activity.Other, activity(ExerciseSessionRecord.EXERCISE_TYPE_YOGA))
        assertEquals(10, HealthItem.entries.map { it.permission }.toSet().size)
    }
}
