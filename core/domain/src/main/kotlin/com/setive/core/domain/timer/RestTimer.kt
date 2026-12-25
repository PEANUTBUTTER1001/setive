package com.setive.core.domain.timer

enum class TimerStatus { Ready, Running, Paused, Over }

/** 어느 세트의 휴식이나 운동 시간인지와 표시할 글. 앱이 꺼져 있어도 알림에 쓰도록 타이머와 함께 저장 */
data class RestLabel(
    val itemId: String? = null,
    val setId: String? = null,
    /** 바벨 벤치프레스 2/4. 운동 시간을 재는 중이면 플랭크 1세트 */
    val title: String,
    /** 휴식이 끝난 뒤의 안내. 바벨 벤치프레스 3세트 차례 */
    val next: String,
)

/**
 * 휴식이나 세트의 운동 시간을 재는 타이머 하나의 상태. 앱 화면, 알림, 작은 창이 모두 이 값만 본다.
 * 시각은 전부 기기를 켠 뒤 흐른 시간(ms)이라 사용자가 시계를 바꿔도 영향이 없다.
 */
data class RestTimer(
    /** 시작할 때마다 바뀜. 이전 타이머의 늦은 알림과 버튼을 걸러 냄 */
    val id: Long,
    val initialSec: Int,
    /** 구간 막대의 전체 길이. +15초로 늘어날 수 있음 */
    val spanSec: Int,
    val status: TimerStatus,
    /** Running일 때만 의미 있음 */
    val endAt: Long,
    /** Running이 아닐 때 남은 시간 */
    val leftMs: Long,
    /** 사용자가 이번 휴식의 진행 알림을 지움 */
    val notificationDismissed: Boolean = false,
    /** 사용자가 이번 휴식의 작은 창을 닫음 */
    val windowDismissed: Boolean = false,
    /** 세트 사이의 휴식이면 있음. 없으면 따로 켠 타이머 */
    val rest: RestLabel? = null,
    /** 휴식이 아니라 [rest]가 가리키는 세트의 운동 시간을 잼. [spanSec]이 잴 시간이고 그 앞에 준비 시간이 붙음 */
    val timed: Boolean = false,
    /** 재기 시작할 때 앞에 붙인 준비 시간. 설정을 바꿔도 이미 시작한 세트는 그대로 */
    val prepareSec: Int = 0,
) {
    val isLive get() = status == TimerStatus.Running || status == TimerStatus.Paused

    /** 잴 시간이 다 되어 세트를 완료할 차례. 완료하면 바로 휴식으로 바뀌는 짧은 상태 */
    val awaitsFinish get() = timed && status == TimerStatus.Over

    fun isPreparing(now: Long) = timed && leftMs(now) > spanSec * 1000L

    /** 화면에 쓰는 초. 준비 중이면 시작까지 남은 시간 */
    fun shownSec(now: Long): Int = if (isPreparing(now)) ceilSec(leftMs(now) - spanSec * 1000L) else leftSec(now)

    /** 준비와 멈춘 시간을 뺀 운동 시간 */
    fun measuredSec(now: Long): Int = if (isPreparing(now)) 0 else spanSec - leftSec(now)

    fun leftMs(now: Long): Long =
        if (status == TimerStatus.Running) (endAt - now).coerceAtLeast(0) else leftMs

    /** 화면에 쓰는 남은 초. 1초가 다 지나야 줄어듦 */
    fun leftSec(now: Long): Int = ceilSec(leftMs(now))

    fun pause(now: Long): RestTimer =
        if (status == TimerStatus.Running) copy(status = TimerStatus.Paused, leftMs = leftMs(now)) else this

    fun resume(now: Long): RestTimer =
        if (status == TimerStatus.Paused) copy(status = TimerStatus.Running, endAt = now + leftMs) else this

    /** 남은 시간이 없어지면 null. 이때 호출한 쪽에서 종료 처리. 준비 중에는 잴 시간을 없앨 수 없음 */
    fun adjust(deltaSec: Int, now: Long): RestTimer? {
        if (!isLive || isPreparing(now) && spanSec + deltaSec < 1) return this
        val left = leftMs(now) + deltaSec * 1000L
        if (left <= 0) return null
        return copy(
            spanSec = if (timed) spanSec + deltaSec else maxOf(spanSec + deltaSec, ceilSec(left)),
            endAt = if (status == TimerStatus.Running) endAt + deltaSec * 1000L else endAt,
            leftMs = left,
        )
    }

    fun reset(): RestTimer =
        copy(status = TimerStatus.Ready, spanSec = initialSec, leftMs = initialSec * 1000L, rest = null, timed = false, prepareSec = 0)

    fun over(): RestTimer = copy(status = TimerStatus.Over, leftMs = 0)

    companion object {
        const val MAX_START_SEC = 3600
        const val DEFAULT_SEC = 90
        const val STEP_SEC = 15

        /** 시작을 누른 뒤 자세를 잡는 시간의 기본값과 가장 긴 값. 0이면 바로 잼 */
        const val PREPARE_SEC = 5
        const val MAX_PREPARE_SEC = 60
        val PRESETS = listOf(30, 60, 90, 120, 180)

        fun start(
            id: Long, sec: Int, now: Long, rest: RestLabel? = null, timed: Boolean = false, prepareSec: Int = if (timed) PREPARE_SEC else 0,
        ): RestTimer {
            require(sec in 1..MAX_START_SEC && prepareSec in 0..MAX_PREPARE_SEC)
            val left = (sec + prepareSec) * 1000L
            return RestTimer(id, sec, sec, TimerStatus.Running, now + left, left, rest = rest, timed = timed, prepareSec = prepareSec)
        }

        private fun ceilSec(ms: Long): Int = ((ms + 999) / 1000).toInt()
    }
}

/** 앱이 꺼져도 남는 타이머 보관소. 시각은 [RestTimer]와 같은 기준이고 wallNow는 시계 시각 */
interface TimerStorage {
    fun load(now: Long, wallNow: Long): RestTimer?
    fun save(timer: RestTimer?, now: Long, wallNow: Long)
    fun loadOptions(): TimerOptions
    fun saveOptions(options: TimerOptions)
}

/** 저장해 둔 타이머와, 재부팅 여부를 가리는 정보 */
data class SavedTimer(val timer: RestTimer, val bootCount: Int, val wallEndAt: Long)

/**
 * 앱이 다시 켜졌을 때의 상태.
 * 같은 부팅이면 그대로 쓰고, 재부팅했으면 경과 시각이 0부터 다시 시작하므로 시계 시각으로 남은 시간을 다시 구한다.
 * 재던 세트는 꺼진 사이에 끝났어도 [RestTimer.endAt]이 원래 끝날 시각을 가리킨다.
 */
fun SavedTimer.restore(bootCount: Int, now: Long, wallNow: Long): RestTimer {
    if (timer.status != TimerStatus.Running && !timer.awaitsFinish || this.bootCount == bootCount) return timer
    val longest = (timer.spanSec + timer.prepareSec) * 1000L
    val left = (wallEndAt - wallNow).coerceAtMost(longest)
    val restored = timer.copy(endAt = now + left, leftMs = left)
    return if (left <= 0) restored.over() else restored
}
