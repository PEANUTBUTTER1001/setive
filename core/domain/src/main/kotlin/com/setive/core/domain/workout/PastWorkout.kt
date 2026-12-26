package com.setive.core.domain.workout

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private const val HOUR_MS = 3_600_000L
private const val MINUTE_MS = 60_000L

/**
 * [day]에 한 운동을 나중에 적을 때의 초안. 모든 세트를 완료한 것으로 채운다.
 * 오늘이면 한 시간 전부터 지금까지, 지난 날이면 저녁 6시부터 7시까지로 둔다. 워치에서 잰 운동이면 그 시작과 종료 시각([times])으로 둔다.
 */
fun pastWorkout(
    day: LocalDate,
    routine: Routine?,
    workouts: List<Workout>,
    exercises: Exercises,
    unit: WeightUnit,
    now: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    times: Pair<Long, Long>? = null,
): Workout {
    fun at(hour: Int) = day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    val today = day == dayOf(now, zone)
    val startAt = times?.first ?: if (today) maxOf(at(0), now - HOUR_MS) else at(18)
    return Workout(
        newId(), routine?.name ?: "자유 운동", startAt, times?.second ?: if (today) now else at(19), routine?.id,
        items = routine?.items.orEmpty().map { pastItem(it.exerciseId, startAt, workouts, exercises, unit, it) },
    )
}

/** 지난 운동에 넣을 종목. 그 운동보다 먼저 한 기록, 루틴 목표 순으로 채움. 시작 시각이 같으면 이미 있는 기록이 먼저 */
fun pastItem(exerciseId: String, startAt: Long, workouts: List<Workout>, exercises: Exercises, unit: WeightUnit, goal: RoutineItem? = null): WorkoutItem {
    val last = lastTime(exerciseId, workouts.filter { it.startAt <= startAt })
    // 목표를 고친 때는 그날보다 뒤이므로 견주지 않음
    val item = prefill(newId(), exercises[exerciseId], last, unit, goal?.copy(goalSetAt = 0))
    return item.copy(sets = item.sets.map { it.copy(done = true) })
}

/** 날짜와 시각을 고치는 칸에 적은 그대로 */
data class WorkoutTimeInput(val day: LocalDate, val startHour: String, val startMinute: String, val endHour: String, val endMinute: String)

fun Workout.timeInput(zone: ZoneId = ZoneId.systemDefault()): WorkoutTimeInput {
    val (startHour, startMinute) = timeText(startAt, zone).split(':')
    val (endHour, endMinute) = timeText(endAt ?: startAt, zone).split(':')
    return WorkoutTimeInput(dayOf(startAt, zone), startHour, startMinute, endHour, endMinute)
}

sealed interface WorkoutTime {
    data class Valid(val startAt: Long, val endAt: Long) : WorkoutTime
    data class Invalid(val message: String) : WorkoutTime
}

/** 적은 날짜와 시각대로 옮긴 시간. 종료가 시작보다 이르면 다음 날로 보고, 바꾸지 않은 시각은 초까지 그대로 둠 */
fun Workout.timeOf(input: WorkoutTimeInput, now: Long, zone: ZoneId = ZoneId.systemDefault()): WorkoutTime {
    fun String.upTo(max: Int) = toIntOrNull()?.takeIf { it in 0..max }
    val outOfRange = WorkoutTime.Invalid("00:00부터 23:59까지 입력할 수 있습니다")
    val startHour = input.startHour.upTo(23) ?: return outOfRange
    val startMinute = input.startMinute.upTo(59) ?: return outOfRange
    val endHour = input.endHour.upTo(23) ?: return outOfRange
    val endMinute = input.endMinute.upTo(59) ?: return outOfRange

    fun same(old: Long, hour: Int, minute: Int) = Instant.ofEpochMilli(old).atZone(zone).let { it.hour == hour && it.minute == minute }
    fun at(old: Long, hour: Int, minute: Int, day: LocalDate) =
        day.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli() + if (same(old, hour, minute)) old % MINUTE_MS else 0

    val oldEnd = endAt ?: startAt
    val untouched = same(startAt, startHour, startMinute) && same(oldEnd, endHour, endMinute)
    if (startHour == endHour && startMinute == endMinute && !untouched) return WorkoutTime.Invalid("시작과 종료 시각이 같습니다")
    val start = at(startAt, startHour, startMinute, input.day)
    val end = at(oldEnd, endHour, endMinute, input.day).takeIf { it >= start } ?: at(oldEnd, endHour, endMinute, input.day.plusDays(1))
    return if (end > now) WorkoutTime.Invalid("지금보다 늦은 시각으로 저장할 수 없습니다") else WorkoutTime.Valid(start, end)
}

/** 시작한 날에 끝나지 않은 운동의 종료 시각 앞에 붙이는 말 */
fun endDayText(startAt: Long, endAt: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    when (val days = ChronoUnit.DAYS.between(dayOf(startAt, zone), dayOf(endAt, zone))) {
        0L -> ""
        1L -> "다음 날 "
        else -> "${days}일 뒤 "
    }

/** 종료를 잊은 운동이면 마지막 세트를 완료한 시각. 완료하고 1시간이 넘게 지났을 때만 */
fun Workout.lateFinish(now: Long): Long? = lastDoneAt?.takeIf { now - it > HOUR_MS }

/** 마지막 세트를 12월 23일 수 19:00에 완료했습니다. */
fun lateFinishText(at: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val day = dayOf(at, zone)
    return "마지막 세트를 ${if (day == dayOf(now, zone)) "" else dateText(day) + " "}${timeText(at, zone)}에 완료했습니다."
}
