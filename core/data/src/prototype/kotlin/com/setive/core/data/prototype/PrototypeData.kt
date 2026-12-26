package com.setive.core.data.prototype

import com.setive.core.data.prototype.PrototypeData.objects
import com.setive.core.data.prototype.PrototypeData.strings
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.BodyWeight
import com.setive.core.domain.health.HealthAccess
import com.setive.core.domain.health.HealthApp
import com.setive.core.domain.health.HealthData
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.health.HealthSettings
import com.setive.core.domain.health.LastData
import com.setive.core.domain.health.WatchSleep
import com.setive.core.domain.health.WatchWeight
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.settings.TextSize
import com.setive.core.domain.settings.ThemeChoice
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
import com.setive.core.domain.workout.text
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

/** 프로토타입이 저장하는 형식을 앱의 자료로 바꿈. 시험에만 씀 */
object PrototypeData {
    val types = mapOf(
        "w" to RecordType.Weight, "b" to RecordType.Bodyweight, "a" to RecordType.AddedWeight,
        "s" to RecordType.AssistedWeight, "t" to RecordType.Time,
    )
    val kinds = mapOf("" to SetKind.Main, "u" to SetKind.Warmup, "d" to SetKind.Drop)

    fun part(label: String) = BodyPart.entries.first { it.label == label }

    fun records(o: JSONObject) = Records(
        routines = o.getJSONArray("routines").objects().map(::routine),
        workouts = o.getJSONArray("workouts").objects().map { workout(it, recorded = true) },
        active = o.optJSONObject("active")?.let { workout(it, recorded = false) },
        customExercises = o.optJSONArray("exercises")?.objects().orEmpty().map(::exercise),
        settings = o.optJSONObject("settings")?.let(::settings) ?: Settings(),
        restByExercise = o.optJSONObject("exRest")?.let { rest -> rest.keys().asSequence().filter { !rest.isNull(it) }.associateWith(rest::getInt) }.orEmpty(),
        lastBackupAt = if (o.isNull("lastBackup")) null else o.getLong("lastBackup"),
        weights = o.optJSONArray("body")?.objects().orEmpty().map(::weight).sortedByDescending { it.day },
        health = o.optJSONObject("health")?.let(::health) ?: HealthSettings(),
    )

    /** 2026-12-3. 달과 날의 앞에 0을 붙이지 않음 */
    fun day(text: String): LocalDate = text.split('-').map(String::toInt).let { (year, month, day) -> LocalDate.of(year, month, day) }

    private fun weight(o: JSONObject) = BodyWeight(day(o.getString("day")), o.getDouble("w"), if (o.getString("u") == "lb") WeightUnit.Lb else WeightUnit.Kg)

    private fun health(o: JSONObject) = HealthSettings(
        on = o.getBoolean("on"), stepGoal = o.getInt("goal"), remindMissed = o.getBoolean("miss"),
        skipped = o.getJSONArray("skip").let { list -> List(list.length(), list::getLong) }.toSet(),
        since = if (o.isNull("since")) null else o.getLong("since"), denied = o.getInt("deny"),
    )

    /** 화면을 만들 때 휴대폰이 허용한 범위와 읽은 자료 */
    fun source(o: JSONObject): MemoryHealth {
        val app = mapOf("ok" to HealthApp.Ready, "none" to HealthApp.Missing, "old" to HealthApp.Outdated, "no" to HealthApp.Unsupported).getValue(o.getString("state"))
        val items = o.getJSONArray("items").strings().map { HealthItem.entries[itemKeys.indexOf(it)] }.toSet()
        fun list(key: String) = o.optJSONArray(key)?.objects().orEmpty()
        fun JSONObject.number(key: String) = if (isNull(key)) null else getDouble(key)
        val data = HealthData(
            steps = o.optJSONObject("steps")?.let { all -> all.keys().asSequence().associate { day(it) to all.getInt(it) } }.orEmpty(),
            workouts = list("sessions").map {
                WatchWorkout(
                    it.getString("id"), Activity.entries[activityKeys.indexOf(it.getString("type"))], it.getLong("startAt"), it.getLong("endAt"), it.getString("app"),
                    it.number("dist"), it.number("kcal")?.toInt(), it.number("hr")?.toInt(), it.number("max")?.toInt(), it.number("vo2"),
                    it.optJSONArray("splits")?.let { list -> List(list.length(), list::getInt) }.orEmpty(),
                )
            },
            weights = list("weights").map { WatchWeight(it.getLong("at"), it.getString("app"), it.number("v"), it.number("fat")) },
            sleeps = list("sleeps").map { WatchSleep(it.getLong("startAt"), it.getLong("endAt"), it.getString("app")) },
            synced = o.optJSONObject("latest")?.let { LastData(it.getLong("at"), it.getString("app")) },
        )
        return MemoryHealth(HealthAccess(app, items, o.getBoolean("history")), data)
    }

    private val itemKeys = listOf("steps", "ex", "dist", "speed", "kcal", "vo2", "hr", "weight", "fat", "sleep")
    private val activityKeys = listOf("run", "tread", "walk", "bike", "swim", "lift", "hike", "ellip", "row", "stair", "other")

    private fun settings(o: JSONObject): Settings {
        fun plates(unit: String) = o.getJSONObject("plate").getJSONObject(unit).let {
            val owned = it.getJSONArray("own")
            PlateSetup(it.getDouble("bar"), if (it.isNull("smith")) null else it.getDouble("smith"), List(owned.length(), owned::getDouble))
        }
        return Settings(
            unit = if (o.getString("unit") == "lb") WeightUnit.Lb else WeightUnit.Kg,
            restSec = o.getInt("rest"),
            autoRest = o.getBoolean("auto"),
            announceBest = o.getBoolean("pr"),
            plates = mapOf(WeightUnit.Kg to plates("kg"), WeightUnit.Lb to plates("lb")),
            theme = mapOf("sys" to ThemeChoice.System, "light" to ThemeChoice.Light, "dark" to ThemeChoice.Dark).getValue(o.getString("theme")),
            textSize = TextSize.entries[o.getInt("text")],
            realWeight = o.optBoolean("bw", true),
        )
    }

    /** 타이머가 따로 보관하는 설정 */
    fun options(o: JSONObject) = TimerOptions(
        autoWindow = o.getBoolean("pip"), windowHintSeen = o.getBoolean("pipHint"), sound = o.getBoolean("sound"), vibration = o.getBoolean("vib"),
        prepareSec = o.optInt("prep", TimerOptions().prepareSec),
    )

    fun exercise(o: JSONObject) = Exercise(
        id = o.getString("id"),
        name = o.getString("name"),
        english = o.getString("en"),
        part = part(o.getString("part")),
        helpers = o.getJSONArray("sub").strings().map(::part),
        equipment = Equipment.entries.first { it.label == o.getString("eq") },
        type = types.getValue(o.getString("type")),
        aliases = o.getJSONArray("alias").strings(),
        motion = o.optString("motion").ifEmpty { o.optString("fig") }.ifEmpty { "stand" },
        custom = o.optBoolean("custom"),
        archived = o.optBoolean("archived"),
    )

    fun routine(o: JSONObject) = Routine(
        o.getString("id"), o.getString("name"),
        o.getJSONArray("items").objects().map {
            RoutineItem(it.getString("id"), it.getString("exId"), sets(it, false), it.int("rest"), it.optLong("targetAt"))
        },
    )

    fun workout(o: JSONObject, recorded: Boolean) = Workout(
        id = o.getString("id"),
        name = o.getString("name"),
        startAt = o.getLong("startAt"),
        endAt = if (o.isNull("endAt")) null else o.getLong("endAt"),
        routineId = o.text("routineId").ifEmpty { null },
        note = o.text("note"),
        items = o.getJSONArray("items").objects().map {
            WorkoutItem(it.getString("id"), it.getString("exId"), sets(it, recorded), it.int("rest"), it.text("note"), it.optBoolean("newGoal"))
        },
    )

    private fun sets(item: JSONObject, recorded: Boolean) = item.getJSONArray("sets").objects().map { set(it, recorded) }

    /** 기록의 세트는 따로 표시하지 않아도 완료한 것 */
    fun set(o: JSONObject, recorded: Boolean = false) = WorkoutSet(
        id = o.text("id"),
        kind = kinds.getValue(o.text("k")),
        weight = o.text("w"),
        unit = if (o.text("u") == "lb") WeightUnit.Lb else WeightUnit.Kg,
        reps = o.text("r"),
        seconds = o.text("t"),
        done = o.optBoolean("done", recorded),
        doneAt = if (o.isNull("doneAt")) null else o.getLong("doneAt"),
    )

    fun JSONArray.objects() = List(length(), ::getJSONObject)
    fun JSONArray.strings() = List(length(), ::getString)
    fun JSONObject.text(key: String): String = if (isNull(key)) "" else get(key).toString()
    private fun JSONObject.int(key: String): Int? = if (isNull(key)) null else getInt(key)
}
