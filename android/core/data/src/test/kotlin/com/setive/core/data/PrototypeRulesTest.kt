package com.setive.core.data

import com.setive.core.data.prototype.FixedSettings
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.data.prototype.PrototypeData
import com.setive.core.data.prototype.PrototypeData.objects
import com.setive.core.data.prototype.PrototypeData.strings
import com.setive.core.data.prototype.PrototypeData.text
import com.setive.core.domain.Messages
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.SetField
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.anyDone
import com.setive.core.domain.workout.bestsOf
import com.setive.core.domain.workout.canBeDrop
import com.setive.core.domain.workout.changeText
import com.setive.core.domain.workout.error
import com.setive.core.domain.workout.gainsOf
import com.setive.core.domain.workout.goalChanges
import com.setive.core.domain.workout.loadPlates
import com.setive.core.domain.workout.next
import com.setive.core.domain.workout.normalized
import com.setive.core.domain.workout.partSets
import com.setive.core.domain.workout.plain
import com.setive.core.domain.workout.slots
import com.setive.core.domain.workout.mainCount
import com.setive.core.domain.workout.text
import com.setive.core.domain.workout.totals
import com.setive.core.domain.workout.weightText
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 앱의 계산이 프로토타입 원본의 계산과 모두 같은지 대조. 기준값은 prototype/test/rules.mjs가 원본을 실행해 만듦 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrototypeRulesTest {
    private val library = builtInLibrary()
    private val exercises = Exercises(library.exercises)

    @Test
    fun catalogAndStartersAreTheSame() {
        assertEquals(rules.getJSONArray("catalog").objects().map(PrototypeData::exercise), library.exercises)
        val starters = rules.getJSONArray("starters").objects().map { g ->
            listOf(g.getString("id"), g.getString("name"), g.getString("sub")) + g.getJSONArray("days").objects().map { d ->
                d.getString("name") to d.getJSONArray("items").objects().map { Triple(it.getString("id"), it.getInt("sets"), it.getInt("v")) }
            }
        }
        assertEquals(
            starters,
            library.starters.map { s -> listOf(s.id, s.name, s.note) + s.days.map { d -> d.name to d.items.map { Triple(it.exerciseId, it.sets, it.amount) } } },
        )
    }

    @Test
    fun plateLoadsAreTheSame() {
        rules.getJSONArray("plates").objects().forEach { p ->
            val load = loadPlates(p.getDouble("t"), p.getDouble("bar"), p.getJSONArray("own").let { a -> List(a.length(), a::getDouble) })
            val side = p.getJSONArray("per").let { a -> List(a.length()) { a.getJSONArray(it).let { x -> x.getDouble(0) to x.getInt(1) } } }
            assertEquals("$p", listOf(p.getDouble("total"), side, p.getDouble("diff") + 0.0, p.optBoolean("low")), listOf(load.total, load.side, load.difference + 0.0, load.lighterThanBar))
        }
    }

    @Test
    fun errorsAndTextsAreTheSame() {
        rules.getJSONArray("texts").objects().forEach { case ->
            val type = PrototypeData.types.getValue(case.getString("type"))
            val unit = unit(case)
            val set = PrototypeData.set(case.getJSONObject("v"))
            val error = set.error(type)
            val expected = case.optJSONArray("error")?.let { it.getString(0) to fields.getValue(it.getString(1)) }
            assertEquals("$case", expected, error?.let { it.message to it.field })
            assertEquals("$case", case.getString("wv"), set.weightText(unit))
            if (error == null) assertEquals("$case", case.getString("text"), set.normalized().text(type, unit))
        }
    }

    @Test
    fun changesFromLastTimeAreTheSame() {
        rules.getJSONArray("deltas").objects().forEach {
            val text = changeText(PrototypeData.types.getValue(it.getString("type")), PrototypeData.set(it.getJSONObject("a")), PrototypeData.set(it.getJSONObject("b")), unit(it))
            assertEquals("$it", it.getString("text"), text)
        }
    }

    @Test
    fun bestsGainsAndTotalsOfHistoryAreTheSame() {
        rules.getJSONArray("history").objects().forEach { history ->
            history.getJSONArray("list").objects().zip(seed.workouts).forEach { (expected, workout) ->
                check(expected, workout, seed.workouts, unit(history))
            }
        }
    }

    /** 프로토타입에서 무작위로 고른 조작 1440번을 그대로 따라 하며 매번 전체 상태를 비교 */
    @Test
    fun everyStepOfAWorkoutIsTheSame() = runBlocking {
        rules.getJSONArray("walks").objects().forEachIndexed { n, walk -> replay("운동 ${n + 1}", walk) }
    }

    private suspend fun replay(name: String, walk: JSONObject) {
        var clock = rules.getLong("now")
        val routines = if (!walk.getBoolean("edited")) seed.routines else seed.routines.map { r ->
            r.copy(items = r.items.mapIndexed { i, it -> if (i % 2 == 1) it.copy(goalSetAt = clock - 1000) else it })
        }
        val store = MemoryRecords(seed.copy(routines = routines), library)
        val timer = MemoryTimer { clock }
        val messages = Messages()
        val session = WorkoutSession(store, timer, FixedSettings(), messages) { clock }
        if (walk.get("start") == "free") session.startFree() else session.startRoutine(routines[walk.getInt("start")].id)

        val active = { (store.state.value as com.setive.core.domain.workout.RecordState.Ready).records.active!! }
        walk.getJSONArray("steps").objects().forEachIndexed { n, step ->
            clock += 700
            messages.dismiss()
            session.errors.value = emptyMap()
            act(step.getJSONArray("op"), active(), session)
            assertEquals("$name ${n + 1}번째 ${step.getJSONArray("op")}", expected(step.getJSONObject("after")), actual(active(), session, timer, messages))
        }

        clock += 5000
        val workout = active()
        val routine = routines.firstOrNull { it.id == workout.routineId }
        val diffs = routine?.let { goalChanges(workout, it, exercises, WeightUnit.Kg) }.orEmpty()
        assertEquals(name, walk.getJSONArray("diffs").objects().map { listOf(it.getString("id"), it.getString("name"), it.getString("A"), it.getString("B")) }, diffs.map { listOf(it.exerciseId, it.name, it.goal, it.today) })
        assertEquals(name, !walk.isNull("end"), workout.anyDone)
        val end = walk.optJSONObject("end") ?: return
        val done = session.finish(diffs.map { it.exerciseId }.filterIndexed { i, _ -> i % 2 == 0 }.toSet())!!
        val records = store.records
        assertEquals(name, shape(PrototypeData.workout(end.getJSONObject("w"), true)), shape(done))
        assertEquals(name, null, records.active)
        assertEquals(name, done, records.workouts.first())
        check(end, done, records.workouts, WeightUnit.Kg)
        val parts = partSets(done.items.map { exercises[it.exerciseId] to it.sets.mainCount })
        val most = parts.filterKeys { it != BodyPart.FullBody && it != BodyPart.Cardio }.values.maxOrNull() ?: 0.0
        val load = end.getJSONObject("load").let { o -> o.keys().asSequence().associate { PrototypeData.part(it) to o.getDouble(it) } }
        assertEquals(name, load, if (most == 0.0) emptyMap<BodyPart, Double>() else parts.mapValues { it.value / most })
        assertEquals(
            name,
            end.getJSONArray("routines").objects().map { r -> PrototypeData.routine(r).items.map { it.goalSetAt to it.sets.map(::values) } },
            records.routines.map { r -> r.items.map { it.goalSetAt to it.sets.map(::values) } },
        )
    }

    private fun act(op: JSONArray, workout: Workout, session: WorkoutSession) {
        val item = workout.items.getOrNull(op.optInt(1, -1))
        val set = item?.sets?.getOrNull(op.optInt(2, -1))
        when (op.getString(0)) {
            "pick" -> session.add(listOf(op.getString(1)), open = true)
            "check" -> session.check(item!!.id, set!!.id)
            "type" -> {
                val field = fields.getValue(op.getString(3))
                val type = exercises[item!!.exerciseId].type
                if (field.fits(type)) session.type(item.id, set!!.id, field, op.getString(4))
            }
            "step" -> {
                val field = fields.getValue(op.getString(3))
                if (field.fits(exercises[item!!.exerciseId].type)) session.step(item.id, set!!.id, field, op.getInt(4) > 0)
            }
            "add" -> session.addSet(item!!.id)
            "copy" -> session.copySet(item!!.id, set!!.id)
            "drop" -> session.addDrop(item!!.id, set!!.id)
            "cut" -> session.removeSet(item!!.id, set!!.id)
            "kind" -> {
                val kind = PrototypeData.kinds.getValue(op.getString(3))
                if (op.getString(3) == "d") check(item!!.sets.canBeDrop(set!!.id))
                session.setKind(item!!.id, set!!.id, kind)
            }
            "warm" -> session.addWarmup(item!!.id)
            "move" -> session.moveItem(item!!.id, op.getInt(2))
            "out" -> session.removeItem(item!!.id)
        }
    }

    private fun SetField.fits(type: com.setive.core.domain.exercise.RecordType) = when (this) {
        SetField.Weight -> type.hasWeight
        SetField.Reps -> type.hasReps
        SetField.Seconds -> type.hasTime
    }

    private fun expected(o: JSONObject): List<Any?> = listOf(
        o.getJSONArray("kinds").objects().map { i ->
            listOf(i.getString("ex"), i.opt("rest").takeIf { !i.isNull("rest") }, i.getBoolean("newGoal"), i.getJSONArray("names").strings(), i.getJSONArray("sets").objects().map { s -> PrototypeData.set(s).let { values(it) to it.done } })
        },
        o.getInt("open"),
        if (o.isNull("next")) null else o.getJSONArray("next").let { it.getInt(0) to it.getInt(1) },
        o.optJSONObject("timer")?.let { listOf(it.getString("kind"), it.getInt("sec"), it.getInt("item"), it.getString("name")) },
        o.text("snack").ifEmpty { null },
        o.getJSONArray("err").strings(),
    )

    private fun actual(workout: Workout, session: WorkoutSession, timer: MemoryTimer, messages: Messages): List<Any?> = listOf(
        workout.items.map { i -> listOf(i.exerciseId, i.restSec, i.newGoal, i.sets.slots().map { it.name }, i.sets.map { values(it) to it.done }) },
        workout.items.indexOfFirst { it.id == session.openItem.value },
        workout.next(session.openItem.value)?.let { workout.items.indexOf(it.item) to it.index },
        timer.timer.value?.let { t -> listOf("rest", t.initialSec, workout.items.indexOfFirst { it.id == t.rest!!.itemId }, t.rest!!.title) },
        messages.current.value?.text,
        session.errors.value.values.map { it.message },
    )

    private fun check(expected: JSONObject, workout: Workout, history: List<Workout>, unit: WeightUnit) {
        val totals = workout.totals(exercises, unit)
        val t = expected.getJSONObject("totals")
        assertEquals(listOf(t.getInt("sets"), t.getInt("reps"), t.getLong("vol"), t.getInt("n") > 0), listOf(totals.sets, totals.reps, totals.volume, totals.hasVolume))
        val bests = bestsOf(workout, history, exercises)
        assertEquals(expected.getJSONArray("prs").strings(), bests.map { "${it.exercise.id} ${it.label} ${it.value(unit).plain()}" })
        val gains = gainsOf(workout, history, exercises, unit, bests)
        assertEquals(expected.getJSONArray("gains").strings(), gains.map { "${it.sentence(unit).plain()} / ${it.beforeText(unit)} → ${it.nowText(unit).text}" })
    }

    private fun shape(w: Workout) = listOf(w.name, w.startAt, w.endAt, w.items.map { i -> listOf(i.exerciseId, i.restSec, i.sets.map { listOf(values(it), it.done, it.doneAt) }) })

    private fun values(s: WorkoutSet) = listOf(s.kind, s.weight, if (s.weight.isEmpty()) null else s.unit, s.reps, s.seconds)

    private fun unit(o: JSONObject) = if (o.getString("unit") == "lb") WeightUnit.Lb else WeightUnit.Kg

    private companion object {
        val rules by lazy { JSONObject(File(System.getProperty("setive.rules")!!).readText()) }
        val seed: Records by lazy { PrototypeData.records(rules.getJSONObject("seed")) }
        val fields = mapOf("w" to SetField.Weight, "r" to SetField.Reps, "t" to SetField.Seconds)
    }
}

private val MemoryRecords.records get() = (state.value as com.setive.core.domain.workout.RecordState.Ready).records
