package com.setive.core.data

import com.setive.core.data.prototype.MemoryHealth
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.PrototypeData
import com.setive.core.domain.Messages
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.Health
import com.setive.core.domain.health.HealthAccess
import com.setive.core.domain.health.HealthApp
import com.setive.core.domain.health.HealthData
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.health.HealthSettings
import com.setive.core.domain.health.Speed
import com.setive.core.domain.health.WatchActivity
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.health.kilometerTimes
import com.setive.core.domain.health.paceText
import com.setive.core.domain.health.summary
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.Period
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.pastWorkout
import com.setive.core.domain.workout.plain
import com.setive.core.domain.workout.ready
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 워치 운동을 정리하고 세는 규칙이 프로토타입과 같은지, 필요한 값만 읽는지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WatchActivityTest {
    private val rules = JSONObject(File(System.getProperty("setive.rules")!!).readText())
    private val now = rules.getLong("now")
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 12, 24)
    private val exercises = Exercises(builtInLibrary().exercises)
    private fun at(day: LocalDate, hour: Int, minute: Int = 0) = day.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    private class Case(val expected: JSONObject, val records: Records, val watch: WatchActivity)

    private val cases = rules.getJSONArray("health").let { list ->
        List(list.length()) { i ->
            val o = list.getJSONObject(i)
            val records = PrototypeData.records(o.getJSONObject("records"))
            Case(o, records, WatchActivity(PrototypeData.source(o.getJSONObject("read")).data!!, records, now))
        }
    }

    private fun JSONArray.arrays() = List(length()) { getJSONArray(it) }
    private fun JSONArray.texts() = List(length()) { getString(it) }
    private fun JSONArray.textAt(i: Int) = if (isNull(i)) null else getString(i)

    @Test
    fun daysAndTheMissedWorkoutAreTheSame() = cases.forEach { case ->
        val days = case.expected.getJSONArray("days").arrays()
        assertEquals(45, days.size)
        days.forEach { row ->
            val day = PrototypeData.day(row.getString(0))
            assertEquals("$day", row.getJSONArray(1).texts(), case.watch.othersOn(day).map { it.id })
            assertEquals("$day", row.getInt(2), case.watch.marks[day] ?: 0)
            assertEquals("$day", if (row.isNull(3)) null else row.getInt(3), case.watch.stepsOn(day))
        }
        assertEquals(case.expected.getString("missed"), case.watch.missed!!.id)
    }

    @Test
    fun cardioInRecordsAndItsTimeAreTheSame() = cases.forEach { case ->
        val rows = case.expected.getJSONArray("joined").arrays()
        val fills = rows.sumOf { row ->
            val workout = case.records.workouts.first { it.id == row.getString(0) }
            assertEquals(row.getJSONArray(1).texts(), case.watch.cardioDuring(workout).map { it.id })
            val expected = row.getJSONArray(4)
            workout.items.withIndex().count { (i, item) ->
                val seconds = case.watch.fillSeconds(workout, item, exercises[item.exerciseId])
                assertEquals(if (expected.isNull(i)) null else expected.getInt(i), seconds)
                seconds != null
            }
        }
        assertTrue(fills > 0)
    }

    @Test
    fun periodTotalsAreTheSame() = cases.forEach { case ->
        case.expected.getJSONArray("moves").arrays().forEach { row ->
            val period = mapOf("day" to Period.Day, "week" to Period.Week, "month" to Period.Month).getValue(row.getString(0))
            val totals = case.watch.totals(period.span(today, row.getInt(1)))
            val o = row.getJSONObject(2)
            val name = "$period ${row.getInt(1)}"
            assertEquals(name, if (o.isNull("avg")) null else o.getInt("avg"), totals.steps)
            assertEquals(name, listOf(o.getInt("hit"), o.getInt("n")), listOf(totals.goalDays, totals.cardioCount))
            assertEquals(name, listOf(o.getLong("ms"), o.getLong("lift")), listOf(totals.cardioMs, totals.liftMs))
        }
    }

    @Test
    fun cardioBestsAreTheSame() = cases.forEach { case ->
        case.expected.getJSONArray("cardio").arrays().zip(Activity.entries).forEach { (row, type) ->
            val bests = case.watch.bests(type)
            assertEquals(type.label, row.getJSONArray(1).texts(), bests.workouts.map { it.id })
            assertEquals(type.label, (2..4).map { row.textAt(it) }, listOf(bests.farthest, bests.longest, bests.fastest).map { it?.id })
            val oxygen = row.getJSONArray(5)
            assertEquals(type.label, List(oxygen.length()) { oxygen.getJSONObject(it).getDouble("v") }, bests.oxygen.map { it.oxygen })
        }
        assertEquals(listOf(Activity.Run, Activity.Treadmill, Activity.Bike, Activity.Swim), case.watch.cardioTypes)
    }

    private fun workout(id: String, type: Activity, startAt: Long, minutes: Int, meters: Double? = null, app: String = "앱") =
        WatchWorkout(id, type, startAt, startAt + minutes * 60_000L, app, meters)

    /** 등산·일립티컬·로잉·계단 오르기는 유산소, 걷기와 기타 운동은 아님 */
    @Test
    fun otherWorkoutsAreNotCountedAsCardio() {
        val types = listOf(Activity.Hike, Activity.Elliptical, Activity.Row, Activity.Stairs, Activity.Walk, Activity.Other)
        val watch = WatchActivity(HealthData(workouts = types.mapIndexed { i, type -> workout("$i", type, at(today, 6 + i), 30) }), Records(), now)
        val totals = watch.totals(Period.Day.span(today, 0))
        assertEquals(4 to 120 * 60_000L, totals.cardioCount to totals.cardioMs)
        assertEquals(types.take(4), watch.cardioTypes)
        assertEquals(5, watch.marks[today])
    }

    @Test
    fun halfOfTheShorterOneMakesThemTheSame() {
        val start = at(today, 9)
        fun kept(minutesLater: Int) = WatchActivity(
            HealthData(workouts = listOf(workout("a", Activity.Run, start, 40), workout("b", Activity.Run, start + minutesLater * 60_000L, 40, 5000.0))), Records(), now,
        ).workouts.map { it.id }
        assertEquals(listOf("b"), kept(20))
        assertEquals(listOf("a", "b"), kept(21))
        // 진행 중인 운동과 겹치면 다른 운동으로 보지 않음
        val active = Records(active = Workout("w", "", at(today, 20)))
        assertTrue(WatchActivity(HealthData(workouts = listOf(workout("a", Activity.Lift, at(today, 20, 10), 40))), active, now).others.isEmpty())
    }

    /** 앞 기간의 처음부터 자료가 있어야 견줌. 진행 중인 기간은 같은 만큼 지난 때까지 */
    @Test
    fun periodsAreComparedOnlyWithWholeData() {
        val steps = (0L..20L).associate { today.minusDays(it) to 1000 * (it.toInt() + 1) }
        val run = workout("a", Activity.Run, at(today.minusDays(7), 7), 30)
        val late = workout("b", Activity.Run, at(today.minusDays(6), 7), 30)
        val watch = WatchActivity(HealthData(steps, listOf(run, late)), Records(), now)
        // 일요일부터 수요일까지와 지난주의 같은 요일
        assertEquals((9 + 10 + 11 + 12) * 1000 / 4, watch.before(Period.Week, 0).steps)
        assertEquals(30 * 60_000L, watch.before(Period.Week, 0).cardioMs)
        assertEquals(2000, watch.totals(Period.Day.span(today, 1)).steps)
        assertNull(watch.before(Period.Day, 0).steps)
        assertEquals(3000, watch.before(Period.Day, 1).steps)
        assertNull(watch.before(Period.Week, 2).cardioMs)
        assertNull(watch.before(Period.Month, 0).steps)
    }

    @Test
    fun kilometersAreSplitOnlyWhenTheSpeedAddsUp() {
        val start = at(today, 7)
        // 처음 1km는 초속 2.5m, 그 뒤는 초속 4m
        val speeds = (0 until 1000).map { Speed(start + it * 1000L, if (it < 400) 2.5 else 4.0) }
        val end = start + 1_000_000L
        assertEquals(listOf(400, 250, 250), kilometerTimes(speeds, start, end, 3400.0))
        assertEquals(listOf(400, 250, 250), kilometerTimes(speeds, start, end, null))
        assertTrue(kilometerTimes(speeds, start, end, 5000.0).isEmpty())
        assertTrue(kilometerTimes(emptyList(), start, end, 3400.0).isEmpty())
        // 거리가 딱 떨어지면 마지막 1km도 셈
        val even = (0L until 360L).map { Speed(start + it * 5000, if (it < 180) 2.6 else 2.95) }
        assertEquals(5, kilometerTimes(even, start, start + 1_800_000L, 5000.0).size)
        // 1분에 한 번만 잰 속도로는 거리를 알 수 없음
        assertTrue(kilometerTimes(speeds.filterIndexed { i, _ -> i % 60 == 0 }, start, end, 3400.0).isEmpty())
        // 멈춘 동안은 그때의 1km에 들어감
        val paused = speeds.map { if (it.at < start + 500_000L) it else it.copy(at = it.at + 120_000L) }
        assertEquals(listOf(400, 371, 250), kilometerTimes(paused, start, end + 120_000L, 3400.0))
    }

    @Test
    fun missingValuesAreLeftOut() {
        val run = workout("a", Activity.Run, at(today, 7), 30, 5000.0)
        assertEquals("30분 · 5.0km", run.summary().plain())
        assertEquals("6분 0초", run.paceText)
        assertEquals("30분", run.copy(meters = null).summary().plain())
        assertNull(run.copy(meters = null).paceText)
        assertNull(run.copy(type = Activity.Bike).paceText)
    }

    // 읽기

    private val source = MemoryHealth(HealthAccess(HealthApp.Ready, HealthItem.entries.toSet()))
    private val store = MemoryRecords(Records(health = HealthSettings(on = true)), builtInLibrary())
    private val health = Health(source, store, Messages(), { now }, CoroutineScope(Dispatchers.Unconfined))
    private val shown get() = health.state.value.data.workouts.associateBy { it.id }

    @Test
    fun onlyWorkoutsOnScreenAreReadInDetail() {
        val old = workout("old", Activity.Run, at(today.minusDays(3), 7), 30, 5000.0).copy(heartRate = 150, splits = listOf(360, 355))
        val new = workout("new", Activity.Run, at(today, 7), 30, 4000.0)
        val double = listOf(workout("x", Activity.Bike, at(today, 9), 60), workout("y", Activity.Bike, at(today, 9, 5), 60, 20000.0))
        source.data = HealthData(workouts = listOf(old, new) + double)
        health.refresh()
        // 어느 앱의 기록을 쓸지 정하려고 겹친 운동은 먼저 읽음
        assertEquals(setOf("x", "y"), source.detailed.toSet())
        assertNull(shown.getValue("old").meters)
        health.need(listOf(old, new))
        assertEquals(5000.0 to 150, shown.getValue("old").run { meters to heartRate })
        assertTrue(shown.getValue("old").splits.isEmpty())
        health.needSplits("old")
        assertEquals(listOf(360, 355), shown.getValue("old").splits)

        // 다시 열면 끝난 지 하루가 지나지 않은 운동만 새로 읽고, 그동안 앞의 값을 보여 줌
        source.detailed.clear()
        health.refresh()
        assertEquals(setOf("new", "x", "y"), source.detailed.toSet())
        assertEquals(old, shown.getValue("old"))
    }

    @Test
    fun failedDetailsKeepTheDuration() {
        val run = workout("a", Activity.Run, at(today, 7), 30, 5000.0)
        source.data = HealthData(workouts = listOf(run))
        source.detailsFail = true
        health.refresh()
        health.need(listOf(run))
        assertEquals("30분", shown.getValue("a").summary().plain())
        source.detailsFail = false
        health.refresh()
        assertEquals("30분 · 5.0km", shown.getValue("a").summary().plain())
        // 다음에 읽지 못하면 앞의 값을 그대로 둠
        source.detailsFail = true
        health.refresh()
        assertEquals("30분 · 5.0km", shown.getValue("a").summary().plain())
    }

    // 기록과 안내

    @Test
    fun missedWorkoutIsNotAnnouncedAgain() {
        val lift = workout("a", Activity.Lift, at(today.minusDays(3), 18), 48)
        val data = HealthData(workouts = listOf(lift, workout("b", Activity.Lift, at(today.minusDays(8), 18), 48)))
        fun missed() = WatchActivity(data, store.ready!!.records, now).missed?.id
        assertEquals("a", missed())
        health.skip(lift.startAt)
        assertNull(missed())

        store.change { it.copy(health = HealthSettings(on = true)) }
        val added = pastWorkout(today.minusDays(3), null, emptyList(), exercises, WeightUnit.Kg, now, times = lift.startAt to lift.endAt)
        assertEquals(lift.startAt to lift.endAt, added.startAt to added.endAt)
        store.change { it.copy(workouts = listOf(added)) }
        assertNull(missed())
        val messages = Messages()
        RecordEditor(store, messages) { now }.deleteWorkout(added.id, setOf(lift.startAt))
        assertNull(missed())
        messages.undo()
        assertEquals(emptySet<Long>() to 1, store.ready!!.records.run { health.skipped to workouts.size })
        store.change { it.copy(workouts = emptyList(), health = it.health.copy(remindMissed = false)) }
        assertNull(missed())
    }
}
