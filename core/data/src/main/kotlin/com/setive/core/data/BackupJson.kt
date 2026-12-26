package com.setive.core.data

import com.setive.core.domain.Backup
import com.setive.core.domain.RecordFormat
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.health.BodyWeight
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.settings.TextSize
import com.setive.core.domain.settings.ThemeChoice
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.workout.PlateSetup
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.RoutineItem
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.error
import com.setive.core.domain.workout.fixKinds
import com.setive.core.domain.workout.newId
import com.setive.core.domain.workout.plates
import com.setive.core.domain.workout.recentFirst
import java.time.DateTimeException
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** 프로토타입과 같은 형식(버전 1)의 백업 파일. [builtIn]은 앱에 들어 있는 종목 */
class BackupJson(private val builtIn: List<Exercise>) : RecordFormat {
    override fun write(backup: Backup): String {
        val records = backup.records
        val data = JSONObject()
            .put("exercises", records.customExercises.array(::json))
            .put("exRest", JSONObject(records.restByExercise))
            .put("routines", records.routines.array(::json))
            .put("workouts", records.workouts.array(::json))
            .put("body", records.weights.array(::json))
            .put("settings", json(records.settings, backup.alerts))
        return JSONObject().put("app", APP).put("version", VERSION).put("exportedAt", backup.exportedAt).put("data", data).toString()
    }

    override fun read(text: String): Backup? = try {
        val file = JSONObject(text)
        require(file.get("app") == APP && file.get("version") == VERSION)
        val data = file.getJSONObject("data")
        val settings = data.getJSONObject("settings")
        val custom = data.getJSONArray("exercises").objects().map(::exercise)
        val byId = (builtIn + custom).associateBy { it.id }
        require(byId.size == builtIn.size + custom.size)
        val records = Records(
            routines = data.getJSONArray("routines").objects().map(::routine).also { list ->
                unique(list.map { it.id })
                unique(list.flatMap { it.items }.map { it.id })
                list.forEach { require(it.name.isNotBlank()) }
                list.flatMap { it.items }.forEach { item ->
                    require(item.exerciseId in byId && item.restSec.isRest())
                    require(item.sets.all { set -> set.values.all { it.isEmpty() || it.isNumber() } })
                }
            },
            workouts = data.getJSONArray("workouts").objects().map(::workout).also { list ->
                unique(list.map { it.id })
                unique(list.flatMap { it.items }.map { it.id })
                list.forEach { requireNotNull(it.endAt) }
                list.flatMap { it.items }.forEach { item ->
                    val type = byId.getValue(item.exerciseId).type
                    require(item.restSec.isRest())
                    require(item.sets.all { set -> set.error(type) == null && set.values.all { it.isEmpty() || it.isNumber() } })
                }
            }.recentFirst(),
            customExercises = custom,
            settings = settings(settings),
            restByExercise = data.optJSONObject("exRest")?.let { rest ->
                // 정한 시간을 지운 종목은 비어 있음
                rest.keys().asSequence().filter { !rest.isNull(it) }.associateWith { rest.getInt(it) }
            }.orEmpty().onEach { (id, sec) -> require(id in byId && sec.isRest()) },
            weights = (if (data.has("body")) data.getJSONArray("body").objects() else emptyList()).map(::weight).sortedByDescending { it.day }.also { list -> unique(list.map { "${it.day}" }) },
        )
        // 체중이 없던 때의 백업에는 항목 자체가 없음
        Backup(file.getLong("exportedAt"), records.withOwnSetIds(), alerts(settings), hasWeights = data.has("body"))
    } catch (_: JSONException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: NoSuchElementException) {
        null
    } catch (_: StackOverflowError) {
        // 끝없이 겹친 괄호로 만든 파일
        null
    }

    override fun writeRoutine(routine: Routine) = json(routine).toString()
    override fun readRoutine(text: String) = routine(JSONObject(text))
    override fun writeWorkout(workout: Workout) = json(workout).toString()
    override fun readWorkout(text: String) = workout(JSONObject(text))

    // 종목

    private fun json(it: Exercise) = JSONObject()
        .put("id", it.id).put("name", it.name).put("en", it.english)
        .put("part", it.part.label).put("sub", JSONArray(it.helpers.map { part -> part.label }))
        .put("eq", it.equipment.label).put("type", types.getValue(it.type)).put("alias", JSONArray(it.aliases))
        .put("fig", it.motion).put("rest", JSONObject.NULL).put("custom", true).put("archived", it.archived)

    private fun exercise(o: JSONObject) = Exercise(
        id = o.key("id"),
        name = o.getString("name").also { require(it.isNotBlank()) },
        english = o.text("en"),
        part = part(o.getString("part")),
        helpers = o.optJSONArray("sub").strings().map(::part).distinct(),
        equipment = o.getString("eq").let { label -> Equipment.entries.first { it.label == label } },
        type = o.getString("type").let { key -> types.entries.first { it.value == key }.key },
        aliases = o.optJSONArray("alias").strings().map { it.replace('\n', ' ').trim() }.filter { it.isNotEmpty() },
        motion = o.text("fig").ifEmpty { "stand" },
        custom = true,
        archived = o.optBoolean("archived"),
    )

    private fun part(label: String) = BodyPart.entries.first { it.label == label }

    // 루틴과 운동

    private fun json(it: Routine) = JSONObject().put("id", it.id).put("name", it.name).put(
        "items",
        it.items.array { item ->
            JSONObject().put("id", item.id).put("exId", item.exerciseId).put("rest", item.restSec ?: JSONObject.NULL)
                .put("targetAt", item.goalSetAt).put("sets", item.sets.array(::json))
        },
    )

    private fun routine(o: JSONObject) = Routine(
        o.key("id"), o.getString("name"),
        o.getJSONArray("items").objects().map {
            RoutineItem(it.key("id"), it.key("exId"), sets(it, recorded = false), it.int("rest"), it.optLong("targetAt"))
        },
    )

    private fun json(it: Workout) = JSONObject()
        .put("id", it.id).put("name", it.name).put("routineId", it.routineId ?: JSONObject.NULL)
        .put("startAt", it.startAt).put("endAt", it.endAt ?: JSONObject.NULL).put("note", it.note)
        .put(
            "items",
            it.items.array { item ->
                JSONObject().put("id", item.id).put("exId", item.exerciseId).put("rest", item.restSec ?: JSONObject.NULL)
                    .put("note", item.note).put("sets", item.sets.array { set -> json(set).put("done", set.done).put("doneAt", set.doneAt ?: JSONObject.NULL) })
            },
        )

    private fun workout(o: JSONObject) = Workout(
        id = o.key("id"),
        name = o.getString("name"),
        startAt = o.getLong("startAt"),
        endAt = if (o.isNull("endAt")) null else o.getLong("endAt"),
        routineId = o.text("routineId").ifEmpty { null },
        note = o.text("note"),
        items = o.getJSONArray("items").objects().map {
            WorkoutItem(it.key("id"), it.key("exId"), sets(it, recorded = true), it.int("rest"), it.text("note"))
        },
    )

    private fun sets(item: JSONObject, recorded: Boolean) = item.getJSONArray("sets").objects().map { set(it, recorded) }.fixKinds()

    private fun json(it: WorkoutSet) = JSONObject().put("id", it.id).apply {
        kinds[it.kind]?.let { key -> put("k", key) }
        if (it.weight.isNotEmpty() || it.unit == WeightUnit.Lb) put("w", it.weight).put("u", it.unit.label)
        if (it.reps.isNotEmpty()) put("r", it.reps)
        if (it.seconds.isNotEmpty()) put("t", it.seconds)
    }

    /** 세트 종류가 없으면 본 세트. 기록의 세트는 따로 표시하지 않아도 완료한 것 */
    private fun set(o: JSONObject, recorded: Boolean) = WorkoutSet(
        id = o.text("id").ifEmpty { newId() },
        kind = kinds.entries.firstOrNull { it.value == o.text("k") }?.key ?: SetKind.Main,
        weight = o.text("w"),
        unit = o.text("u").let { label -> if (label.isEmpty()) WeightUnit.Kg else unit(label) },
        reps = o.text("r"),
        seconds = o.text("t"),
        done = o.optBoolean("done", recorded),
        doneAt = if (o.isNull("doneAt")) null else o.getLong("doneAt"),
    )

    // 체중

    private fun json(it: BodyWeight) = JSONObject().put("day", "${it.day.year}-${it.day.monthValue}-${it.day.dayOfMonth}").put("w", it.value).put("u", it.unit.label)

    private fun weight(o: JSONObject): BodyWeight {
        val (year, month, day) = o.getString("day").split('-').map { it.toInt() }.also { require(it.size == 3) }
        return try {
            BodyWeight(LocalDate.of(year, month, day), o.getDouble("w"), unit(o.getString("u"))).also { require(it.isValid) }
        } catch (error: DateTimeException) {
            throw IllegalArgumentException(error)
        }
    }

    // 설정

    private fun json(it: Settings, alerts: TimerOptions) = JSONObject()
        .put("unit", it.unit.label).put("rest", it.restSec).put("auto", it.autoRest).put("pr", it.announceBest)
        .put("theme", themes.getValue(it.theme)).put("text", it.textSize.ordinal).put("bw", it.realWeight)
        .put("sound", alerts.sound).put("vib", alerts.vibration).put("pip", alerts.autoWindow).put("pipHint", alerts.windowHintSeen)
        .put("prep", alerts.prepareSec)
        .put(
            "plate",
            JSONObject().apply {
                it.plates.forEach { (unit, setup) ->
                    put(unit.label, JSONObject().put("bar", setup.bar).put("smith", setup.smithBar ?: JSONObject.NULL).put("own", JSONArray(setup.owned)))
                }
            },
        )

    /** 단위와 기본 휴식은 꼭 있어야 하고, 나머지는 없거나 잘못됐으면 기본값 */
    private fun settings(o: JSONObject): Settings {
        val base = Settings()
        return Settings(
            unit = unit(o.getString("unit")),
            restSec = o.getInt("rest").also { require(it.isRest()) },
            autoRest = o.optBoolean("auto", base.autoRest),
            announceBest = o.optBoolean("pr", base.announceBest),
            plates = o.optJSONObject("plate")?.let(::plates) ?: base.plates,
            theme = themes.entries.firstOrNull { it.value == o.text("theme") }?.key ?: base.theme,
            textSize = TextSize.entries.getOrNull(o.optInt("text")) ?: base.textSize,
            realWeight = o.optBoolean("bw", base.realWeight),
        )
    }

    private fun plates(o: JSONObject): Map<WeightUnit, PlateSetup>? = try {
        WeightUnit.entries.associateWith { unit ->
            val setup = o.getJSONObject(unit.label)
            fun bar(key: String) = setup.getDouble(key).also { require(it in 0.0..PlateSetup.MAX_BAR) }
            val owned = setup.getJSONArray("own").let { list -> List(list.length(), list::getDouble) }
            require(owned.all { it in unit.plates })
            PlateSetup(bar("bar"), if (setup.isNull("smith")) null else bar("smith"), owned.distinct().sortedDescending())
        }
    } catch (_: JSONException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun alerts(o: JSONObject) = TimerOptions(
        autoWindow = o.optBoolean("pip"),
        windowHintSeen = o.optBoolean("pipHint"),
        sound = o.optBoolean("sound", true),
        vibration = o.optBoolean("vib", true),
        prepareSec = o.optInt("prep", RestTimer.PREPARE_SEC).takeIf { it in 0..RestTimer.MAX_PREPARE_SEC } ?: RestTimer.PREPARE_SEC,
    )

    private fun unit(label: String) = WeightUnit.entries.first { it.label == label }

    private companion object {
        const val APP = "Setive"
        const val VERSION = 1
        val types = mapOf(
            RecordType.Weight to "w", RecordType.Bodyweight to "b", RecordType.AddedWeight to "a", RecordType.AssistedWeight to "s", RecordType.Time to "t",
        )
        val kinds = mapOf(SetKind.Warmup to "u", SetKind.Drop to "d")
        val themes = mapOf(ThemeChoice.System to "sys", ThemeChoice.Light to "light", ThemeChoice.Dark to "dark")
        val number = Regex("""\d{1,9}(\.\d+)?""")

        val WorkoutSet.values get() = listOf(weight, reps, seconds)
        fun String.isNumber() = number.matches(this)
        fun Int?.isRest() = this == null || this in 1..RestTimer.MAX_START_SEC

        fun unique(ids: List<String>) = require(ids.toSet().size == ids.size)

        /** 프로토타입에서 복제한 루틴은 세트 번호가 원본과 같음. 두 번째부터 새 번호를 붙임 */
        fun Records.withOwnSetIds(): Records {
            val seen = mutableSetOf<String>()
            fun List<WorkoutSet>.own() = map { if (seen.add(it.id)) it else it.copy(id = newId()) }
            return copy(
                routines = routines.map { r -> r.copy(items = r.items.map { it.copy(sets = it.sets.own()) }) },
                workouts = workouts.map { w -> w.copy(items = w.items.map { it.copy(sets = it.sets.own()) }) },
            )
        }

        fun <T> List<T>.array(json: (T) -> JSONObject) = JSONArray(map(json))
        fun JSONArray.objects() = List(length(), ::getJSONObject)
        fun JSONArray?.strings() = this?.let { list -> List(list.length(), list::getString) }.orEmpty()
        fun JSONObject.text(key: String): String = if (isNull(key)) "" else get(key).toString()
        fun JSONObject.key(name: String): String = text(name).also { require(it.isNotEmpty()) }
        fun JSONObject.int(key: String): Int? = if (isNull(key)) null else getInt(key)
    }
}
