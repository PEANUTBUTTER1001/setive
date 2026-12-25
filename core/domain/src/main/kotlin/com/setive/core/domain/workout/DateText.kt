package com.setive.core.domain.workout

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

fun dayOf(at: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()

const val WEEKDAYS = "일월화수목금토"

/** 12월 24일 목 */
fun dateText(day: LocalDate) = "${day.monthValue}월 ${day.dayOfMonth}일 ${WEEKDAYS[day.dayOfWeek.value % 7]}"

/** 19:05 */
fun timeText(at: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(at).atZone(zone).let { "%02d:%02d".format(it.hour, it.minute) }

/** 오늘, 어제, 3일 전 */
fun agoText(day: LocalDate, today: LocalDate): String = when (val days = ChronoUnit.DAYS.between(day, today)) {
    0L -> "오늘"
    1L -> "어제"
    else -> "${days}일 전"
}

/** 스톱워치. 05:12, 1:05:12 */
fun stopwatchText(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    val clock = "%02d:%02d".format(sec / 60 % 60, sec % 60)
    return if (sec >= 3600) "${sec / 3600}:$clock" else clock
}

/** 걸린 시간. 1분, 52분, 1시간 5분 */
fun lengthText(ms: Long): String {
    val min = maxOf(1, (ms + 30_000) / 60_000)
    return if (min < 60) "${min}분" else "${min / 60}시간" + if (min % 60 > 0) " ${min % 60}분" else ""
}

/** 이번 주 요약. 한 주는 일요일에 시작 */
data class Week(val days: List<WeekDay>, val workouts: Int, val totalMs: Long)

data class WeekDay(val name: String, val trained: Boolean, val today: Boolean)

fun weekOf(workouts: List<Workout>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Week {
    val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val inWeek = workouts.map { it to dayOf(it.startAt, zone) }.filter { it.second in start..start.plusDays(6) }
    val days = List(7) { i ->
        val day = start.plusDays(i.toLong())
        WeekDay(WEEKDAYS[i].toString(), inWeek.any { it.second == day }, day == today)
    }
    return Week(days, inWeek.size, inWeek.sumOf { it.first.durationMs })
}
