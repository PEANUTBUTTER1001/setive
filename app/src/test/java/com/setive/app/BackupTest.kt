package com.setive.app

import android.content.Context
import android.net.Uri
import com.setive.core.data.BackupJson
import com.setive.core.data.SavedRecords
import com.setive.core.data.builtInLibrary
import com.setive.core.data.db.RecordFile
import com.setive.core.data.prototype.MemoryAutoBackup
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.data.prototype.PrototypeData
import com.setive.core.domain.Messages
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.settings.TextSize
import com.setive.core.domain.settings.ThemeChoice
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.totals
import com.setive.feature.settings.BackupSheet
import com.setive.feature.settings.BackupViewModel
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** 실제 기록 파일에 저장하는 앱에서 백업, 전체 삭제, 복원이 이어지는지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val files = shadowOf(context.contentResolver)
    private val place = Uri.parse("content://documents/backup.json")
    private val clock = Clock.fixed(Instant.parse("2026-12-24T12:00:00Z"), ZoneId.of("Asia/Seoul"))
    private val library = builtInLibrary()
    private val io = Dispatchers.IO.limitedParallelism(1)
    private val file = RecordFile(context)

    /** 저장 공간이 모자라 기록을 쓰지 못함. 실제 파일로 확인하는 것은 SavedRecordsTest에 있음 */
    private var full = false
    private val saved = SavedRecords(file, library, io)
    private val store = object : RecordStore by saved {
        override suspend fun commit(block: (Records) -> Records) = !full && saved.commit(block)
    }
    private val timer = MemoryTimer(clock::millis)
    private val messages = Messages()
    private val format = BackupJson(library.exercises)
    private val auto = MemoryAutoBackup()
    private val backups = BackupViewModel(context, store, timer, format, messages, clock, auto)

    private val records get() = (store.state.value as RecordState.Ready).records

    @After
    fun close() = runBlocking { withContext(io) { file.close() } }

    /** 화면 쪽 일과 파일 쪽 일이 모두 끝날 때까지 기다림 */
    private fun waitFor(what: String, done: () -> Boolean) {
        val end = System.nanoTime() + 20_000_000_000
        while (!done()) {
            check(System.nanoTime() < end) { "$what 끝나지 않음" }
            ShadowLooper.idleMainLooper()
            Thread.sleep(5)
        }
        runBlocking { withContext(io) { } }
    }

    private fun message(text: String) = waitFor(text) { messages.current.value?.text == text }

    /** 기록, 내 종목, 종목별 휴식, 바꾼 설정이 모두 있는 상태 */
    private fun fill(): Records {
        val seed = PrototypeData.records(JSONObject(File(System.getProperty("setive.reference")!!, "settings.json").readText()).getJSONObject("records"))
        val mine = Exercise(
            id = "cmine9", name = "케이블 백 킥", part = BodyPart.Glutes, helpers = listOf(BodyPart.Legs),
            equipment = Equipment.Cable, type = RecordType.Weight, motion = "stand", custom = true,
        )
        runBlocking { store.state.first { it is RecordState.Ready } }
        val all = seed.copy(
            customExercises = seed.customExercises + mine,
            restByExercise = mapOf("e0" to 200, mine.id to 45),
            settings = seed.settings.copy(theme = ThemeChoice.Dark, textSize = TextSize.Large, unit = WeightUnit.Lb, restSec = 75, announceBest = false, autoRest = false),
        )
        assertTrue(runBlocking { store.commit { all } })
        timer.updateOptions { it.copy(sound = false, vibration = true, autoWindow = false) }
        return all
    }

    private fun save(): String {
        val out = ByteArrayOutputStream()
        files.registerOutputStream(place, out)
        backups.save(place)
        message("백업 파일을 저장했습니다")
        return out.toString("UTF-8")
    }

    private fun open(text: ByteArray) {
        files.registerInputStream(place, ByteArrayInputStream(text))
        backups.sheet.value = null
        backups.open(place)
        waitFor("읽기") { backups.sheet.value != null }
    }

    private fun wipe() {
        backups.wipe()
        message("모든 기록을 삭제했습니다")
    }

    @Test
    fun everythingComesBackAfterWipingAndRestoring() {
        val all = fill()
        val totals = all.workouts.map { it.totals((store.state.value as RecordState.Ready).exercises, WeightUnit.Kg) }
        assertEquals("Setive-백업-20261224.json", backups.fileName)
        val text = save()
        assertEquals(clock.millis(), records.lastBackupAt)

        wipe()
        assertEquals(Records(), records)
        assertEquals(TimerOptions(), timer.options.value)

        open(text.toByteArray())
        val backup = (backups.sheet.value as BackupSheet.Restore).backup
        assertEquals(clock.millis(), backup.exportedAt)
        // 확인하기 전에는 아무것도 바뀌지 않음
        assertEquals(Records(), records)
        backups.restore(backup)
        message("백업에서 복원했습니다")
        assertNull(backups.sheet.value)
        assertEquals(all.copy(active = null, lastBackupAt = null), records)
        assertEquals(totals, records.workouts.map { it.totals((store.state.value as RecordState.Ready).exercises, WeightUnit.Kg) })
        assertEquals(listOf(false, true, false), timer.options.value.let { listOf(it.sound, it.vibration, it.autoWindow) })
    }

    /** 복원하면 자동 백업을 그대로 두고, 모두 지우면 끔 */
    @Test
    fun autoBackupStaysOnAfterRestoringAndTurnsOffAfterWiping() {
        fill()
        auto.turnOn("Setive")
        open(save().toByteArray())
        backups.restore((backups.sheet.value as BackupSheet.Restore).backup)
        message("백업에서 복원했습니다")
        assertEquals("Setive", auto.state.value.folder)
        wipe()
        assertFalse(auto.state.value.isOn)
        assertTrue(auto.forgotten)
    }

    @Test
    fun runningWorkoutIsLeftOutOfTheBackupAndGoneAfterRestoring() {
        val all = fill()
        val running = all.workouts.first().copy(id = "now", endAt = null)
        runBlocking { store.commit { it.copy(active = running) } }
        timer.start(60, null)
        val text = save()
        assertFalse(text.contains("\"now\""))
        open(text.toByteArray())
        backups.restore((backups.sheet.value as BackupSheet.Restore).backup)
        message("백업에서 복원했습니다")
        assertNull(records.active)
        assertNull(timer.timer.value)
    }

    @Test
    fun failedOrCancelledSaveKeepsTheLastBackupDate() {
        fill()
        runBlocking { store.commit { it.copy(lastBackupAt = 1_000) } }
        files.registerOutputStream(place, object : OutputStream() {
            override fun write(b: Int) = throw IOException("공간 부족")
        })
        backups.save(place)
        message("백업 파일을 저장하지 못했습니다")
        assertEquals(1_000L, records.lastBackupAt)
    }

    /** 파일을 고르는 사이 앱이 정리됐다가 기록을 열지 못한 채 돌아온 경우 */
    @Test
    fun emptyBackupIsNotWrittenWhileTheRecordFileIsUnavailable() {
        val closed = MemoryRecords(Records(), library, LoadProblem.Unavailable)
        val out = ByteArrayOutputStream()
        files.registerOutputStream(place, out)
        BackupViewModel(context, closed, timer, format, messages, clock, auto).save(place)
        message("기록을 불러온 뒤에 저장할 수 있습니다")
        assertEquals(0, out.size())
        assertNull((closed.state.value as RecordState.Ready).records.lastBackupAt)
    }

    @Test
    fun unreadableFilesChangeNothing() {
        fill()
        val text = save()
        val before = records
        val broken = mapOf(
            "빈 파일" to ByteArray(0),
            "다른 앱의 파일" to """{"app":"Other","version":1,"data":{}}""".toByteArray(),
            "잘린 파일" to text.toByteArray().copyOf(text.length / 2),
            "그림 파일" to ByteArray(4096) { it.toByte() },
            "모르는 버전" to JSONObject(text).put("version", 99).toString().toByteArray(),
            "너무 큰 파일" to ByteArray(64 * 1024 * 1024 + 1) { ' '.code.toByte() },
        )
        broken.forEach { (name, bytes) ->
            open(bytes)
            assertEquals(name, BackupSheet.Unreadable, backups.sheet.value)
        }
        // 열 수 없는 파일
        backups.sheet.value = null
        backups.open(Uri.parse("content://documents/gone.json"))
        waitFor("읽기") { backups.sheet.value != null }
        assertEquals(BackupSheet.Unreadable, backups.sheet.value)
        assertEquals(before, records)
    }

    @Test
    fun failedRestoreKeepsRecordsAndOptions() {
        fill()
        val text = save()
        runBlocking { store.commit { it.copy(workouts = it.workouts.take(1)) } }
        val (before, options) = records to timer.options.value
        open(text.toByteArray())
        val backup = (backups.sheet.value as BackupSheet.Restore).backup
        full = true
        backups.restore(backup)
        waitFor("복원 실패 안내") { backups.sheet.value == BackupSheet.RestoreFailed }
        assertEquals(before, records)
        assertEquals(options, timer.options.value)

        // 공간을 비우고 다시 하면 복원됨
        full = false
        backups.restore(backup)
        waitFor("복원") { backups.sheet.value == null && records.workouts.size == backup.records.workouts.size }
    }
}
