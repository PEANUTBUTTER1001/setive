package com.setive.core.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.util.Log
import androidx.core.content.edit
import androidx.core.net.toUri
import com.setive.core.domain.AutoBackup
import com.setive.core.domain.AutoBackupState
import com.setive.core.domain.Backup
import com.setive.core.domain.RecordFormat
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import java.io.IOException
import java.security.MessageDigest
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * 새 파일을 끝까지 쓴 뒤에만 예전 파일을 지우므로, 도중에 실패해도 이전 백업이 남음.
 * [io]는 한 번에 한 가지 일만 하는 실행기. 저장과 끄기가 겹치지 않게 모두 여기서 함.
 */
class FolderBackup(
    context: Context,
    private val store: RecordStore,
    private val timer: TimerController,
    private val format: RecordFormat,
    private val clock: Clock,
    io: CoroutineDispatcher,
) : AutoBackup {
    private val files = context.contentResolver
    private val prefs = context.getSharedPreferences("backup", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + io)

    override val state = MutableStateFlow(AutoBackupState(prefs.getString(NAME, null), prefs.getBoolean(FAILED, false)))

    init {
        // 앱을 켰을 때, 운동을 끝냈을 때, 기록 파일 문제가 해결됐을 때. 저장하다 앱이 꺼졌으면 다시 켤 때 이어짐
        scope.launch {
            store.state.map { it is RecordState.Ready && it.problem == null && it.records.active == null }
                .distinctUntilChanged()
                .collect { if (it) saveChanges() }
        }
        // 손상 뒤에 새로 만든 기록이 손상 전에 저장한 오늘 파일을 바꾸지 않게 함
        scope.launch {
            store.state.filter { it is RecordState.Ready && it.problem == LoadProblem.Damaged }.collect { prefs.edit(commit = true) { remove(LAST) } }
        }
    }

    override fun turnOn(folder: String) {
        scope.launch {
            val uri = folder.toUri()
            val before = prefs.getString(FOLDER, null)
            val allowed = attempt("폴더를 계속 쓸 수 있게 하지 못함") { files.takePersistableUriPermission(uri, ACCESS) } != null
            if (before != null && before != folder) release(before)
            val name = attempt("폴더 이름을 읽지 못함") { name(documentIn(uri)) } ?: "고른"
            prefs.edit(commit = true) {
                putString(FOLDER, folder)
                putString(NAME, name)
                remove(FAILED)
                remove(MARK)
            }
            state.value = AutoBackupState(name)
            if (allowed) saveChanges() else fail()
        }
    }

    override fun turnOff(wiped: Boolean) {
        scope.launch {
            prefs.getString(FOLDER, null)?.let(::release)
            prefs.edit(commit = true) {
                remove(FOLDER)
                remove(NAME)
                remove(FAILED)
                // 같은 날 다시 켜면 오늘 파일을 이어서 바꿈
                if (wiped) remove(LAST)
            }
            state.value = AutoBackupState()
        }
    }

    override fun save() {
        scope.launch { saveChanges() }
    }

    private fun release(folder: String) {
        attempt("폴더 권한을 돌려주지 못함") { files.releasePersistableUriPermission(folder.toUri(), ACCESS) }
    }

    private fun saveChanges() {
        val folder = prefs.getString(FOLDER, null)?.toUri() ?: return
        val ready = store.state.value as? RecordState.Ready ?: return
        val records = ready.records
        // 정상 백업이 빈 내용으로 밀려나지 않게 함
        if (ready.problem != null || records.workouts.isEmpty() && records.routines.isEmpty() && records.customExercises.isEmpty()) return
        val alerts = timer.options.value
        val mark = digest(format.write(Backup(0, records, alerts)))
        if (mark == prefs.getString(MARK, null) && !state.value.failed) return
        val now = clock.millis()
        try {
            write(folder, format.write(Backup(now, records, alerts)), mark)
        } catch (error: Exception) {
            Log.w(TAG, "자동 백업을 저장하지 못함", error)
            return fail()
        }
        state.value = state.value.copy(failed = false)
        store.change { it.copy(lastBackupAt = now) }
    }

    private fun fail() {
        prefs.edit(commit = true) { putBoolean(FAILED, true) }
        state.value = state.value.copy(failed = true)
    }

    private fun write(folder: Uri, text: String, mark: String) {
        // 지난번에 쓰다 만 파일
        prefs.getString(WRITING, null)?.let { attempt("쓰다 만 파일을 지우지 못함") { DocumentsContract.deleteDocument(files, it.toUri()) } }
        val today = DateTimeFormatter.BASIC_ISO_DATE.format(LocalDate.now(clock))
        val fileName = "$PREFIX$today.json"
        val last = prefs.getString(LAST, null)
        val file = DocumentsContract.createDocument(files, documentIn(folder), "application/json", fileName) ?: throw IOException("파일을 만들 수 없음")
        prefs.edit(commit = true) { putString(WRITING, file.toString()) }
        try {
            (files.openOutputStream(file, "wt") ?: throw IOException("열 수 없음")).use { it.write(text.toByteArray()) }
        } catch (error: Exception) {
            attempt("쓰다 만 파일을 지우지 못함") { DocumentsContract.deleteDocument(files, file) }
                ?.let { prefs.edit(commit = true) { remove(WRITING) } }
            throw error
        }
        prefs.edit(commit = true) {
            putString(LAST, file.toString())
            putString(MARK, mark)
            remove(WRITING)
            remove(FAILED)
        }
        // 여기부터는 정리. 실패해도 새 백업은 이미 저장됨
        attempt("예전 자동 백업을 정리하지 못함") { cleanUp(folder, file, last?.toUri(), today, fileName) }
    }

    /**
     * 오늘 앞서 저장한 파일은 새 파일로 바꾸고, 자동 백업은 최근 것만 남김.
     * 앱을 다시 설치하기 전에 만든 오늘 파일은 내용이 다를 수 있으므로 바꾸지 않음
     */
    private fun cleanUp(folder: Uri, new: Uri, last: Uri?, today: String, fileName: String) {
        var saved = backups(folder)
        val replaced = saved.find { it.uri == last && it.uri != new && it.date == today }
        if (replaced != null && DocumentsContract.deleteDocument(files, replaced.uri)) saved = saved - replaced
        // 같은 이름이 있어 번호가 붙었던 새 파일은 원래 이름으로 되돌림
        var kept = new
        if (saved.any { it.uri == new && it.name != fileName } && saved.none { it.name == fileName }) {
            attempt("새 파일의 이름을 바꾸지 못함") { DocumentsContract.renameDocument(files, new, fileName) }?.let {
                kept = it
                prefs.edit(commit = true) { putString(LAST, it.toString()) }
            }
        }
        saved.filter { it.uri != new && it.uri != kept }.sortedByDescending { it.date }.drop(KEEP - 1)
            .forEach { old -> attempt("오래된 자동 백업을 지우지 못함") { DocumentsContract.deleteDocument(files, old.uri) } }
    }

    private class SavedFile(val uri: Uri, val name: String, val date: String)

    /** 폴더 안의 자동 백업. 직접 저장한 백업이나 다른 파일은 이름이 달라 들어가지 않음 */
    private fun backups(folder: Uri): List<SavedFile> {
        val inside = DocumentsContract.buildChildDocumentsUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val found = mutableListOf<SavedFile>()
        files.query(inside, arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME), null, null)?.use {
            while (it.moveToNext()) {
                val name = it.getString(1) ?: continue
                val date = OWN_NAME.matchEntire(name)?.groupValues?.get(1) ?: continue
                found += SavedFile(DocumentsContract.buildDocumentUriUsingTree(folder, it.getString(0)), name, date)
            }
        }
        return found
    }

    private fun documentIn(folder: Uri) = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))

    private fun name(document: Uri): String? =
        files.query(document, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }

    private fun digest(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun <T> attempt(problem: String, block: () -> T): T? = try {
        block()
    } catch (error: Exception) {
        Log.w(TAG, problem, error)
        null
    }

    private companion object {
        const val TAG = "FolderBackup"
        const val PREFIX = "Setive-자동백업-"
        const val KEEP = 7

        /** 같은 이름이 있을 때 시스템이 붙이는 번호까지 포함 */
        val OWN_NAME = Regex("""$PREFIX(\d{8})(?:\.json| \(\d+\)\.json|\.json \(\d+\))""")
        const val ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        const val FOLDER = "folder"
        const val NAME = "name"
        const val FAILED = "failed"

        /** 마지막으로 저장한 내용의 요약값 */
        const val MARK = "mark"

        /** 마지막으로 저장한 파일과 쓰고 있는 파일의 주소 */
        const val LAST = "last"
        const val WRITING = "writing"
    }
}
