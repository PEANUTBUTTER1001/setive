package com.setive.core.domain.timer

import kotlinx.coroutines.flow.StateFlow

/** 타이머는 한 번에 하나. 화면은 이 인터페이스만 쓰고 알람과 알림은 알지 못함 */
interface TimerController {
    val timer: StateFlow<RestTimer?>
    val options: StateFlow<TimerOptions>

    /** 기기를 켠 뒤 흐른 시간(ms) */
    fun now(): Long

    fun start(sec: Int, rest: RestLabel? = null)
    fun pause()
    fun resume()
    fun adjust(deltaSec: Int)
    fun reset()
    fun restart()
    fun end()

    /** 세트를 고치면 표시 글도 따라 바꿈. 세트 휴식이 아니면 무시 */
    fun relabel(rest: RestLabel)

    /** 되돌리기로 [timer]를 다시 이어 감. 그 사이 다른 타이머를 켰으면 무시 */
    fun restore(timer: RestTimer)

    fun dismissWindow()
    fun allowWindow()
    fun updateOptions(change: (TimerOptions) -> TimerOptions)

    /** 휴식이 끝날 때 나는 소리를 들려줌. 휴대폰이 무음이면 나지 않음 */
    fun playSound()

    /** 앱 화면이 보이는지 알림. 보일 때는 종료를 소리·진동으로만 알리고 알림은 띄우지 않음 */
    fun setAppVisible(visible: Boolean)

    /** 권한이 바뀌었을 수 있을 때 알람과 알림을 현재 상태에 맞춤 */
    fun refresh()
}

data class TimerOptions(
    /** 앱을 벗어나면 작은 창을 자동으로 띄움. 기본 꺼짐 */
    val autoWindow: Boolean = false,
    /** 작은 창 안내를 이미 봄 */
    val windowHintSeen: Boolean = false,
    /** 알림 권한을 이미 물어봄 */
    val notificationAsked: Boolean = false,
    /** 휴식이 끝나면 소리와 진동으로 알림. 앱이 꺼진 채 알람이 울려도 바로 읽도록 타이머와 함께 저장 */
    val sound: Boolean = true,
    val vibration: Boolean = true,
)
