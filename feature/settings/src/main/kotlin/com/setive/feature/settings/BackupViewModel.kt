package com.setive.feature.settings

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.compose.foundation.layout.size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.setive.core.domain.AutoBackup
import com.setive.core.domain.Backup
import com.setive.core.domain.Messages
import com.setive.core.domain.RecordFormat
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.change
import com.setive.core.domain.workout.ready
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface BackupSheet {
    data class Restore(val backup: Backup) : BackupSheet
    data object Unreadable : BackupSheet
    data object RestoreFailed : BackupSheet
    data object Wipe : BackupSheet
}

enum class BackupEvent { Restored, Wiped }

/** 백업 파일 저장과 복원, 모든 기록 삭제. 파일을 고르는 창이 떠 있는 동안 화면이 다시 만들어져도 이어짐 */
@HiltViewModel
class BackupViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val store: RecordStore,
    private val timer: TimerController,
    private val format: RecordFormat,
    private val messages: Messages,
    private val clock: Clock,
    val auto: AutoBackup,
) : ViewModel() {
    private val files = context.contentResolver
    val sheet = MutableStateFlow<BackupSheet?>(null)

    private val eventQueue = Channel<BackupEvent>(Channel.BUFFERED)
    val events = eventQueue.receiveAsFlow()

    /** 복원하거나 지우는 중에 한 번 더 누른 것을 무시 */
    private var working = false

    val fileName get() = "Setive-백업-${DateTimeFormatter.BASIC_ISO_DATE.format(LocalDate.now(clock))}.json"

    /** 기록 파일을 열지 못한 동안에는 빈 백업이 만들어지므로 막음 */
    fun canSave(): Boolean {
        val open = store.ready?.problem != LoadProblem.Unavailable
        if (!open) messages.show("기록을 불러온 뒤에 저장할 수 있습니다")
        return open
    }

    fun save(file: Uri) {
        viewModelScope.launch {
            val records = store.state.filterIsInstance<RecordState.Ready>().first().records
            // 파일을 고르는 동안 앱이 정리됐다가 기록을 열지 못한 채 돌아왔을 수 있음
            if (!canSave()) return@launch withContext(Dispatchers.IO) { delete(file) }
            val now = clock.millis()
            val saved = withContext(Dispatchers.IO) { write(file, format.write(Backup(now, records, timer.options.value))) }
            if (saved) store.change { it.copy(lastBackupAt = now) }
            messages.show(if (saved) "백업 파일을 저장했습니다" else "백업 파일을 저장하지 못했습니다")
        }
    }

    private fun write(file: Uri, text: String): Boolean = try {
        (files.openOutputStream(file, "wt") ?: throw IOException("열 수 없음")).use { it.write(text.toByteArray()) }
        true
    } catch (error: Exception) {
        Log.w(TAG, "백업 파일을 쓰지 못함", error)
        delete(file)
        false
    }

    /** 쓰다 만 파일을 백업으로 착각하지 않게 지움. 지울 수 없는 저장소면 그대로 둠 */
    private fun delete(file: Uri) {
        runCatching { DocumentsContract.deleteDocument(files, file) }
    }

    fun open(file: Uri) {
        viewModelScope.launch {
            store.state.filterIsInstance<RecordState.Ready>().first()
            val backup = withContext(Dispatchers.IO) { read(file)?.let(format::read) }
            sheet.value = if (backup == null) BackupSheet.Unreadable else BackupSheet.Restore(backup)
        }
    }

    private fun read(file: Uri): String? = try {
        files.openInputStream(file)?.use { input ->
            // 백업이 아닌 큰 파일을 골라도 메모리가 모자라지 않게 함
            input.readNBytesUpTo(MAX_BYTES + 1).takeIf { it.size <= MAX_BYTES }?.decodeToString()?.removePrefix("\uFEFF")
        }
    } catch (error: Exception) {
        Log.w(TAG, "백업 파일을 읽지 못함", error)
        null
    }

    fun restore(backup: Backup) = work {
        // 기록 파일을 열지 못한 상태였다면 먼저 다시 엶
        if (store.ready?.problem == LoadProblem.Unavailable) store.retryLoad()
        val done = store.commit { backup.records.copy(active = null, lastBackupAt = it.lastBackupAt) }
        sheet.value = if (done) null else BackupSheet.RestoreFailed
        if (!done) return@work
        timer.end()
        timer.updateOptions { backup.alerts.copy(notificationAsked = it.notificationAsked) }
        messages.show("백업에서 복원했습니다")
        eventQueue.trySend(BackupEvent.Restored)
    }

    fun wipe() = work {
        sheet.value = null
        if (!store.wipe()) return@work messages.show("기록을 삭제하지 못했습니다")
        auto.turnOff(wiped = true)
        timer.end()
        timer.updateOptions { TimerOptions(notificationAsked = it.notificationAsked) }
        messages.show("모든 기록을 삭제했습니다")
        eventQueue.trySend(BackupEvent.Wiped)
    }

    private fun work(block: suspend () -> Unit) {
        if (working) return
        working = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                working = false
            }
        }
    }

    private companion object {
        const val TAG = "Backup"
        const val MAX_BYTES = 64 * 1024 * 1024
    }
}

/** API 33부터 있는 readNBytes와 같음 */
private fun java.io.InputStream.readNBytesUpTo(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (out.size() < limit) {
        val count = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (count < 0) break
        out.write(buffer, 0, count)
    }
    return out.toByteArray()
}
