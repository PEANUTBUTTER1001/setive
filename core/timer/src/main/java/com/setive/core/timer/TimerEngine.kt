package com.setive.core.timer

import android.os.SystemClock
import com.setive.core.domain.timer.RestLabel
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.TimerStorage
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * 타이머의 유일한 상태 보관소. 바뀔 때마다 저장하고 알람·알림을 맞춘다.
 * 화면, 알림 버튼, 알람 수신이 모두 메인 스레드에서 호출하므로 종료 처리는 한 번만 일어난다.
 */
@Singleton
class TimerEngine @Inject constructor(
    private val store: TimerStorage,
    private val alarm: TimerAlarm,
    private val notifier: TimerNotifier,
) : TimerController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var countdown: Job? = null
    private var appVisible = false

    override val timer = MutableStateFlow(store.load(now(), System.currentTimeMillis()))
    override val options = MutableStateFlow(store.loadOptions())

    init {
        notifier.setSignal(options.value)
        refresh()
    }

    override fun now(): Long = SystemClock.elapsedRealtime()

    override fun start(sec: Int, rest: RestLabel?, agoMs: Long) = begin { id -> RestTimer.start(id, sec, now() - agoMs, rest) }

    override fun startTimed(sec: Int, set: RestLabel) = begin { id -> RestTimer.start(id, sec, now(), set, timed = true, prepareSec = options.value.prepareSec) }

    private fun begin(create: (Long) -> RestTimer) {
        clearEnded()
        set(create(maxOf(System.currentTimeMillis(), (timer.value?.id ?: 0) + 1)))
    }

    /** 운동 시간이 끝나 휴식으로 이어질 때는 방금 띄운 종료 알림을 남겨 둠 */
    private fun clearEnded() {
        if (timer.value?.awaitsFinish != true) notifier.cancelEnded()
    }

    override fun pause() = change { it.pause(now()) }

    override fun resume() = change { it.resume(now()) }

    override fun adjust(deltaSec: Int) {
        val current = live() ?: return
        if (isPast()) return expire()
        val next = current.adjust(deltaSec, now())
        if (next != null) set(next) else if (!current.timed) expire()
    }

    override fun reset() {
        notifier.cancelEnded()
        timer.value?.let { set(it.reset()) }
    }

    override fun restart() {
        val current = timer.value ?: return
        val rest = current.rest
        if (current.timed && rest != null) startTimed(current.initialSec, rest) else start(current.initialSec, rest)
    }

    override fun end() {
        clearEnded()
        set(null)
    }

    override fun relabel(rest: RestLabel) {
        val current = timer.value ?: return
        if (current.rest == null || current.rest == rest) return
        val next = current.copy(rest = rest)
        timer.value = next
        store.save(next, now(), System.currentTimeMillis())
        // 알림에 보이는 글이 바뀌었을 때만 알림을 고침
        if (current.rest?.title != rest.title) showOngoing(next)
    }

    override fun restore(timer: RestTimer) {
        val current = this.timer.value
        if (current != null && current.id != timer.id) return
        set(if (timer.status == TimerStatus.Running && timer.leftMs(now()) == 0L) timer.over() else timer)
    }

    override fun dismissWindow() = change { it.copy(windowDismissed = true) }

    override fun allowWindow() = change { it.copy(windowDismissed = false) }

    override fun updateOptions(change: (TimerOptions) -> TimerOptions) {
        options.value = change(options.value).also(store::saveOptions)
        notifier.setSignal(options.value)
    }

    override fun playSound() = notifier.signalInApp(TimerOptions(sound = true, vibration = false))

    override fun setAppVisible(visible: Boolean) {
        // 앱이 꺼져 있던 동안 이미 끝난 휴식은 뒤늦게 소리로 알리지 않음
        if (visible && !appVisible && isPast()) set(timer.value?.over())
        appVisible = visible
        if (visible) notifier.cancelEnded()
    }

    override fun refresh() {
        if (isPast()) return
        // 시계가 바뀌었으면 재부팅 복원에 쓸 종료 시각도 새로 저장
        store.save(timer.value, now(), System.currentTimeMillis())
        sync(timer.value)
    }

    /** 시계나 알람 권한이 바뀜. 이미 지난 휴식은 새 시각을 기다리지 않고 바로 끝냄 */
    internal fun onSystemChange() = if (isPast()) expire() else refresh()

    internal fun onAction(action: TimerAction, timerId: Long) {
        if (timer.value?.id != timerId) return
        if (isPast()) return expire()
        when (action) {
            TimerAction.Pause -> pause()
            TimerAction.Resume -> resume()
            TimerAction.Plus -> adjust(RestTimer.STEP_SEC)
            TimerAction.Minus -> adjust(-RestTimer.STEP_SEC)
            TimerAction.End -> end()
            TimerAction.NotificationDismissed -> change { it.copy(notificationDismissed = true) }
            // 시계가 바뀌어 일찍 울린 경우
            TimerAction.Expire -> refresh()
        }
    }

    private fun live() = timer.value?.takeIf { it.isLive }

    private fun isPast() = timer.value?.let { it.status == TimerStatus.Running && it.leftMs(now()) == 0L } == true

    private fun change(block: (RestTimer) -> RestTimer) {
        val current = live() ?: return
        if (isPast()) return expire()
        block(current).takeIf { it != current }?.let(::set)
    }

    private fun expire() {
        val current = live() ?: return
        set(current.over())
        if (appVisible) notifier.signalInApp(options.value) else notifier.showEnded(current, options.value)
    }

    private fun set(next: RestTimer?) {
        val previous = timer.value
        timer.value = next
        store.save(next, now(), System.currentTimeMillis())
        if (next == null) previous?.let(alarm::cancel)
        sync(next)
    }

    /** 알람, 진행 알림, 앱 안 카운트다운을 상태에 맞춤 */
    private fun sync(timer: RestTimer?) {
        countdown?.cancel()
        if (timer?.status == TimerStatus.Running) {
            alarm.schedule(timer, now())
            countdown = scope.launch {
                // 준비가 끝나면 알림의 이름과 시간을 바꿈
                while (timer.isPreparing(now())) {
                    delay(timer.leftMs(now()) - timer.spanSec * 1000L)
                    if (!timer.isPreparing(now())) showOngoing(this@TimerEngine.timer.value)
                }
                while (timer.leftMs(now()) > 0) delay(timer.leftMs(now()))
                expire()
            }
        } else {
            timer?.let(alarm::cancel)
        }
        showOngoing(timer)
    }

    private fun showOngoing(timer: RestTimer?) {
        if (timer != null && timer.isLive && !timer.notificationDismissed) notifier.showOngoing(timer, now()) else notifier.cancelOngoing()
    }
}
