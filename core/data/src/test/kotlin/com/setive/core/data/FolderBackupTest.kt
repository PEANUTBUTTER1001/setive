package com.setive.core.data

import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsProvider
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.change
import java.io.File
import java.io.FileNotFoundException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 시스템 폴더와 같은 방식으로 움직이는 폴더에 실제 파일을 만들며 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FolderBackupTest {
    @get:Rule val temp = TemporaryFolder()
    private val context: Context = RuntimeEnvironment.getApplication()
    private val prefs = context.getSharedPreferences("backup", Context.MODE_PRIVATE)
    private val library = builtInLibrary()
    private val format = BackupJson(library.exercises)
    private val folder: Uri = DocumentsContract.buildTreeDocumentUri(AUTHORITY, ROOT)
    private val time = object : Clock() {
        var at: Instant = Instant.parse("2026-12-25T12:00:00Z")
        override fun getZone() = ZoneId.of("Asia/Seoul")
        override fun withZone(zone: ZoneId) = this
        override fun instant() = at
    }
    private val timer = MemoryTimer(time::millis)
    private val io = Dispatchers.IO.limitedParallelism(1)
    private val dir get() = provider.dir
    private lateinit var provider: Folder
    private lateinit var store: MemoryRecords
    private lateinit var backup: FolderBackup

    @Before
    fun open() {
        provider = Folder(temp.newFolder("Setive"))
        val info = ProviderInfo().apply {
            authority = AUTHORITY
            exported = true
            grantUriPermissions = true
            readPermission = android.Manifest.permission.MANAGE_DOCUMENTS
            writePermission = android.Manifest.permission.MANAGE_DOCUMENTS
        }
        provider.attachInfo(context, info)
        org.robolectric.shadows.ShadowContentResolver.registerProviderInternal(AUTHORITY, provider)
        start(records(1))
    }

    private fun start(records: Records, problem: LoadProblem? = null) {
        store = MemoryRecords(records, library, problem)
        restart()
    }

    /** 앱을 껐다 켬. 설정은 그대로 남음 */
    private fun restart() {
        backup = FolderBackup(context, store, timer, format, time, io)
        settle()
    }

    private fun settle() = runBlocking { repeat(3) { withContext(io) { } } }

    private fun records(count: Int) = Records(workouts = (1..count).map { Workout(id = "w$it", name = "운동 $it", startAt = it * 1_000L, endAt = it * 1_000L + 500) }.reversed())
    private fun names() = dir.list()!!.sorted()
    private fun count(name: String) = format.read(File(dir, name).readText())!!.records.workouts.size
    private val last get() = (store.state.value as RecordState.Ready).records.lastBackupAt

    private fun turnOn() {
        backup.turnOn(folder.toString())
        settle()
    }

    private fun save() {
        backup.save()
        settle()
    }

    private fun finishWorkout(count: Int) {
        store.change { it.copy(active = Workout(id = "now", name = "지금", startAt = 1, endAt = null)) }
        settle()
        store.change { records(count).copy(lastBackupAt = it.lastBackupAt) }
        settle()
    }

    @Test
    fun offUntilAFolderIsPickedThenSavesAtOnce() {
        save()
        assertFalse(backup.state.value.isOn)
        assertEquals(emptyList<String>(), names())
        turnOn()
        assertEquals("Setive", backup.state.value.folder)
        assertFalse(backup.state.value.failed)
        assertEquals(listOf(TODAY), names())
        assertEquals(1, count(TODAY))
        assertEquals(time.millis(), last)
        restart()
        assertEquals("Setive", backup.state.value.folder)
    }

    @Test
    fun turningOffKeepsFilesAndStopsSaving() {
        turnOn()
        backup.turnOff()
        settle()
        finishWorkout(2)
        restart()
        assertNull(backup.state.value.folder)
        assertEquals(1, count(TODAY))
        // 같은 날 다시 켜도 파일은 하나
        turnOn()
        assertEquals(listOf(TODAY), names())
        assertEquals(2, count(TODAY))
    }

    @Test
    fun finishingAWorkoutReplacesTodaysFile() {
        turnOn()
        repeat(3) { finishWorkout(it + 2) }
        assertEquals(listOf(TODAY), names())
        assertEquals(4, count(TODAY))
    }

    @Test
    fun nothingIsWrittenWithoutChanges() {
        turnOn()
        val (before, written) = last to provider.created
        time.at += Duration.ofDays(1)
        repeat(3) { save() }
        restart()
        assertEquals(before, last)
        assertEquals(written, provider.created)
        // 알림 설정도 백업에 들어가므로 바뀌면 저장
        timer.updateOptions { it.copy(sound = !it.sound) }
        save()
        assertEquals(written + 1, provider.created)
    }

    @Test
    fun runningWorkoutIsLeftOut() {
        turnOn()
        store.change { it.copy(active = Workout(id = "now", name = "지금", startAt = 1, endAt = null)) }
        save()
        assertEquals(1, provider.created)
    }

    @Test
    fun onlyTheOldestAutoBackupIsRemovedOnTheEighthDay() {
        val others = listOf("Setive-백업-20200101.json", "Setive-자동백업-메모.txt", "Setive-자동백업-20200101.json.bak", "운동.json")
        others.forEach { File(dir, it).writeText("다른 파일") }
        turnOn()
        repeat(7) {
            time.at += Duration.ofDays(1)
            finishWorkout(it + 2)
        }
        val auto = names() - others.toSet()
        assertEquals((26..31).map { "Setive-자동백업-202612$it.json" } + "Setive-자동백업-20270101.json", auto)
        assertTrue(names().containsAll(others))
        assertEquals(8, count(auto.last()))
    }

    @Test
    fun failedWriteKeepsTheOldFileAndRetriesLater() {
        turnOn()
        val before = last
        provider.full = true
        finishWorkout(2)
        assertTrue(backup.state.value.failed)
        assertEquals(listOf(TODAY), names())
        assertEquals(1, count(TODAY))
        assertEquals(before, last)
        restart()
        assertTrue(backup.state.value.failed)
        provider.full = false
        save()
        assertFalse(backup.state.value.failed)
        assertEquals(listOf(TODAY), names())
        assertEquals(2, count(TODAY))
    }

    @Test
    fun missingFolderIsReportedAndPickingAgainFixesIt() {
        turnOn()
        provider.gone = true
        finishWorkout(2)
        assertTrue(backup.state.value.failed)
        assertEquals(2, (store.state.value as RecordState.Ready).records.workouts.size)
        provider.gone = false
        turnOn()
        assertFalse(backup.state.value.failed)
        assertEquals(2, count(TODAY))
    }

    /** 쓰는 도중 앱이 꺼진 자리에서 다시 시작 */
    @Test
    fun interruptedFileIsReplacedOnTheNextStart() {
        turnOn()
        val half = "Setive-자동백업-20261225 (1).json"
        File(dir, half).writeText("{\"app\":\"Set")
        prefs.edit().putString("writing", DocumentsContract.buildDocumentUriUsingTree(folder, "$ROOT/$half").toString()).commit()
        store.state.update { (it as RecordState.Ready).copy(records = records(2)) }
        restart()
        assertEquals(listOf(TODAY), names())
        assertEquals(2, count(TODAY))
    }

    @Test
    fun emptyOrDamagedRecordsNeverReplaceABackup() {
        turnOn()
        start(Records())
        LoadProblem.entries.forEach { start(records(1).copy(workouts = records(3).workouts), it) }
        save()
        assertEquals(1, count(TODAY))
        assertFalse(backup.state.value.failed)
        // 문제를 해결하면 이어서 저장
        store.closeProblem()
        settle()
        assertEquals(3, names().maxOf(::count))
    }

    /** 손상 안내를 닫고 새로 시작해도 손상 전에 저장한 오늘 파일은 남음 */
    @Test
    fun recordsMadeAfterDamageDoNotReplaceTodaysBackup() {
        start(records(5))
        turnOn()
        start(Records(), LoadProblem.Damaged)
        store.closeProblem()
        finishWorkout(1)
        assertEquals(5, count(TODAY))
        assertEquals(listOf(1, 5), names().map(::count).sorted())
    }

    /** 저장에 실패한 자리에 사용자가 넣은 파일은 지우지 않음 */
    @Test
    fun fileCopiedByTheUserAfterAFailureIsKept() {
        provider.full = true
        turnOn()
        assertEquals(emptyList<String>(), names())
        File(dir, TODAY).writeText(format.write(com.setive.core.domain.Backup(0, records(9), timer.options.value)))
        provider.full = false
        save()
        assertEquals(9, count(TODAY))
        assertEquals(2, names().size)
    }

    /** 앱을 다시 설치했거나 모든 기록을 지운 날에는 앞서 만든 오늘 파일을 바꾸지 않음 */
    @Test
    fun fileFromBeforeReinstallingOrWipingIsKept() {
        start(records(5))
        turnOn()
        backup.turnOff(wiped = true)
        settle()
        start(records(1))
        turnOn()
        assertEquals(5, count(TODAY))
        assertEquals(1, count("Setive-자동백업-20261225 (1).json"))
        // 그 뒤로는 새로 만든 파일만 바뀜
        finishWorkout(2)
        assertEquals(2, names().size)
        assertEquals(5, count(TODAY))
    }

    @Test
    fun foldersWithoutRenamingStillKeepOneFileADay() {
        provider.canRename = false
        turnOn()
        repeat(3) { finishWorkout(it + 2) }
        assertEquals(1, names().size)
        assertEquals(4, count(names().single()))
        assertFalse(backup.state.value.failed)
    }

    /** 폴더 하나. 같은 이름이 있으면 시스템처럼 번호를 붙임 */
    class Folder(val dir: File) : DocumentsProvider() {
        var full = false
        var gone = false
        var canRename = true
        var created = 0

        private fun file(id: String) = if (gone) throw FileNotFoundException(id) else if (id == ROOT) dir else File(dir, id.removePrefix("$ROOT/"))
        private fun row(cursor: MatrixCursor, id: String) = cursor.newRow().add(Document.COLUMN_DOCUMENT_ID, id).add(Document.COLUMN_DISPLAY_NAME, file(id).name)

        override fun onCreate() = true
        override fun queryRoots(projection: Array<String>?): Cursor = MatrixCursor(emptyArray())
        override fun isChildDocument(parent: String, id: String) = id.startsWith(parent)

        override fun queryDocument(id: String, projection: Array<String>?): Cursor = MatrixCursor(projection).also { row(it, id) }

        override fun queryChildDocuments(parent: String, projection: Array<String>?, sortOrder: String?): Cursor =
            MatrixCursor(projection).also { cursor -> file(parent).list()!!.forEach { row(cursor, "$parent/$it") } }

        override fun createDocument(parent: String, mimeType: String, displayName: String): String {
            val base = displayName.removeSuffix(".json")
            val name = generateSequence(0) { it + 1 }.map { if (it == 0) displayName else "$base ($it).json" }.first { !File(file(parent), it).exists() }
            File(dir, name).createNewFile()
            created++
            return "$parent/$name"
        }

        override fun openDocument(id: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor =
            ParcelFileDescriptor.open(file(id), if (full) ParcelFileDescriptor.MODE_READ_ONLY else ParcelFileDescriptor.parseMode(mode))

        override fun deleteDocument(id: String) {
            if (!file(id).delete()) throw FileNotFoundException(id)
        }

        override fun renameDocument(id: String, displayName: String): String {
            if (!canRename) throw UnsupportedOperationException()
            check(file(id).renameTo(File(dir, displayName)))
            return "$ROOT/$displayName"
        }
    }

    private companion object {
        const val AUTHORITY = "com.setive.test.documents"
        const val ROOT = "root"
        const val TODAY = "Setive-자동백업-20261225.json"
    }
}
