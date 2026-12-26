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
data class HealthState(val access: HealthAccess? = null, val data: HealthData = HealthData()) {
    fun isOn(settings: HealthSettings) = settings.on && access?.app == HealthApp.Ready && access.items.isNotEmpty()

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
        // 이번에 읽지 못했으면 앞서 읽은 자료를 그대로 둠
        val data = if (on) source.read(start(from), access.items) ?: now.value.data else HealthData()
        now.value = HealthState(access, data)
        access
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
    }
}
