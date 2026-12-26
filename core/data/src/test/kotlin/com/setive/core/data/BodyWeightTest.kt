package com.setive.core.data

import com.setive.core.data.prototype.PrototypeData
import com.setive.core.domain.health.BodyWeight
import com.setive.core.domain.health.HealthSettings
import com.setive.core.domain.health.WatchWeight
import com.setive.core.domain.health.bodySign
import com.setive.core.domain.health.bodyText
import com.setive.core.domain.health.changeText
import com.setive.core.domain.health.dayWeights
import com.setive.core.domain.health.near
import com.setive.core.domain.health.realTop
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.WorkoutSet
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 체중을 고르는 규칙과 실제 중량이 프로토타입과 같은지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BodyWeightTest {
    private val rules = JSONObject(File(System.getProperty("setive.rules")!!).readText())
    private val body = rules.getJSONObject("body")
    private val own = PrototypeData.records(rules.getJSONObject("seed").put("body", body.getJSONArray("own"))).weights
    private val weights = dayWeights(own, emptyList())
    private val exercises = Exercises(builtInLibrary().exercises)
    private val zone = ZoneId.of("Asia/Seoul")
    private val day = LocalDate.of(2026, 12, 10)

    private fun at(day: LocalDate, hour: Int) = day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun weightOfTheDayIsTheSame() {
        val list = body.getJSONArray("at")
        val found = (0 until list.length()).count { i ->
            val (at, kg) = list.getJSONArray(i).let { it.getLong(0) to if (it.isNull(1)) null else it.getDouble(1) }
            val mine = weights.near(at)
            assertEquals("$at", kg == null, mine == null)
            if (kg != null) assertEquals("$at", kg, mine!!, 1e-9)
            kg != null
        }
        assertTrue(found > 0)
    }

    @Test
    fun realWeightIsTheSame() {
        val tops = body.getJSONArray("tops")
        val found = (0 until tops.length()).count { i ->
            val o = tops.getJSONObject(i)
            val sets = o.getJSONArray("sets").let { list ->
                List(list.length()) { n ->
                    val s = list.getJSONObject(n)
                    WorkoutSet(
                        s.getString("id"), if (s.optString("k") == "u") SetKind.Warmup else SetKind.Main, s.getString("w"),
                        if (s.getString("u") == "lb") WeightUnit.Lb else WeightUnit.Kg, s.getString("r"), done = s.getBoolean("done"),
                    )
                }
            }
            val exercise = exercises[o.getString("ex")]
            val top = realTop(exercise, sets, o.getLong("at"), weights)
            val expected = o.optJSONObject("top")
            assertEquals("$i ${exercise.name}", expected?.getString("s"), top?.set?.id)
            if (expected != null) {
                assertEquals(expected.getDouble("b"), top!!.body, 1e-9)
                assertEquals(expected.getDouble("v"), top.kg, 1e-9)
            }
            expected != null
        }
        assertTrue(found > 0)
        assertEquals(7, exercises.all.count { it.bodySign != null })
        // 같은 이름으로 직접 만든 종목은 어떤 동작인지 알 수 없음
        assertNull(exercises.all.first { it.name == "풀업" }.copy(custom = true).bodySign)
    }

    @Test
    fun ownWeightReplacesTheWatchOnTheSameDay() {
        val watch = listOf(
            WatchWeight(at(day, 22), "앱", 71.0, 18.0), WatchWeight(at(day, 6), "앱", 72.0, null),
            WatchWeight(at(day.plusDays(1), 6), "앱", 70.5, null), WatchWeight(at(day.plusDays(2), 6), "앱", null, 17.0),
        )
        val merged = dayWeights(listOf(BodyWeight(day.plusDays(1), 70.0, WeightUnit.Kg)), watch, zone)
        assertEquals(listOf(day to 71.0, day.plusDays(1) to 70.0), merged.map { it.day to it.kg })
        assertEquals(listOf("앱", null), merged.map { it.app })
        assertEquals(listOf(18.0, null), merged.map { it.fat })
    }

    @Test
    fun onlyWeightsWithinThirtyDaysAreUsed() {
        val one = dayWeights(listOf(BodyWeight(day, 70.0, WeightUnit.Kg)), emptyList(), zone)
        assertEquals(70.0, one.near(at(day, 5), zone))
        assertEquals(70.0, one.near(at(day.plusDays(30), 6), zone))
        assertNull(one.near(at(day.plusDays(30), 8), zone))
        assertEquals(70.0, one.near(at(day.minusDays(30), 8), zone))
        assertNull(one.near(at(day.minusDays(30), 6), zone))
    }

    @Test
    fun enteredWeightIsCheckedAndRounded() {
        fun kg(text: String) = BodyWeight.parse(text, day, WeightUnit.Kg)?.value
        fun lb(text: String) = BodyWeight.parse(text, day, WeightUnit.Lb)?.value
        assertEquals(listOf(20.0, 300.0, 71.5, null, null, null, null), listOf("20", "300", "71.45", "19.9", "300.1", "", "칠십").map(::kg))
        assertEquals(listOf(45.0, 660.0, null, null), listOf("45", "660", "44", "662").map(::lb))
    }

    @Test
    fun textsAreWritten() {
        assertEquals("71.4kg", WeightUnit.Kg.bodyText(71.4))
        assertEquals("157.4lb", WeightUnit.Lb.bodyText(71.4))
        assertEquals(listOf("+0.4kg", "−1.2kg", "±0kg"), listOf(0.4, -1.2, 0.0).map { changeText(it, "kg") })
        assertEquals(listOf(0, 1000, 50000, null, null, null), listOf("0", "1000", "50000", "999", "50001", "").map(HealthSettings::parseGoal))
    }
}
