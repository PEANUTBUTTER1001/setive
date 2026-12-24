package com.setive.core.data.prototype

import com.setive.core.domain.settings.Settings
import com.setive.core.domain.settings.SettingsStore
import com.setive.core.domain.timer.RestLabel
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.Library
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.Records
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** 메모리에만 두는 기록. [failing]이면 저장에 실패한 것처럼 동작 */
class MemoryRecords(records: Records, private val library: Library) : RecordStore {
    var failing = false
    override val state = MutableStateFlow<RecordState>(ready(records))

    private fun ready(records: Records) = RecordState.Ready(records, Exercises(records.customExercises + library.exercises))

    override fun change(block: (Records) -> Records) =
        state.update { ready(block((it as RecordState.Ready).records)).copy(saveFailed = failing, problem = it.problem) }

    override suspend fun commit(block: (Records) -> Records): Boolean {
        if (failing) state.update { (it as RecordState.Ready).copy(saveFailed = true) } else change(block)
        return !failing
    }

    override suspend fun retrySave() = commit { it }
    override suspend fun retryLoad() = false
    override fun closeProblem() = state.update { (it as RecordState.Ready).copy(problem = null) }
}

class FixedSettings(settings: Settings = Settings()) : SettingsStore {
    override val settings = MutableStateFlow(settings)
    override fun update(change: (Settings) -> Settings) = settings.update(change)
}

/** 알람과 알림 없이 상태만 바뀌는 타이머 */
class MemoryTimer(private val clock: () -> Long) : TimerController {
    override val timer = MutableStateFlow<RestTimer?>(null)
    override val options = MutableStateFlow(TimerOptions())
    private var last = 0L

    override fun now() = clock()
    override fun start(sec: Int, rest: RestLabel?) {
        timer.value = RestTimer.start(++last, sec, now(), rest)
    }

    override fun pause() = timer.update { it?.pause(now()) }
    override fun resume() = timer.update { it?.resume(now()) }
    override fun adjust(deltaSec: Int) = timer.update { it?.adjust(deltaSec, now()) ?: it?.over() }
    override fun reset() = timer.update { it?.reset() }
    override fun restart() = timer.value.let { if (it != null) start(it.initialSec, it.rest) }
    override fun end() = timer.update { null }
    override fun relabel(rest: RestLabel) = timer.update { if (it?.rest == null) it else it.copy(rest = rest) }
    override fun restore(timer: RestTimer) = this.timer.update { if (it == null || it.id == timer.id) timer else it }
    override fun dismissWindow() = Unit
    override fun allowWindow() = Unit
    override fun updateOptions(change: (TimerOptions) -> TimerOptions) = options.update(change)
    override fun setAppVisible(visible: Boolean) = Unit
    override fun refresh() = Unit
}
