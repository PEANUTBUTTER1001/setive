package com.setive.core.data

import android.database.sqlite.SQLiteDatabaseCorruptException
import android.util.Log
import com.setive.core.data.db.RecordFile
import com.setive.core.data.db.isTemporary
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.Library
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.Records
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 화면은 메모리의 값을 보고, 바뀐 값은 순서대로 하나씩 파일에 쓴다.
 * [io]는 한 번에 한 가지 일만 하는 실행기. [saved]와 [file]은 [io]에서만 만진다.
 */
class SavedRecords(
    private val file: RecordFile,
    private val library: Library,
    private val io: CoroutineDispatcher,
) : RecordStore {
    private val scope = CoroutineScope(SupervisorJob() + io)

    /** 파일에 들어 있는 값. 파일을 읽지 못했으면 null이고 그동안은 쓰지 않음 */
    private var saved: Records? = null

    override val state = MutableStateFlow<RecordState>(RecordState.Loading)

    init {
        scope.launch { load() }
    }

    private fun load() {
        try {
            val records = try {
                file.dao.read()
            } catch (error: Exception) {
                if (isTemporary(error)) throw error
                Log.w(TAG, "기록 파일을 읽지 못해 따로 보관", error)
                file.setAside()
                file.dao.read()
            }
            saved = records
            publish(records, if (file.hasDamaged) LoadProblem.Damaged else null)
        } catch (error: Exception) {
            Log.w(TAG, "기록 파일을 열지 못함", error)
            file.close()
            publish(Records(), LoadProblem.Unavailable)
        }
    }

    /** 읽는 동안 화면에서 바꾼 내용이 있으면 합침 */
    private fun publish(found: Records, problem: LoadProblem?) {
        state.update { now ->
            val records = if (now is RecordState.Ready) now.records.mergedWith(found) else found
            RecordState.Ready(records, exercises(records), saveFailed = false, problem = problem)
        }
        save()
    }

    private fun exercises(records: Records) = Exercises(records.customExercises + library.exercises)

    override fun change(block: (Records) -> Records) {
        show(block)
        scope.launch { save() }
    }

    private fun show(block: (Records) -> Records) = state.update { now ->
        if (now !is RecordState.Ready) return
        val next = block(now.records)
        now.copy(
            records = next,
            exercises = if (next.customExercises == now.records.customExercises) now.exercises else exercises(next),
        )
    }

    override suspend fun commit(block: (Records) -> Records): Boolean = withContext(io) {
        val now = state.value as? RecordState.Ready ?: return@withContext false
        val next = block(now.records)
        if (!write(next)) return@withContext false
        // 쓰는 사이에 화면에서 바꾼 내용이 있으면 그 위에 다시 적용
        state.update { if (it is RecordState.Ready) it.copy(records = if (it.records === now.records) next else block(it.records)) else it }
        save()
        true
    }

    override suspend fun retrySave(): Boolean = withContext(io) {
        if (saved == null) load()
        save()
    }

    override suspend fun retryLoad(): Boolean = withContext(io) {
        when ((state.value as? RecordState.Ready)?.problem) {
            LoadProblem.Unavailable -> load()
            LoadProblem.Damaged -> try {
                file.readDamaged { it.read() }?.let { found ->
                    show { it.mergedWith(found) }
                    if (save()) closeDamaged()
                }
            } catch (error: Exception) {
                Log.w(TAG, "보관한 기록 파일을 읽지 못함", error)
            }
            null -> Unit
        }
        (state.value as? RecordState.Ready)?.problem == null
    }

    override suspend fun wipe(): Boolean = withContext(io) {
        if (saved == null) load()
        if (saved == null || !commit { Records() }) return@withContext false
        file.deleteKept()
        state.update { if (it is RecordState.Ready) it.copy(problem = null) else it }
        true
    }

    override fun closeProblem() {
        scope.launch { closeDamaged() }
    }

    private fun closeDamaged() {
        file.closeDamaged()
        state.update { if (it is RecordState.Ready) it.copy(problem = null) else it }
    }

    private fun save(): Boolean = (state.value as? RecordState.Ready)?.let { write(it.records) } ?: false

    private fun write(next: Records): Boolean {
        val done = try {
            val before = saved
            when {
                before == null -> next == Records()
                before == next -> true
                else -> {
                    file.dao.write(before, next)
                    saved = next
                    true
                }
            }
        } catch (error: Exception) {
            Log.w(TAG, "기록을 저장하지 못함", error)
            error.isCorrupt() && rewrite(next)
        }
        state.update { if (it is RecordState.Ready) it.copy(saveFailed = !done) else it }
        return done
    }

    /** 쓰는 중에 손상을 발견하면 파일을 따로 보관하고, 화면에 있는 전체 내용을 새 파일에 씀 */
    private fun rewrite(next: Records): Boolean = try {
        file.setAside()
        saved = Records()
        file.dao.write(Records(), next)
        saved = next
        file.closeDamaged()
        true
    } catch (error: Exception) {
        Log.w(TAG, "새 기록 파일을 만들지 못함", error)
        false
    }

    private fun Throwable.isCorrupt() = generateSequence(this) { it.cause }.any { it is SQLiteDatabaseCorruptException }

    private companion object {
        const val TAG = "SavedRecords"
    }
}
