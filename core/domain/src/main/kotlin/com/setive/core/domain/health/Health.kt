package com.setive.core.domain.health

import com.setive.core.domain.Messages
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.ready
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 지금 읽은 연결 상태와 자료. 아직 확인하지 않았으면 비어 있음 */
data class HealthState(
    val access: HealthAccess? = null,
    val data: HealthData = HealthData(),
    /** 지금 허용한 정보를 한 번이라도 읽었는지. 읽지 못한 것과 자료가 없는 것을 구분 */
    val read: Boolean = false,
) {
    fun isOn(settings: HealthSettings) = settings.on && access?.app == HealthApp.Ready && access.items.isNotEmpty()

    /** [day]의 걸음수. 걸음수를 읽었는데 자료가 없으면 0, 읽을 수 없으면 null */
    fun stepsOrZero(day: LocalDate, settings: HealthSettings) =
        if (read && isOn(settings) && HealthItem.Steps in access!!.items) data.steps[day] ?: 0 else null

    /** 앱에서 끄면 읽어 둔 자료도 쓰지 않음 */
    fun shown(settings: HealthSettings) = if (isOn(settings)) data else HealthData()
}

/** 건강 데이터의 연결과 읽기. 읽지 못해도 기록과 타이머에는 영향을 주지 않음 */
class Health(
    private val source: HealthSource,
    private val store: RecordStore,
    private val messages: Messages,
    private val clock: () -> Long,
    private val scope: CoroutineScope,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    private val now = MutableStateFlow(HealthState())
    val state: StateFlow<HealthState> = now
    private val turn = Mutex()

    /** 운동마다 따로 읽은 값. 앱이 켜져 있는 동안만 두고 저장하지 않음 */
    private val details = mutableMapOf<String, WatchDetail>()
    private val splits = mutableMapOf<String, List<Int>>()

    /** 화면에서 쓰는 운동과, 그 가운데 다시 읽지 않아도 되는 것 */
    private val wanted = mutableSetOf<String>()
    private val known = mutableSetOf<String>()

    /** 앱으로 돌아온 뒤 더 읽을 수 있는 운동 수 */
    private var left = AT_MOST

    private val settings get() = store.ready?.records?.health ?: HealthSettings()

    private fun change(block: (HealthSettings) -> HealthSettings) = store.change { it.copy(health = block(it.health)) }

    /** 앱으로 돌아올 때마다. 휴대폰 설정에서 바꾼 권한도 이때 알게 됨 */
    fun refresh() {
        scope.launch { load() }
    }

    fun turnOn() {
        change { it.copy(on = true) }
        refresh()
    }

    fun turnOff() = change { it.copy(on = false) }

    /** 권한 창을 닫은 뒤 */
    fun answered() {
        scope.launch {
            val items = load()?.items ?: return@launch
            if (items.isEmpty()) return@launch change { it.copy(denied = it.denied + 1) }
            if (!settings.on) turnOnNow()
            messages.show(if (state.value.data.last != null) "걸음수와 워치 운동을 표시합니다" else "연결했습니다. 데이터가 들어오면 표시합니다")
        }
    }

    /** 30일보다 전의 기록을 읽는 권한 창을 닫은 뒤. 두 번 거절하면 창이 열리지 않으므로 허용할 곳을 알림 */
    fun answeredHistory() {
        scope.launch {
            val access = load() ?: return@launch
            messages.show(if (access.history) "이전 기록도 표시합니다" else "이전 기록은 설정의 건강 데이터에서 ‘읽을 정보’를 눌러 허용할 수 있습니다")
        }
    }

    /** 홈의 빠뜨린 운동 안내를 닫음 */
    fun skip(startAt: Long) = change { it.copy(skipped = it.skipped + startAt) }

    /** 화면에 나오는 운동의 거리, 칼로리, 심박을 읽음. 읽는 횟수에 제한이 있어 필요한 것만 최근 순으로 */
    fun need(workouts: List<WatchWorkout>) {
        if (wanted.addAll(workouts.map { it.id })) fill()
    }

    /** 운동 하나를 창으로 열 때 1km마다 걸린 시간까지 읽음 */
    fun needSplits(id: String) {
        scope.launch {
            turn.withLock {
                val state = now.value
                val items = state.access?.items.orEmpty()
                val workout = state.data.workouts.firstOrNull { it.id == id && it.type.hasPace } ?: return@launch
                if (HealthItem.Speed !in items || splits[id].orEmpty().isNotEmpty()) return@launch
                // 속도로 계산한 거리를 잰 거리와 견주므로 거리를 먼저 읽음
                val detail = source.details(listOf(workout), items)?.get(id) ?: return@launch
                details[id] = detail
                splits[id] = source.splits(workout.copy(meters = detail.meters)) ?: return@launch
                now.value = state.copy(data = state.data.detailed())
            }
        }
    }

    private fun fill() {
        scope.launch { do { val more = fillSome() } while (more) }
    }

    /** 더 읽을 것이 남았으면 true. 읽지 못하면 다음에 앱으로 돌아올 때 다시 읽음 */
    private suspend fun fillSome(): Boolean = turn.withLock {
        val state = now.value
        val next = state.data.workouts.filter { it.id in wanted && it.id !in known }.sortedByDescending { it.startAt }.take(minOf(AT_ONCE, left))
        if (next.isEmpty()) return@withLock false
        details += source.details(next, state.access?.items.orEmpty()) ?: return@withLock false
        known += next.map { it.id }
        left -= next.size
        now.value = state.copy(data = state.data.detailed())
        true
    }

    private fun HealthData.detailed() = copy(
        workouts = workouts.map { workout ->
            val detail = details[workout.id] ?: WatchDetail()
            workout.copy(
                meters = detail.meters, calories = detail.calories, heartRate = detail.heartRate, maxHeartRate = detail.maxHeartRate,
                splits = splits[workout.id].orEmpty(),
            )
        },
    )

    private suspend fun turnOnNow() {
        change { it.copy(on = true) }
        load()
    }

    private suspend fun load(): HealthAccess? = turn.withLock {
        store.state.map { store.ready }.filterNotNull().first()
        val access = source.access() ?: return@withLock null
        if (access.app == HealthApp.Ready) follow(access.items.isNotEmpty())
        val today = dayOf(clock(), zone())
        // 권한을 거두면 읽을 수 있는 기간도 달라지므로, 다시 연결할 때 새로 정함
        val from = if (access.history) today.minusYears(HISTORY_YEARS) else settings.since?.let { dayOf(it, zone()) } ?: today.minusDays(SHORT_DAYS)
        val on = HealthState(access).isOn(settings)
        // 이번에 읽지 못했으면 앞서 읽은 자료를 그대로 둠. 그 사이 권한을 거둔 정보가 섞여 있으면 두지 않음
        val earlier = now.value.takeIf { access.items.containsAll(it.access?.items.orEmpty()) } ?: HealthState()
        val read = if (on) source.read(start(from), access.items) else HealthData()
        // 새로 허용한 정보는 아직 읽지 못한 것으로 봄
        val wasRead = on && (read != null || earlier.read && access.items == earlier.access?.items)
        if (access.items != now.value.access?.items) forget()
        if (read != null) {
            // 끝난 지 얼마 되지 않은 운동은 심박이나 거리가 나중에 들어오기도 함
            known -= read.workouts.filter { it.endAt > clock() - SETTLED_MS }.map { it.id }.toSet()
            wanted += doubled(read.workouts)
        }
        now.value = HealthState(access, read?.detailed() ?: earlier.data, wasRead)
        left = AT_MOST
        fill()
        access
    }

    private fun forget() {
        details.clear()
        splits.clear()
        known.clear()
    }

    /** 휴대폰의 권한에 맞춰 켜고 끔. 거절한 뒤 휴대폰 설정에서 허용했으면 켜려던 것으로 봄 */
    private fun follow(allowed: Boolean) = settings.let { old ->
        val next = when {
            !allowed -> old.copy(on = false, since = null)
            else -> old.copy(on = old.on || old.denied > 0, denied = 0, since = old.since ?: start(dayOf(clock(), zone()).minusDays(SHORT_DAYS)))
        }
        if (next != old) change { it.copy(on = next.on, since = next.since, denied = next.denied) }
    }

    private fun start(day: LocalDate) = day.atStartOfDay(zone()).toInstant().toEpochMilli()

    private companion object {
        const val SHORT_DAYS = 30L
        const val HISTORY_YEARS = 3L
        const val SETTLED_MS = 86_400_000L

        /** 한 번에 읽는 운동 수 */
        const val AT_ONCE = 10
        const val AT_MOST = 300
    }
}
