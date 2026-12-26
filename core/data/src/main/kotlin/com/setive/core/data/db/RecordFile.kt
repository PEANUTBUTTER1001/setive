package com.setive.core.data.db

import android.content.Context
import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteFullException
import android.database.sqlite.SQLiteOutOfMemoryException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import java.io.File
import java.io.IOException

/** 기록 파일 하나와, 손상됐을 때 따로 보관하는 폴더 */
class RecordFile(private val context: Context) {
    private val file get() = context.getDatabasePath(NAME)
    private val kept = File(context.noBackupFilesDir, "damaged")

    /** 저장 형식을 바꾸기 직전의 파일 */
    private val beforeUpgrade = File(context.noBackupFilesDir, BEFORE + RecordDatabase.VERSION)

    /** 사용자가 손상 안내를 닫으면 만들어 두는 표시 */
    private val closed = File(kept, "closed")

    private var open: RecordDatabase? = null

    val dao: RecordDao get() = (open ?: openFile()).records()

    private fun openFile(): RecordDatabase {
        keepBeforeUpgrade()
        return build(NAME).also { open = it }
    }

    /** 옛 형식이면 바꾸기 전에 복사해 둠. 복사할 공간이 없으면 바꾸지 않고 오류를 올려 보냄 */
    private fun keepBeforeUpgrade() {
        if (!file.isFile || file.length() == 0L) return
        val version = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE) { }.use { it.version }
        if (version !in 1 until RecordDatabase.VERSION) return
        beforeUpgrade.mkdirs()
        parts(file).forEach { it.copyTo(File(beforeUpgrade, it.name), overwrite = true) }
    }

    /** 따로 보관한 파일이 있고 안내를 아직 닫지 않음 */
    val hasDamaged get() = newest() != null && !closed.exists()

    /** 손상된 파일을 지우지 않고 옮긴 뒤 새 파일로 시작할 준비 */
    fun setAside() {
        close()
        val target = File(kept, System.currentTimeMillis().toString()).apply { mkdirs() }
        parts(file).forEach { part ->
            // 다른 폴더로 옮기지 못하면 그 자리에 둔 채로 알림
            check(part.renameTo(File(target, part.name))) { "기록 파일을 옮기지 못함" }
        }
        closed.delete()
    }

    /** 따로 보관한 파일 중 가장 최근 것을 읽음. 원본이 바뀌지 않게 복사본을 읽음 */
    fun <T> readDamaged(read: (RecordDao) -> T): T? {
        val folder = newest() ?: return null
        val copy = context.getDatabasePath(COPY)
        parts(copy).forEach { it.delete() }
        parts(File(folder, NAME)).forEach { it.copyTo(File(copy.path + it.name.removePrefix(NAME)), overwrite = true) }
        val database = build(COPY)
        return try {
            read(database.records())
        } finally {
            database.close()
            parts(copy).forEach { it.delete() }
        }
    }

    /** 되찾은 파일. 보관은 하되 다시 안내하지 않음 */
    fun closeDamaged() {
        if (kept.isDirectory) closed.createNewFile()
    }

    /** 따로 보관한 예전 기록까지 모두 지움 */
    fun deleteKept() {
        kept.deleteRecursively()
        // 앞선 버전에서 형식을 바꾸며 남긴 파일도 함께
        context.noBackupFilesDir.listFiles()?.filter { it.name.startsWith(BEFORE) }?.forEach { it.deleteRecursively() }
    }

    fun close() {
        open?.close()
        open = null
    }

    private fun newest() = kept.listFiles()?.filter { it.isDirectory }?.maxByOrNull { it.name }

    private fun parts(database: File) = listOf("", "-wal", "-shm", "-journal").map { File(database.path + it) }.filter { it.exists() }

    private fun build(name: String) = Room.databaseBuilder(context, RecordDatabase::class.java, name)
        // 기본 동작은 손상된 파일을 지움. 지우지 않고 오류를 그대로 올려 보냄
        .openHelperFactory { config ->
            FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(Keep(config.callback)).build(),
            )
        }
        .addMigrations(RecordDatabase.addSettings, RecordDatabase.addWeights)
        .allowMainThreadQueries()
        .build()

    private class Keep(private val room: SupportSQLiteOpenHelper.Callback) : SupportSQLiteOpenHelper.Callback(room.version) {
        override fun onConfigure(db: SupportSQLiteDatabase) = room.onConfigure(db)
        override fun onCreate(db: SupportSQLiteDatabase) = room.onCreate(db)
        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = room.onUpgrade(db, oldVersion, newVersion)
        override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = room.onDowngrade(db, oldVersion, newVersion)
        override fun onOpen(db: SupportSQLiteDatabase) = room.onOpen(db)
        override fun onCorruption(db: SupportSQLiteDatabase) = Unit
    }

    companion object {
        const val NAME = "records.db"
        private const val COPY = "records-check.db"
        private const val BEFORE = "before-"
    }
}

/** 파일은 멀쩡하지만 지금 읽거나 쓸 수 없는 오류. 공간 부족, 입출력 실패 등 */
internal fun isTemporary(error: Throwable): Boolean = generateSequence(error) { it.cause }.any {
    it is SQLiteFullException || it is SQLiteDiskIOException || it is SQLiteCantOpenDatabaseException ||
        it is SQLiteDatabaseLockedException || it is SQLiteOutOfMemoryException || it is IOException
}
