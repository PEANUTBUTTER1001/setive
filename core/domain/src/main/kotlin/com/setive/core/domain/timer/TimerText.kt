package com.setive.core.domain.timer

/** 01:30 */
fun clockText(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    return "${(s / 60).pad()}:${(s % 60).pad()}"
}

/** 90초, 2분, 2분 30초 */
fun durationText(sec: Int): String = when {
    sec < 120 -> "${sec}초"
    sec % 60 == 0 -> "${sec / 60}분"
    else -> "${sec / 60}분 ${sec % 60}초"
}

/** 준비 시간. 0이면 없음 */
fun prepareText(sec: Int): String = if (sec == 0) "없음" else durationText(sec)

private fun Int.pad() = toString().padStart(2, '0')

/** 분·초 입력값을 초로 바꿈. 빈칸은 0, 1초부터 60분까지만 허용하고 아니면 null */
fun parseDuration(min: String, sec: String): Int? {
    val m = if (min.isEmpty()) 0 else min.toIntOrNull() ?: return null
    val s = if (sec.isEmpty()) 0 else sec.toIntOrNull() ?: return null
    if (m !in 0..99 || s !in 0..99) return null
    return (m * 60 + s).takeIf { it in 1..RestTimer.MAX_START_SEC }
}

/** 준비 시간 입력값. 비었거나 0초부터 60초까지가 아니면 null */
fun parsePrepare(text: String): Int? = text.toIntOrNull()?.takeIf { it in 0..RestTimer.MAX_PREPARE_SEC }

/** 구간 막대 한 칸. [weight]는 칸 너비 비율, [fill]은 채워진 정도(0~1) */
data class TimerBlock(val weight: Float, val fill: Float)

/** 15초(길면 30초·60초)를 한 칸으로 나눔 */
fun timerBlocks(spanSec: Int, leftMs: Long): List<TimerBlock> {
    val unit = if (spanSec > 900) 60 else if (spanSec > 360) 30 else 15
    val left = leftMs / 1000f
    return (0 until (spanSec + unit - 1) / unit).map { i ->
        val size = minOf(unit, spanSec - i * unit)
        TimerBlock(size / unit.toFloat(), ((left - i * unit) / size).coerceIn(0f, 1f))
    }
}
