package com.setive.core.data

import android.content.Context
import com.setive.core.data.db.RecordFile
import com.setive.core.data.timer.SavedTimerStorage
import com.setive.core.domain.Messages
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.settings.SettingsStore
import com.setive.core.domain.timer.TimerStorage
import com.setive.core.domain.workout.Library
import com.setive.core.domain.workout.RecordStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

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

    /** 설정 화면을 만들기 전까지는 기본값으로 시작하고, 고친 값은 앱이 켜져 있는 동안만 유지 */
    @Provides
    @Singleton
    fun settings(): SettingsStore = object : SettingsStore {
        override val settings = MutableStateFlow(Settings())
        override fun update(change: (Settings) -> Settings) = settings.update(change)
    }

    @Provides
    @Singleton
    fun messages() = Messages()

    /** 운동 시각에 쓰는 시계. 타이머는 기기를 켠 뒤 흐른 시간을 따로 씀 */
    @Provides
    fun clock(): Clock = Clock.systemDefaultZone()

    @Provides
    fun timerStorage(storage: SavedTimerStorage): TimerStorage = storage
}
