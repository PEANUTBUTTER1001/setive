package com.setive.core.data

import android.content.Context
import com.setive.core.data.db.RecordFile
import com.setive.core.data.timer.SavedTimerStorage
import com.setive.core.domain.AutoBackup
import com.setive.core.domain.Messages
import com.setive.core.domain.RecordFormat
import com.setive.core.domain.health.Health
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerStorage
import com.setive.core.domain.workout.Library
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.WorkoutSession
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** 앱에 들어 있는 종목과 기본 루틴 */
fun builtInLibrary(): Library = catalog().let { Library(it, starters(it)) }

@Module
@InstallIn(SingletonComponent::class)
internal object DataModule {
    @Provides
    @Singleton
    fun library(): Library = builtInLibrary()

    @Provides
    @Singleton
    fun records(@ApplicationContext context: Context, library: Library): RecordStore =
        SavedRecords(RecordFile(context), library, Dispatchers.IO.limitedParallelism(1))

    @Provides
    fun format(library: Library): RecordFormat = BackupJson(library.exercises)

    @Provides
    @Singleton
    fun autoBackup(@ApplicationContext context: Context, store: RecordStore, timer: TimerController, format: RecordFormat, clock: Clock): AutoBackup =
        FolderBackup(context, store, timer, format, clock, Dispatchers.IO.limitedParallelism(1))

    @Provides
    @Singleton
    fun messages() = Messages()

    @Provides
    @Singleton
    fun session(store: RecordStore, timer: TimerController, messages: Messages, clock: Clock) = WorkoutSession(store, timer, messages, clock::millis)

    @Provides
    @Singleton
    fun health(@ApplicationContext context: Context, store: RecordStore, messages: Messages, clock: Clock) =
        Health(HealthConnectSource(context, clock, Dispatchers.IO), store, messages, clock::millis, CoroutineScope(SupervisorJob() + Dispatchers.Main))

    /** 운동 시각에 쓰는 시계. 타이머는 기기를 켠 뒤 흐른 시간을 따로 씀 */
    @Provides
    fun clock(): Clock = Clock.systemDefaultZone()

    @Provides
    fun timerStorage(storage: SavedTimerStorage): TimerStorage = storage
}
