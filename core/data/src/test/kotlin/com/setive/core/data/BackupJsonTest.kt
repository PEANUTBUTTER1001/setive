package com.setive.core.data

import com.setive.core.data.prototype.PrototypeData
import com.setive.core.domain.Backup
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.settings.TextSize
import com.setive.core.domain.settings.ThemeChoice
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.workout.PlateSetup
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.WeightUnit
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 백업 파일을 그대로 되살리는지, 잘못된 파일은 통째로 거부하는지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupJsonTest {
    private val rules = JSONObject(File(System.getProperty("setive.rules")!!).readText())
    private val format = BackupJson(builtInLibrary().exercises)
    private val prototype = rules.getJSONObject("backup")

    @Test
    fun prototypeBackupIsRestored() {
        val backup = format.read(prototype.getString("file"))!!
        val expected = PrototypeData.records(prototype.getJSONObject("state"))
        assertEquals(rules.getLong("now"), backup.exportedAt)
        assertEquals(expected.customExercises, backup.records.customExercises)
        assertEquals(expected.workouts, backup.records.workouts)
        // 복제한 루틴의 세트만 새 번호를 받음
        val sets = backup.records.routines.flatMap { it.items }.flatMap { it.sets }.map { it.id }
        assertEquals(sets.size, sets.toSet().size)
        fun Records.shape() = routines.map { r -> r.copy(items = r.items.map { i -> i.copy(sets = i.sets.map { it.copy(id = "") }) }) }
        assertEquals(expected.shape(), backup.records.shape())
        assertEquals(mapOf(expected.customExercises.single().id to 150), backup.records.restByExercise)
        val base = Settings()
        assertEquals(
            Settings(
                WeightUnit.Lb, 120, autoRest = true, announceBest = false, theme = ThemeChoice.Dark, textSize = TextSize.Huge,
                plates = mapOf(
                    WeightUnit.Kg to PlateSetup(20.0, null, listOf(20.0, 10.0, 5.0)),
                    WeightUnit.Lb to base.plates.getValue(WeightUnit.Lb).copy(smithBar = 25.0),
                ),
            ),
            backup.records.settings,
        )
        assertEquals(TimerOptions(autoWindow = true, sound = false), backup.alerts.copy(windowHintSeen = false))
    }

    @Test
    fun oldBackupWithoutKindsAndNewSettingsIsRestored() {
        val backup = format.read(rules.getString("old"))!!
        assertTrue(backup.records.workouts.isNotEmpty())
        assertTrue(backup.records.workouts.flatMap { it.items }.flatMap { it.sets }.all { it.kind == SetKind.Main && it.done })
        assertEquals(Settings(), backup.records.settings)
        assertEquals(TimerOptions(), backup.alerts)
    }

    @Test
    fun ownBackupIsTheSameAfterWritingAndReading() {
        val first = format.read(prototype.getString("file"))!!
        assertEquals(first, format.read(format.write(first)))
        val empty = Backup(1, Records(), TimerOptions(windowHintSeen = true, vibration = false))
        assertEquals(empty, format.read(format.write(empty)))
        first.records.routines.forEach { assertEquals(it, format.readRoutine(format.writeRoutine(it))) }
        first.records.workouts.forEach { assertEquals(it, format.readWorkout(format.writeWorkout(it))) }
    }

    /** 준비 시간이 없던 백업과 잘못된 값은 기본값 */
    @Test
    fun prepareTimeIsRestored() {
        fun prepare(value: Any?): Int {
            val file = JSONObject(format.write(Backup(1, Records(), TimerOptions(prepareSec = 12))))
            val settings = file.getJSONObject("data").getJSONObject("settings")
            assertEquals(12, settings.getInt("prep"))
            settings.put("prep", value)
            return format.read(file.toString())!!.alerts.prepareSec
        }
        assertEquals(listOf(0, 12, 60), listOf(0, 12, 60).map(::prepare))
        assertEquals(listOf(5, 5, 5, 5), listOf(null, 61, -1, "길게").map(::prepare))
    }

    /** 한 곳만 잘못돼도 전체를 거부 */
    @Test
    fun damagedOrForeignFilesAreRejected() {
        val text = prototype.getString("file")
        assertNotNull(format.read(text))
        assertNull(format.read(""))
        assertNull(format.read("사진.jpg"))
        assertNull(format.read("[]"))
        assertNull(format.read("{}"))
        assertNull(format.read(text.dropLast(200)))
        assertNull(format.read("[".repeat(200_000)))
        val changes: Map<String, (JSONObject) -> Unit> = mapOf(
            "다른 앱" to { it.put("app", "Other") },
            "새 버전" to { it.put("version", 2) },
            "날짜 없음" to { it.remove("exportedAt") },
            "운동 없음" to { it.data.remove("workouts") },
            "단위" to { it.data.getJSONObject("settings").put("unit", "st") },
            "기본 휴식" to { it.data.getJSONObject("settings").put("rest", 0) },
            "종목 휴식" to { it.data.getJSONObject("exRest").put("e0", 99999) },
            "없는 종목의 휴식" to { it.data.getJSONObject("exRest").put("e9999", 90) },
            "종목 이름" to { it.data.getJSONArray("exercises").getJSONObject(0).put("name", " ") },
            "종목 부위" to { it.data.getJSONArray("exercises").getJSONObject(0).put("part", "목") },
            "종목 기록 방식" to { it.data.getJSONArray("exercises").getJSONObject(0).put("type", "z") },
            "기본 종목과 겹치는 번호" to { it.data.getJSONArray("exercises").getJSONObject(0).put("id", "e0") },
            "루틴 이름" to { it.first("routines").put("name", "") },
            "루틴의 없는 종목" to { it.item("routines").put("exId", "e9999") },
            "루틴의 문자 중량" to { it.set("routines").put("w", "abc") },
            "루틴의 음수 중량" to { it.set("routines").put("w", -5) },
            "루틴의 중복 번호" to { o -> o.data.getJSONArray("routines").let { it.getJSONObject(1).put("id", it.getJSONObject(0).getString("id")) } },
            "운동의 중복 번호" to { o -> o.data.getJSONArray("workouts").let { it.getJSONObject(1).put("id", it.getJSONObject(0).getString("id")) } },
            "운동 시각" to { it.first("workouts").put("startAt", "어제") },
            "끝나지 않은 운동" to { it.first("workouts").put("endAt", JSONObject.NULL) },
            "운동의 없는 종목" to { it.item("workouts").put("exId", "e9999") },
            "운동의 음수 중량" to { it.set("workouts").put("w", -5) },
            "운동의 문자 횟수" to { it.set("workouts").put("r", "NaN") },
            "운동의 빈 횟수" to { it.set("workouts").put("r", "") },
            "세트 목록" to { it.item("workouts").put("sets", "없음") },
        )
        changes.forEach { (name, change) -> assertNull(name, format.read(JSONObject(text).also(change).toString())) }
    }

    @Test
    fun brokenPlateSettingFallsBackToTheDefault() {
        val file = JSONObject(prototype.getString("file"))
        file.data.getJSONObject("settings").getJSONObject("plate").getJSONObject("kg").put("own", JSONArray(listOf(3)))
        val settings = format.read(file.toString())!!.records.settings
        assertEquals(Settings().plates, settings.plates)
        assertEquals(WeightUnit.Lb, settings.unit)
    }

    private val JSONObject.data get() = getJSONObject("data")
    private fun JSONObject.first(list: String) = data.getJSONArray(list).getJSONObject(0)
    private fun JSONObject.item(list: String) = first(list).getJSONArray("items").getJSONObject(0)
    private fun JSONObject.set(list: String) = item(list).getJSONArray("sets").getJSONObject(0)
}
