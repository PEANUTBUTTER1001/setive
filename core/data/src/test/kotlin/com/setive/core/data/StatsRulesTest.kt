package com.setive.core.data

import com.setive.core.data.prototype.PrototypeData
import com.setive.core.data.prototype.PrototypeData.objects
import com.setive.core.data.prototype.PrototypeData.strings
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.Metric
import com.setive.core.domain.workout.Period
import com.setive.core.domain.workout.PeriodTotals
import com.setive.core.domain.workout.StatMetric
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.historyOf
import com.setive.core.domain.workout.inSpan
import com.setive.core.domain.workout.previousTotals
import com.setive.core.domain.workout.text
import com.setive.core.domain.workout.topRecords
import com.setive.core.domain.workout.totalsOf
import com.setive.core.domain.workout.trendMetrics
import com.setive.core.domain.workout.trendOf
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.floor
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 통계, 나의 기록, 그래프의 값이 프로토타입과 같은지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StatsRulesTest {
    private val rules = JSONObject(File(System.getProperty("setive.rules")!!).readText())
    private val now = rules.getLong("now")
    private val today = dayOf(now)
    private val exercises = Exercises(builtInLibrary().exercises)
    private val workouts = PrototypeData.records(rules.getJSONObject("seed")).workouts

    private fun unit(o: JSONObject) = if (o.getString("unit") == "lb") WeightUnit.Lb else WeightUnit.Kg

    @Test
    fun periodTotalsAreTheSame() {
        rules.getJSONArray("stats").objects().forEach { o ->
            val period = mapOf("day" to Period.Day, "week" to Period.Week, "month" to Period.Month).getValue(o.getString("p"))
            val back = o.getInt("o")
            val unit = unit(o)
            val name = "$period $back $unit"
            val totals = totalsOf(workouts.inSpan(period.span(today, back)), exercises, unit)
            same(name, o.getJSONObject("now"), totals)
            same("$name 이전", o.getJSONObject("before"), previousTotals(workouts, exercises, unit, period, back, now))
            assertEquals(name, o.getString("name"), period.name(today, back))
            assertEquals(name, o.getString("tick"), period.tick(today, back))
            assertEquals(name, o.getJSONArray("order").strings(), totals.rankedParts.map { it.key.label })
            assertEquals(name, o.getJSONArray("short").strings(), StatMetric.entries.map { it.shortText(it.of(totals)) })
            assertEquals(name, o.getJSONArray("text").strings(), StatMetric.entries.map { it.text(it.of(totals), unit) })
        }
    }

    @Test
    fun at11WorkoutPastMidnightCountsOnceOnItsFirstDay() {
        val zone = ZoneId.of("Asia/Seoul")
        val day = LocalDate.of(2026, 3, 1)
        fun at(date: LocalDate, hour: Int, minute: Int) = date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
        // 2월 28일 23:50에 시작해 3월 1일 0:40에 끝남
        val workout = workouts.first().copy(startAt = at(day.minusDays(1), 23, 50), endAt = at(day, 0, 40))
        val list = listOf(workout)
        assertEquals(list, list.inSpan(Period.Day.span(day, 1), zone))
        assertEquals(emptyList<Workout>(), list.inSpan(Period.Day.span(day, 0), zone))
        assertEquals(list, list.inSpan(Period.Month.span(day, 1), zone))
        assertEquals(emptyList<Workout>(), list.inSpan(Period.Month.span(day, 0), zone))
        val totals = totalsOf(list, exercises, WeightUnit.Kg, zone)
        assertEquals(1, totals.days)
        assertEquals(50 * 60_000L, totals.durationMs)
    }

    private fun same(name: String, o: JSONObject, totals: PeriodTotals) {
        assertEquals(
            name,
            listOf(o.getInt("n"), o.getInt("days"), o.getLong("ms"), o.getInt("sets"), o.getInt("reps"), o.getLong("vol")),
            listOf(totals.workouts.size, totals.days, totals.durationMs, totals.sets, totals.reps, totals.volume),
        )
        val parts = o.getJSONObject("parts")
        assertEquals(
            name,
            parts.keys().asSequence().associateWith { parts.getJSONArray(it).let { list -> List(list.length()) { i -> list.get(i).toString() } } },
            totals.parts.entries.associate { (part, x) ->
                part.label to listOf("${x.main}", "${x.helping}") + x.exercises.map {
                    listOf(it.exercise.id, if (it.helping) "sub" else "main", it.sets, it.reps.toInt(), floor(it.volume + 0.5).toLong(), it.seconds.toInt()).joinToString(",")
                }
            },
        )
    }

    @Test
    fun exerciseRecordsAndGraphsAreTheSame() {
        val keys = mapOf(Metric.TopWeight to "w", Metric.Volume to "vol", Metric.TopReps to "r", Metric.AssistedReps to "s", Metric.TopTime to "t")
        rules.getJSONArray("records").objects().forEach { o ->
            val exercise = exercises[o.getString("id")]
            val unit = unit(o)
            val best = topRecords(exercise, historyOf(exercise.id, workouts).map { it.second }, unit)
            assertEquals(exercise.name, o.getString("best"), "나의 기록" + best.joinToString("") { "${it.label}|${it.number}${it.unit}|" })
            val series = o.getJSONObject("series")
            assertEquals(series.length(), exercise.type.trendMetrics.size * 2)
            exercise.type.trendMetrics.forEach { metric ->
                listOf(true to "3m", false to "all").forEach { (recent, range) ->
                    val expected = series.getJSONArray("${keys.getValue(metric)} $range").let { List(it.length(), it::getJSONArray) }.map { it.getLong(0) to it.getString(1) }
                    val points = trendOf(exercise.id, metric, workouts, unit, today, recent)
                    assertEquals("${exercise.name} $metric $range", expected, points.map { it.at to metric.text(it.value, exercise.type, unit) })
                }
            }
        }
    }
}
