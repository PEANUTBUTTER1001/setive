package com.setive.feature.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.setive.core.domain.Messages
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerPermissions
import com.setive.core.domain.workout.CheckResult
import com.setive.core.domain.workout.GoalChange
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.anyDone
import com.setive.core.domain.workout.changeSettings
import com.setive.core.domain.workout.doneCount
import com.setive.core.domain.workout.goalChanges
import com.setive.core.domain.workout.item
import com.setive.core.domain.workout.lateFinish
import com.setive.core.domain.workout.mainCount
import com.setive.core.domain.workout.next
import com.setive.core.domain.workout.ready
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.startFree
import com.setive.core.domain.workout.startRoutine
import com.setive.core.domain.workout.weightText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 알림 권한을 묻고 나서 이어 할 일 */
sealed interface Start {
    data class Routine(val id: String) : Start
    data object Free : Start
    data class Timer(val sec: Int) : Start
    data object Rest : Start

    /** 지난 운동과 같은 구성 */
    data class Repeat(val workoutId: String) : Start

    /** 새 운동을 시작하는 일인지 */
    val isWorkout get() = this is Routine || this is Free || this is Repeat
}

/** 화면 아래에서 올라오는 창 */
sealed interface WorkoutSheet {
    data object AskNotification : WorkoutSheet

    /** 다른 운동이 진행 중 */
    data class Busy(val start: Start, val lateAt: Long? = null) : WorkoutSheet

    /** 세트 휴식 중에 따로 타이머를 켬 */
    data class NewTimer(val sec: Int) : WorkoutSheet

    /** 따로 켠 타이머가 도는 중에 세트를 완료 */
    data class StartRest(val itemId: String, val setId: String) : WorkoutSheet
    data class SetMenu(val itemId: String, val setId: String) : WorkoutSheet
    data class ItemMenu(val itemId: String) : WorkoutSheet
    data object WorkoutMenu : WorkoutSheet
    data class RestTime(val itemId: String) : WorkoutSheet

    /** [itemId]가 없으면 운동 전체의 메모 */
    data class Note(val itemId: String?) : WorkoutSheet
    data class Plates(val itemId: String, val setId: String, val weight: String) : WorkoutSheet
    data class Finish(
        val done: Int,
        val left: Int,
        val anyLeft: Boolean,
        val changes: List<GoalChange>,
        val chosen: Set<String> = emptySet(),
        /** 종료를 잊었을 때 마지막 세트를 완료한 시각 */
        val lateAt: Long? = null,
    ) : WorkoutSheet

    /** 완료한 세트 없이 종료 */
    data object FinishEmpty : WorkoutSheet
    data object Discard : WorkoutSheet
}

/** 화면을 옮겨야 하는 일 */
sealed interface WorkoutEvent {
    data object OpenWorkout : WorkoutEvent
    data object OpenTimer : WorkoutEvent
    data object OpenHome : WorkoutEvent
    data class Finished(val workoutId: String) : WorkoutEvent
}

/** 화면이 휴대폰에 부탁하는 일 */
class PhoneActions(
    /** 시스템의 알림 권한 창을 띄움. 답을 받으면 [WorkoutViewModel.proceed]를 호출 */
    val askNotification: () -> Unit = {},
    val openNotificationSettings: () -> Unit = {},
    val openAlarmSettings: () -> Unit = {},
    val openSmallWindow: () -> Unit = {},
)

enum class Hint { Notification, Alarm }

/** 홈, 운동 진행, 타이머가 함께 쓰는 상태 */
@HiltViewModel
class WorkoutViewModel @Inject constructor(
    private val store: RecordStore,
    val timer: TimerController,
    val messages: Messages,
    val clock: Clock,
    private val saved: SavedStateHandle,
) : ViewModel() {
    val session = WorkoutSession(store, timer, messages, clock::millis)
    val records = store.state
    val settings = store.state.map { store.settings }.stateIn(viewModelScope, SharingStarted.Eagerly, store.settings)
    val sheet = MutableStateFlow<WorkoutSheet?>(null)
    val permissions = MutableStateFlow(TimerPermissions())

    /** 앱을 켜 둔 동안 닫아 둔 안내 */
    val closedHints = MutableStateFlow(emptySet<Hint>())

    /** 타이머 화면에서 마지막으로 고른 시간 */
    val pickedSec = MutableStateFlow<Int?>(null)

    private val eventQueue = Channel<WorkoutEvent>(Channel.BUFFERED)
    val events = eventQueue.receiveAsFlow()

    private var finishing = false
    private val active get() = store.ready?.records?.active

    init {
        session.openItem.value = saved[OPEN_ITEM]
        viewModelScope.launch { session.openItem.collect { saved[OPEN_ITEM] = it } }
        viewModelScope.launch {
            // 앱을 다시 열었거나 기록을 되찾았으면 할 차례인 종목을 펼침
            store.state.filterIsInstance<RecordState.Ready>().collect { state ->
                val workout = state.records.active ?: return@collect
                if (workout.items.isNotEmpty() && workout.item(session.openItem.value) == null) {
                    session.openItem.value = (workout.next()?.item ?: workout.items.first()).id
                }
            }
        }
    }

    // 시작

    fun request(start: Start) {
        val starting = start.isWorkout
        val rest = timer.timer.value?.let { it.isLive && it.rest != null } == true
        when {
            starting && active != null -> sheet.value = WorkoutSheet.Busy(start, active?.lateFinish(clock.millis()))
            start is Start.Timer && rest -> sheet.value = WorkoutSheet.NewTimer(start.sec)
            else -> askThen(start)
        }
    }

    private fun askThen(start: Start) {
        if (!permissions.value.canAskNotification) return perform(start)
        saved[PENDING] = start.text
        sheet.value = WorkoutSheet.AskNotification
    }

    fun askNotification() {
        saved[PENDING] = null
        sheet.value = WorkoutSheet.AskNotification
    }

    fun answerNotification(allow: Boolean, phone: PhoneActions) {
        sheet.value = null
        timer.updateOptions { it.copy(notificationAsked = true) }
        permissions.update { it.copy(canAskNotification = false) }
        if (allow) phone.askNotification() else proceed()
    }

    /** 알림 권한을 묻느라 미뤄 둔 일을 이어서 함 */
    fun proceed() {
        val start = saved.get<String>(PENDING)?.let(::startOf)
        saved[PENDING] = null
        start?.let(::perform)
    }

    private fun perform(start: Start) {
        when (start) {
            is Start.Routine -> session.startRoutine(start.id)
            Start.Free -> session.startFree()
            is Start.Repeat -> session.repeat(start.workoutId)
            is Start.Timer -> timer.start(start.sec)
            Start.Rest -> session.startRest()
        }
        when (start) {
            is Start.Routine, Start.Free, is Start.Repeat -> send(WorkoutEvent.OpenWorkout)
            is Start.Timer -> send(WorkoutEvent.OpenTimer)
            Start.Rest -> Unit
        }
    }

    fun startNewTimer(sec: Int) {
        sheet.value = null
        perform(Start.Timer(sec))
    }

    fun resume() {
        sheet.value = null
        send(WorkoutEvent.OpenWorkout)
    }

    /** 진행 중인 운동을 [endAt]이나 지금 끝낸 것으로 저장하거나 버리고 새로 시작 */
    fun replaceWith(start: Start, endAt: Long? = null) {
        sheet.value = null
        val workout = active ?: return askThen(start)
        if (!workout.anyDone) {
            session.discard(undo = false)
            return askThen(start)
        }
        if (session.showBrokenSet()) return send(WorkoutEvent.OpenWorkout)
        once { if (session.finish(endAt = endAt) != null) askThen(start) }
    }

    // 진행

    fun check(itemId: String, setId: String): CheckResult =
        session.check(itemId, setId).also { if (it == CheckResult.AskRest) sheet.value = WorkoutSheet.StartRest(itemId, setId) }

    fun openPlates(itemId: String) {
        val item = active?.item(itemId) ?: return
        val set = item.sets.firstOrNull { !it.done } ?: item.sets.lastOrNull() ?: return
        sheet.value = WorkoutSheet.Plates(itemId, set.id, set.weightText(settings.value.unit))
    }

    fun setSmithBar(weight: Double?) = store.changeSettings { all -> all.withPlates(all.unit) { it.copy(smithBar = weight) } }

    /** 알림을 눌러 들어옴. 세트 휴식이면 쉬던 종목을, 따로 켠 타이머면 타이머를 보여 줌 */
    fun openFromNotification(rest: Boolean) {
        if (!rest) return send(WorkoutEvent.OpenTimer)
        viewModelScope.launch {
            store.state.first { it is RecordState.Ready }
            if (active == null) return@launch
            session.openResting()
            send(WorkoutEvent.OpenWorkout)
        }
    }

    // 종료

    fun requestFinish() {
        val state = store.ready ?: return
        val workout = state.records.active ?: return
        if (!workout.anyDone) {
            sheet.value = WorkoutSheet.FinishEmpty
        } else if (!session.showBrokenSet()) {
            val routine = state.records.routines.firstOrNull { it.id == workout.routineId }
            sheet.value = WorkoutSheet.Finish(
                done = workout.doneCount,
                left = workout.mainCount - workout.doneCount,
                anyLeft = workout.items.any { item -> item.sets.any { !it.done } },
                changes = routine?.let { goalChanges(workout, it, state.exercises, settings.value.unit) }.orEmpty(),
                lateAt = workout.lateFinish(clock.millis()),
            )
        }
    }

    fun finish(newGoals: Set<String>, endAt: Long? = null) = once {
        val done = session.finish(newGoals, endAt)
        sheet.value = null
        if (done != null) send(WorkoutEvent.Finished(done.id))
    }

    fun discard(undo: Boolean) {
        sheet.value = null
        session.discard(undo)
        send(WorkoutEvent.OpenHome)
    }

    /** 저장하는 동안 다시 눌러도 한 번만 */
    private fun once(block: suspend () -> Unit) {
        if (finishing) return
        finishing = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                finishing = false
            }
        }
    }

    private fun send(event: WorkoutEvent) {
        eventQueue.trySend(event)
    }

    private companion object {
        const val OPEN_ITEM = "open_item"
        const val PENDING = "pending_start"
    }
}

/** 앱이 정리됐다가 돌아와도 이어서 하도록 글자로 보관 */
private val Start.text
    get() = when (this) {
        is Start.Routine -> "routine:$id"
        Start.Free -> "free"
        is Start.Repeat -> "repeat:$workoutId"
        is Start.Timer -> "timer:$sec"
        Start.Rest -> "rest"
    }

private fun startOf(text: String): Start = when (text.substringBefore(':')) {
    "routine" -> Start.Routine(text.substringAfter(':'))
    "repeat" -> Start.Repeat(text.substringAfter(':'))
    "timer" -> Start.Timer(text.substringAfter(':').toIntOrNull() ?: RestTimer.DEFAULT_SEC)
    "rest" -> Start.Rest
    else -> Start.Free
}
