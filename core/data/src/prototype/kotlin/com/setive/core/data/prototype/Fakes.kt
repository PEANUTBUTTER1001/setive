package com.setive.core.data.prototype

import com.setive.core.domain.AutoBackup
import com.setive.core.domain.AutoBackupState
import com.setive.core.domain.health.HealthAccess
import com.setive.core.domain.health.HealthApp
import com.setive.core.domain.health.HealthData
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.health.HealthSource
import com.setive.core.domain.health.WatchDetail
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.timer.RestLabel
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.Library
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.Records
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** 메모리에만 두는 기록. [failing]이면 저장에 실패한 것처럼 동작 */
class MemoryRecords(records: Records, private val library: Library, problem: LoadProblem? = null) : RecordStore {
    var failing = false
    override val state = MutableStateFlow<RecordState>(ready(records).copy(problem = problem))

    private fun ready(records: Records) = RecordState.Ready(records, Exercises(records.customExercises + library.exercises))

    override fun change(block: (Records) -> Records) =
        state.update { ready(block((it as RecordState.Ready).records)).copy(saveFailed = failing, problem = it.problem) }

    override suspend fun commit(block: (Records) -> Records): Boolean {
        if (failing) state.update { (it as RecordState.Ready).copy(saveFailed = true) } else change(block)
        return !failing
    }

    override suspend fun wipe() = commit { it.wiped() }
    override suspend fun retrySave() = commit { it }
    override suspend fun retryLoad() = false
    override fun closeProblem() = state.update { (it as RecordState.Ready).copy(problem = null) }
}

/** 폴더에 쓰지 않고 상태만 바뀌는 자동 백업 */
class MemoryAutoBackup(state: AutoBackupState = AutoBackupState()) : AutoBackup {
    override val state = MutableStateFlow(state)
    var forgotten = false
        private set

    override fun turnOn(folder: String) {
        state.value = AutoBackupState(folder)
    }

    override fun turnOff(wiped: Boolean) {
        state.value = AutoBackupState()
        forgotten = wiped
    }

    override fun save() = Unit
}

/** 알람과 알림 없이 상태만 바뀌는 타이머 */
class MemoryTimer(private val clock: () -> Long) : TimerController {
    override val timer = MutableStateFlow<RestTimer?>(null)
    override val options = MutableStateFlow(TimerOptions())
    private var last = 0L

    override fun now() = clock()
    override fun start(sec: Int, rest: RestLabel?, agoMs: Long) {
        timer.value = RestTimer.start(++last, sec, now() - agoMs, rest)
    }

    override fun startTimed(sec: Int, set: RestLabel) {
        timer.value = RestTimer.start(++last, sec, now(), set, timed = true, prepareSec = options.value.prepareSec)
    }

    /** 시각이 지났으면 끝냄 */
    fun expire() = timer.update { if (it?.isLive == true && it.leftMs(now()) == 0L) it.over() else it }

    override fun pause() = timer.update { it?.pause(now()) }
    override fun resume() = timer.update { it?.resume(now()) }
    override fun adjust(deltaSec: Int) = timer.update { it?.adjust(deltaSec, now()) ?: if (it?.timed == true) it else it?.over() }
    override fun reset() = timer.update { it?.reset() }
    override fun restart() = timer.value.let { if (it?.timed == true) startTimed(it.initialSec, it.rest!!) else if (it != null) start(it.initialSec, it.rest) }
    override fun end() = timer.update { null }
    override fun relabel(rest: RestLabel) = timer.update { if (it?.rest == null) it else it.copy(rest = rest) }
    override fun restore(timer: RestTimer) = this.timer.update { if (it == null || it.id == timer.id) timer else it }
    override fun dismissWindow() = Unit
    override fun allowWindow() = Unit
    override fun updateOptions(change: (TimerOptions) -> TimerOptions) = options.update(change)
    override fun playSound() = Unit
    override fun setAppVisible(visible: Boolean) = Unit
    override fun refresh() = Unit
}

/** 정해 둔 상태와 자료를 돌려주는 건강 데이터 */
class MemoryHealth(var access: HealthAccess? = HealthAccess(HealthApp.Missing), var data: HealthData? = HealthData()) : HealthSource {
    /** 마지막으로 읽은 범위 */
    var asked: Pair<Long, Set<HealthItem>>? = null
        private set

    override suspend fun access() = access

    /** 운동마다 값을 읽은 순서 */
    val detailed = mutableListOf<String>()

    /** 운동은 읽히지만 거리, 칼로리, 심박은 읽지 못하는 때 */
    var detailsFail = false

    override suspend fun read(from: Long, items: Set<HealthItem>): HealthData? {
        asked = from to items
        return data?.let { all -> all.copy(workouts = all.workouts.map { WatchWorkout(it.id, it.type, it.startAt, it.endAt, it.app, oxygen = it.oxygen) }) }
    }

    override suspend fun details(workouts: List<WatchWorkout>, items: Set<HealthItem>): Map<String, WatchDetail>? {
        if (detailsFail) return null
        detailed += workouts.map { it.id }
        return workouts.associate { it.id to whole(it).run { WatchDetail(meters, calories, heartRate, maxHeartRate) } }
    }

    override suspend fun splits(workout: WatchWorkout) = if (detailsFail) null else whole(workout).splits

    private fun whole(workout: WatchWorkout) = data!!.workouts.first { it.id == workout.id }
}
