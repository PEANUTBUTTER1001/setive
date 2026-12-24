package com.setive.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.setive.core.data.db.RecordFile
import com.setive.core.data.prototype.FixedSettings
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.data.prototype.PrototypeData
import com.setive.core.domain.Messages
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.SetField
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.plus
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.startFree
import com.setive.core.domain.workout.totals
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 앱이 언제 꺼져도 마지막 상태로 돌아오는지, 저장 실패와 파일 손상에서 기록이 남는지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SavedRecordsTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val library = builtInLibrary()
    private val database = context.getDatabasePath(RecordFile.NAME)
    private var clock = 1_800_000_000_000L

    /** 앱 하나. 새로 만들면 앱을 껐다가 다시 켠 것과 같음 */
    private inner class App {
        val io: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1)
        val file = RecordFile(context)
        val store = SavedRecords(file, library, io)
        val timer = MemoryTimer { clock }
        val messages = Messages()
        val session = WorkoutSession(store, timer, FixedSettings(), messages) { clock }

        fun ready() = runBlocking {
            store.state.first { it is RecordState.Ready }
            settle()
        }

        /** 앞서 맡긴 저장이 모두 끝난 뒤의 상태 */
        fun settle(): RecordState.Ready = runBlocking { withContext(io) { }; store.state.value as RecordState.Ready }

        fun kill() = runBlocking { withContext(io) { file.close() } }
    }

    private fun restart(app: App): App {
        app.kill()
        return App().also { it.ready() }
    }

    /** 지금 상태가 앱을 껐다 켠 뒤에도 똑같은지 확인하고 새 앱을 돌려줌 */
    private fun same(app: App): App {
        val before = app.settle()
        assertFalse(before.saveFailed)
        val next = restart(app)
        assertEquals(before.records, next.settle().records)
        return next
    }

    @Test
    fun everyChangeOfAWorkoutSurvivesARestart() {
        var app = App().also { it.ready() }
        val steps: List<WorkoutSession.() -> Unit> = listOf(
            { startFree() },
            { add(listOf("e0", "e3", "e11")) },
            { type(item(0), set(0), SetField.Weight, "62.") },
            { type(item(0), set(0), SetField.Weight, "62.5") },
            { type(item(0), set(0), SetField.Reps, "8") },
            { check(item(0), set(0)) },
            { addSet(item(0)) },
            { copySet(item(0), set(0)) },
            { addDrop(item(0), set(1)) },
            { addWarmup(item(0)) },
            { setKind(item(0), set(3), SetKind.Warmup) },
            { removeSet(item(0), set(3)) },
            { check(item(0), set(0)) },
            { moveItem(item(0), 1) },
            { setNote(item(0), "그립 좁게\n\"천천히\"") },
            { setNote(null, "컨디션 좋음") },
            { setRest(item(0), 150) },
            { removeItem(item(2)) },
        )
        var previous: Records? = null
        steps.forEachIndexed { i, step ->
            clock += 1000
            app.session.step()
            val now = app.settle().records
            assertTrue("${i + 1}번째 조작이 값을 바꾸지 않음", now != previous)
            previous = now
            app = same(app)
        }
    }

    private fun WorkoutSession.active() = javaClass.getDeclaredMethod("getActive").apply { isAccessible = true }.invoke(this) as com.setive.core.domain.workout.Workout
    private fun WorkoutSession.item(i: Int) = active().items[i].id
    private fun WorkoutSession.set(i: Int) = active().items[0].sets[i].id

    @Test
    fun finishedWorkoutsRoutinesAndExercisesSurviveARestart() {
        var app = App().also { it.ready() }
        val custom = Exercise("cx1", "랜드마인, 프레스", BodyPart.Shoulders, Equipment.Barbell, RecordType.Weight, helpers = listOf(BodyPart.Chest, BodyPart.Abs), aliases = listOf("랜드마인", "a,b"), motion = "ohp", custom = true, archived = true)
        val seed = seed()
        app.store.change { seed.copy(customExercises = listOf(custom)) }
        app = same(app)
        app.store.change { it.copy(routines = it.routines.plus(library.starters[1], app.settle().exercises, WeightUnit.Kg)) }
        app = same(app)
        app.store.change { it.copy(routines = it.routines.reversed().drop(1)) }
        app = same(app)

        app.session.startRoutine(app.settle().records.routines.first { it.name == "가슴·삼두" }.id)
        app = same(app)
        val item = app.settle().records.active!!.items[0]
        clock += 60_000
        app.session.check(item.id, item.sets[0].id)
        app = same(app)
        val done = runBlocking { app.session.finish(setOf(item.exerciseId)) }!!
        assertNull(app.settle().records.active)
        app = same(app)
        assertEquals(done, app.settle().records.workouts.first())
        assertEquals(1, app.settle().records.workouts.first().totals(app.settle().exercises, WeightUnit.Kg).sets)
    }

    @Test
    fun failedSaveKeepsScreenValuesAndTheRunningWorkout() {
        val app = App().also { it.ready() }
        app.session.startFree()
        app.session.add(listOf("e11"))
        app.settle()
        fill(app)
        app.session.setNote(null, "가".repeat(20_000))
        val failed = app.settle()
        assertTrue(failed.saveFailed)
        assertEquals(20_000, failed.records.active!!.note.length)

        // 끝내기도 저장되지 않으면 진행 중인 운동을 그대로 둠
        val item = failed.records.active!!.items[0]
        app.session.type(item.id, item.sets[0].id, SetField.Reps, "10")
        app.session.check(item.id, item.sets[0].id)
        assertNull(runBlocking { app.session.finish() })
        val still = app.settle()
        assertTrue(still.saveFailed)
        assertTrue(still.records.active!!.items[0].sets[0].done)
        assertEquals(emptyList<Any>(), still.records.workouts)
        assertTrue(app.timer.timer.value != null)

        // 이때 앱이 꺼져도 마지막으로 저장한 운동은 남아 있음
        val reread = RecordFile(context)
        assertEquals("", reread.dao.read().active!!.note)
        assertEquals(1, reread.dao.read().active!!.items.size)
        reread.close()

        release(app)
        assertTrue(runBlocking { app.store.retrySave() })
        assertFalse(app.settle().saveFailed)
        assertTrue(runBlocking { app.session.finish() } != null)
        same(app)
    }

    /** 휴대폰의 저장 공간이 가득 찬 것과 같은 오류가 나게 함 */
    private fun fill(app: App) = runBlocking {
        withContext(app.io) { app.sql("PRAGMA max_page_count = 1") }
    }

    private fun release(app: App) = runBlocking { withContext(app.io) { app.sql("PRAGMA max_page_count = 1000000") } }

    private fun App.sql(text: String, inTransaction: Boolean = true) {
        val room = RecordFile::class.java.getDeclaredField("open").apply { isAccessible = true }.get(file) as androidx.room.RoomDatabase
        // 트랜잭션 안에서 실행해야 쓰기용 연결에 적용됨
        val run = Runnable { room.openHelper.writableDatabase.query(text).use { it.moveToFirst() } }
        if (inTransaction) room.runInTransaction(run) else run.run()
    }

    @Test
    fun damagedFileIsKeptAndTheAppStartsOver() {
        var app = App().also { it.ready() }
        app.store.change { seed() }
        app.settle()
        app.kill()
        checkpoint()
        val broken = ByteArray(database.length().toInt()) { 7 }
        database.writeBytes(broken)

        app = App().also { it.ready() }
        assertEquals(LoadProblem.Damaged, app.settle().problem)
        assertEquals(Records(), app.settle().records)
        val kept = kept().single()
        assertTrue(broken.contentEquals(kept.readBytes()))

        // 새 기록은 정상으로 쌓이고 안내는 닫을 때까지 이어짐
        assertFalse(runBlocking { app.store.retryLoad() })
        app.session.startFree()
        app = same(app)
        assertEquals(LoadProblem.Damaged, app.settle().problem)
        app.store.closeProblem()
        assertNull(app.settle().problem)
        app = same(app)
        assertNull(app.settle().problem)
        assertTrue(broken.contentEquals(kept().single().readBytes()))
    }

    @Test
    fun partlyDamagedFileIsKept() {
        val app = App().also { it.ready() }
        app.store.change { seed() }
        app.settle()
        app.kill()
        checkpoint()
        // 첫 장은 남기고 뒤쪽을 모두 망가뜨림
        val bytes = database.readBytes()
        for (i in 4096 until bytes.size) bytes[i] = 7
        database.writeBytes(bytes)
        val next = App().also { it.ready() }
        assertEquals(LoadProblem.Damaged, next.settle().problem)
        // 앞 100바이트는 SQLite가 열 때 스스로 고치는 관리 정보. 기록이 든 나머지는 그대로여야 함
        assertEquals(bytes.drop(100), kept().single().readBytes().drop(100))
        next.session.startFree()
        same(next)
    }

    @Test
    fun damageFoundWhileSavingKeepsEverythingOnScreen() {
        val app = App().also { it.ready() }
        val seed = seed()
        app.store.change { seed }
        app.settle()
        runBlocking {
            withContext(app.io) {
                app.sql("PRAGMA wal_checkpoint(TRUNCATE)", inTransaction = false)
                java.io.RandomAccessFile(database, "rw").use {
                    it.seek(4096)
                    it.write(ByteArray(database.length().toInt() - 4096) { 7 })
                }
                // 메모리에 올려 둔 내용을 버려 파일을 다시 읽게 함
                app.sql("PRAGMA shrink_memory", inTransaction = false)
            }
        }
        app.session.startFree()
        val now = app.settle()
        assertFalse(now.saveFailed)
        assertEquals(seed.workouts, now.records.workouts)
        assertEquals(1, kept().size)
        same(app)
    }

    @Test
    fun recoveredFileIsMergedWithNewRecords() {
        var app = App().also { it.ready() }
        val seed = seed()
        app.store.change { seed }
        app.settle()
        app.kill()
        checkpoint()
        val good = database.readBytes()
        database.writeBytes(ByteArray(8192) { 7 })
        app = App().also { it.ready() }
        app.session.startFree()
        val active = app.settle().records.active!!
        // 보관한 파일을 읽을 수 있게 되면 새로 쌓인 기록과 합침
        kept().single().writeBytes(good)
        assertTrue(runBlocking { app.store.retryLoad() })
        assertEquals(seed.copy(active = active), app.settle().records)
        assertNull(app.settle().problem)
        same(app)
    }

    @Test
    fun unreadableFileIsLeftInPlaceUntilItOpens() {
        var app = App().also { it.ready() }
        val seed = seed()
        app.store.change { seed }
        app.settle()
        app.kill()
        checkpoint()
        // 파일 자리에 폴더가 있으면 열기에 실패함
        val good = database.readBytes()
        database.delete()
        File(database, "x").mkdirs()
        app = App().also { it.ready() }
        assertEquals(LoadProblem.Unavailable, app.settle().problem)
        assertEquals(0, kept().size)
        app.store.change { it.copy(active = startFree(clock)) }
        val active = app.settle().let {
            assertTrue(it.saveFailed)
            it.records.active!!
        }
        database.deleteRecursively()
        database.writeBytes(good)
        assertTrue(runBlocking { app.store.retryLoad() })
        assertEquals(seed.copy(active = active), app.settle().records)
        assertFalse(app.settle().saveFailed)
        same(app)
    }

    private fun kept() = File(context.noBackupFilesDir, "damaged").walk().filter { it.name == RecordFile.NAME }.toList()

    /** 따로 쌓이는 변경 파일을 본 파일에 합침 */
    private fun checkpoint() {
        SQLiteDatabase.openDatabase(database.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
        }
        listOf("-wal", "-shm").forEach { File(database.path + it).delete() }
    }

    private fun seed() = PrototypeData.records(JSONObject(File(System.getProperty("setive.rules")!!).readText()).getJSONObject("seed"))
}
