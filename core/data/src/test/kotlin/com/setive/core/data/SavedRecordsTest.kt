package com.setive.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.setive.core.data.db.RecordFile
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.data.prototype.PrototypeData
import com.setive.core.domain.Backup
import com.setive.core.domain.Messages
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.health.BodyWeight
import com.setive.core.domain.health.HealthSettings
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.settings.TextSize
import com.setive.core.domain.settings.ThemeChoice
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.PlateSetup
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.SetField
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.pastWorkout
import com.setive.core.domain.workout.plus
import com.setive.core.domain.workout.startFree
import com.setive.core.domain.workout.totals
import java.io.File
import java.time.LocalDate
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
        val session = WorkoutSession(store, timer, messages) { clock }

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
        assertEquals(before.exercises.all, next.settle().exercises.all)
        return next
    }

    /** 종목을 만들거나 고치거나 백업에서 복원하면 앱을 다시 켜지 않아도 목록에 나와야 함 */
    @Test
    fun savedExercisesShowUpWithoutARestart() {
        val app = App().also { it.ready() }
        val made = Exercise("cx1", "랜드마인 프레스", BodyPart.Shoulders, Equipment.Barbell, RecordType.Weight, custom = true)
        listOf(listOf(made), listOf(made.copy(name = "랜드마인 로우", part = BodyPart.Back)), emptyList()).forEach { mine ->
            assertTrue(runBlocking { app.store.commit { it.copy(customExercises = mine) } })
            assertEquals(mine + library.exercises, app.settle().exercises.all)
        }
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
    fun addedAndMovedWorkoutsSurviveARestart() {
        var app = App().also { it.ready() }
        val seed = seed()
        app.store.change { seed }
        app = same(app)
        val state = app.settle()
        clock = seed.workouts.first().startAt + 30 * 86_400_000L
        val day = dayOf(seed.workouts.first().startAt).plusDays(10)
        val draft = pastWorkout(day, seed.routines.first(), seed.workouts, state.exercises, WeightUnit.Kg, clock)
        assertTrue(runBlocking { RecordEditor(app.store, app.messages) { clock }.saveWorkout(draft) })
        app = same(app)
        assertEquals(draft.startAt to draft.endAt, app.settle().records.workouts.first().let { it.startAt to it.endAt })
        // 가장 오래된 기록을 어제로 옮김
        val old = app.settle().records.workouts.last()
        val moved = old.copy(startAt = clock - 86_400_000, endAt = clock - 82_800_000)
        assertTrue(runBlocking { RecordEditor(app.store, app.messages) { clock }.saveWorkout(moved) })
        app = same(app)
        assertEquals(listOf(moved.id, draft.id), app.settle().records.workouts.take(2).map { it.id })
        assertEquals(seed.workouts.size + 1, app.settle().records.workouts.size)
        // 백업 파일로 옮겨도 그대로
        val format = BackupJson(library.exercises)
        app.settle().records.workouts.take(2).forEach { assertEquals(it, format.readWorkout(format.writeWorkout(it))) }
        app.kill()
    }

    /** 시작 시각이 같은 기록의 순서와 함께 옮긴 목표 시각은 다시 켜거나 백업을 복원해도 같음 */
    @Test
    fun orderOfTheSameStartAndMovedGoalsSurviveARestart() {
        var app = App().also { it.ready() }
        val seed = seed()
        val done = seed.workouts.first()
        val goals = seed.routines.first().let { r -> r.copy(items = r.items.map { it.copy(goalSetAt = done.endAt!!) }) }
        app.store.change { seed.copy(routines = listOf(goals) + seed.routines.drop(1)) }
        val state = app.settle()
        clock = done.startAt + 30 * 86_400_000L
        val day = dayOf(done.startAt).plusDays(10)
        val added = List(3) {
            Thread.sleep(2)
            pastWorkout(day, seed.routines.first(), seed.workouts, state.exercises, WeightUnit.Kg, clock).also { assertTrue(runBlocking { RecordEditor(app.store, app.messages) { clock }.saveWorkout(it) }) }
        }
        val order = added.map { it.id }.reversed()
        // 가운데 기록을 다시 저장해 파일 안의 위치를 바꿈
        assertTrue(runBlocking { RecordEditor(app.store, app.messages) { clock }.saveWorkout(app.settle().records.workouts[1].copy(note = "메모")) })
        val end = done.endAt!! - 600_000
        assertTrue(runBlocking { RecordEditor(app.store, app.messages) { clock }.saveWorkout(done.copy(endAt = end)) })
        app = same(app)
        val records = app.settle().records
        assertEquals(order, records.workouts.take(3).map { it.id })
        assertEquals(setOf(end), records.routines.first().items.map { it.goalSetAt }.toSet())
        // 파일 안의 순서가 뒤섞인 백업도 같은 순서로 읽음
        val format = BackupJson(library.exercises)
        val backup = format.read(format.write(Backup(clock, records.copy(workouts = records.workouts.reversed()), TimerOptions())))!!
        assertEquals(records.workouts, backup.records.workouts)
        assertEquals(setOf(end), backup.records.routines.first().items.map { it.goalSetAt }.toSet())
        app.kill()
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

    @Test
    fun settingsAndRestSurviveARestart() {
        var app = App().also { it.ready() }
        app.store.change {
            it.copy(
                settings = Settings(
                    WeightUnit.Lb, 75, autoRest = false, announceBest = false, theme = ThemeChoice.Dark, textSize = TextSize.Large,
                    plates = Settings().plates + (WeightUnit.Kg to PlateSetup(15.0, 12.5, listOf(20.0, 1.25))),
                ),
                restByExercise = mapOf("e0" to 150, "e3" to 60),
                lastBackupAt = 5,
            )
        }
        app = same(app)
        app.store.change { it.copy(settings = it.settings.copy(plates = Settings().plates + (WeightUnit.Lb to PlateSetup(45.0, null, emptyList()))), restByExercise = it.restByExercise - "e0") }
        app = same(app)
        assertEquals(mapOf("e3" to 60), app.settle().records.restByExercise)
        app.store.change { it.copy(settings = Settings(), restByExercise = emptyMap(), lastBackupAt = null) }
        same(app)
    }

    /** 4단계 앱이 만든 파일을 새 앱에서 엶 */
    @Test
    fun firstVersionFileIsUpgraded() {
        val seed = seed()
        oldVersion(1, seed)
        val old = database.readBytes()
        var app = App().also { it.ready() }
        assertNull(app.settle().problem)
        assertEquals(seed, app.settle().records)
        assertTrue(old.contentEquals(beforeUpgrade().readBytes()))
        app.store.change { it.copy(restByExercise = mapOf("e0" to 200)) }
        app = same(app)
        // 이미 바꾼 파일은 다시 복사하지 않음
        assertTrue(old.contentEquals(beforeUpgrade().readBytes()))
    }

    /** 5단계부터 쓰던 형식. 바꿔 둔 설정이 그대로 남고 새 항목은 기본값 */
    @Test
    fun secondVersionFileIsUpgraded() {
        val before = seed().copy(settings = Settings(WeightUnit.Lb, 45, theme = ThemeChoice.Dark), restByExercise = mapOf("e0" to 200), lastBackupAt = 5)
        oldVersion(2, before)
        val app = App().also { it.ready() }
        assertNull(app.settle().problem)
        assertEquals(before, app.settle().records)
        app.store.change { it.copy(settings = it.settings.copy(realWeight = false)).withWeight(BodyWeight(LocalDate.of(2026, 12, 3), 71.4, WeightUnit.Kg)) }
        same(app)
    }

    @Test
    fun weightsAndHealthSettingsSurviveARestart() {
        var app = App().also { it.ready() }
        val editor = RecordEditor(app.store, app.messages) { clock }
        val day = LocalDate.of(2026, 12, 3)
        fun save(day: LocalDate, value: Double, unit: WeightUnit = WeightUnit.Kg) = assertTrue(runBlocking { editor.saveWeight(BodyWeight(day, value, unit)) })
        save(day, 71.4)
        assertEquals("체중을 기록했습니다", app.messages.current.value!!.text)
        save(day.plusDays(9), 158.0, WeightUnit.Lb)
        save(day, 71.2)
        assertEquals("체중을 수정했습니다", app.messages.current.value!!.text)
        val both = listOf(BodyWeight(day.plusDays(9), 158.0, WeightUnit.Lb), BodyWeight(day, 71.2, WeightUnit.Kg))
        assertEquals(both, app.settle().records.weights)
        editor.deleteWeight(day)
        assertEquals(both.take(1), app.settle().records.weights)
        app.messages.undo()
        assertEquals(both, app.settle().records.weights)
        val health = HealthSettings(on = true, stepGoal = 8000, remindMissed = false, skipped = setOf(3, 9), since = 77, denied = 1)
        app.store.change { it.copy(health = health) }
        app.settle()
        app = same(app)
        assertEquals(health, app.settle().records.health)
        // 모두 지우면 체중과 목표, 닫은 안내도 사라지고 휴대폰의 권한 상태만 남음
        assertTrue(runBlocking { app.store.wipe() })
        assertEquals(Records(health = HealthSettings(since = 77, denied = 1)), app.settle().records)
        same(app)
    }

    @Test
    fun upgradeWaitsUntilTheOldFileCanBeKept() {
        val seed = seed()
        oldVersion(1, seed)
        val old = database.readBytes()
        // 보관할 폴더 자리를 파일이 막고 있으면 공간이 부족할 때처럼 복사에 실패함
        val folder = beforeUpgrade().parentFile!!
        folder.writeText("")
        val app = App().also { it.ready() }
        assertEquals(LoadProblem.Unavailable, app.settle().problem)
        assertTrue(old.contentEquals(database.readBytes()))
        folder.delete()
        assertTrue(runBlocking { app.store.retryLoad() })
        assertEquals(seed, app.settle().records)
        same(app)
    }

    @Test
    fun wipeRemovesRecordsAndEveryKeptFile() {
        oldVersion(2, seed())
        val older = File(context.noBackupFilesDir, "before-2").apply { mkdirs() }
        var app = App().also { it.ready() }
        app.kill()
        checkpoint()
        database.writeBytes(ByteArray(8192) { 7 })
        app = App().also { it.ready() }
        assertEquals(LoadProblem.Damaged, app.settle().problem)
        app.store.change { seed().copy(settings = Settings(WeightUnit.Lb)) }
        app.settle()
        // 지우지 못하면 모두 그대로
        runBlocking { withContext(app.io) { app.sql("CREATE TRIGGER stop BEFORE DELETE ON workout BEGIN SELECT RAISE(ABORT, 'x'); END") } }
        assertFalse(runBlocking { app.store.wipe() })
        assertEquals(seed().workouts, app.settle().records.workouts)
        assertEquals(1, kept().size)
        runBlocking { withContext(app.io) { app.sql("DROP TRIGGER stop") } }
        assertTrue(runBlocking { app.store.wipe() })
        assertNull(app.settle().problem)
        app = same(app)
        assertEquals(Records(), app.settle().records)
        assertEquals(0, kept().size)
        assertFalse(beforeUpgrade().exists())
        assertFalse(older.exists())
    }

    /** 복원 도중 저장하지 못하거나 앱이 꺼져도 지금 기록이 남음 */
    @Test
    fun failedRestoreKeepsTheCurrentRecords() {
        val app = App().also { it.ready() }
        val mine = Records(settings = Settings(restSec = 45), workouts = seed().workouts.take(1))
        app.store.change { mine }
        app.settle()
        fill(app)
        assertFalse(runBlocking { app.store.commit { seed() } })
        assertEquals(mine, app.settle().records)
        val reread = RecordFile(context)
        assertEquals(mine, reread.dao.read())
        reread.close()
        release(app)
        assertTrue(runBlocking { app.store.commit { seed() } })
        same(app)
    }

    private fun beforeUpgrade() = File(context.noBackupFilesDir, "before-3/${RecordFile.NAME}")

    /** 저장소에 남겨 둔 예전 형식으로 만든 파일 */
    private fun oldVersion(version: Int, records: Records) {
        val app = App().also { it.ready() }
        app.store.change { records }
        app.settle()
        app.kill()
        checkpoint()
        val schema = JSONObject(File("schemas/com.setive.core.data.db.RecordDatabase/$version.json").readText()).getJSONObject("database")
        val made = File(database.path + ".v1")
        SQLiteDatabase.openOrCreateDatabase(made, null).use { db ->
            db.execSQL("ATTACH DATABASE '${database.path}' AS new")
            val tables = schema.getJSONArray("entities")
            for (i in 0 until tables.length()) {
                val table = tables.getJSONObject(i)
                val name = table.getString("tableName")
                val fields = table.getJSONArray("fields").let { f -> List(f.length()) { "`" + f.getJSONObject(it).getString("columnName") + "`" } }.joinToString()
                db.execSQL(table.getString("createSql").replace("\${TABLE_NAME}", name))
                val indices = table.optJSONArray("indices")
                for (n in 0 until (indices?.length() ?: 0)) db.execSQL(indices!!.getJSONObject(n).getString("createSql").replace("\${TABLE_NAME}", name))
                db.execSQL("INSERT INTO `$name` ($fields) SELECT $fields FROM new.`$name`")
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.execSQL("DETACH DATABASE new")
            db.version = version
        }
        database.delete()
        assertTrue(made.renameTo(database))
        listOf("-wal", "-shm", "-journal").forEach { File(made.path + it).delete() }
    }

    /** 따로 쌓이는 변경 파일을 본 파일에 합침 */
    private fun checkpoint() {
        SQLiteDatabase.openDatabase(database.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
        }
        listOf("-wal", "-shm").forEach { File(database.path + it).delete() }
    }

    private fun seed() = PrototypeData.records(JSONObject(File(System.getProperty("setive.rules")!!).readText()).getJSONObject("seed"))
}
