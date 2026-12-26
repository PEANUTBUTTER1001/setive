package com.setive.core.domain.workout

import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.timer.durationText
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/** 숫자의 뜻. 화면에서 색으로 구분 */
enum class Tone { Plain, Weight, Reps, Time, Done, Heart }

data class TextPart(val text: String, val tone: Tone = Tone.Plain)

fun List<TextPart>.plain() = joinToString("") { it.text }

/** 60kg × 12, +10kg × 8, 보조 20kg × 10, 20회, 60초 */
fun WorkoutSet.parts(type: RecordType, unit: WeightUnit): List<TextPart> {
    val weight = weightText(unit) + unit.label
    return when (type) {
        RecordType.Time -> listOf(TextPart(secondsText(), Tone.Time))
        RecordType.Bodyweight -> listOf(TextPart("${reps}회", Tone.Reps))
        RecordType.Weight -> listOf(TextPart(weight, Tone.Weight), TextPart(" × "), TextPart(reps, Tone.Reps))
        RecordType.AddedWeight -> listOf(TextPart("+$weight", Tone.Weight), TextPart(" × "), TextPart(reps, Tone.Reps))
        RecordType.AssistedWeight -> listOf(TextPart("보조 "), TextPart(weight, Tone.Weight), TextPart(" × "), TextPart(reps, Tone.Reps))
    }
}

fun WorkoutSet.text(type: RecordType, unit: WeightUnit) = parts(type, unit).plain()

private fun WorkoutSet.secondsText() = durationText(secondsCount?.toInt() ?: 0)

/** 지난 기록과의 차이. ▲ 2.5kg, ▼ 1회, 같음 */
fun changeText(type: RecordType, now: WorkoutSet, before: WorkoutSet, unit: WeightUnit): String {
    val a = now.weightIn(unit)
    val b = before.weightIn(unit)
    if (type.hasWeight && a != null && b != null && abs(a - b) > 0.05) {
        return arrow(a - b) + trimmed(abs(floor((a - b) * 10 + 0.5) / 10)) + unit.label
    }
    val diff = if (type.hasTime) (now.secondsCount ?: 0.0) - (before.secondsCount ?: 0.0) else (now.repsCount ?: 0.0) - (before.repsCount ?: 0.0)
    return if (diff == 0.0) "같음" else arrow(diff) + trimmed(abs(diff)) + if (type.hasTime) "초" else "회"
}

private fun arrow(diff: Double) = if (diff > 0) "▲ " else "▼ "

/** 1,380 */
fun grouped(value: Long): String = NumberFormat.getIntegerInstance(Locale.KOREA).format(value)

/** 목표와 실적을 나란히 보여 줄 때의 세트. 값이 덜 찬 목표는 횟수만 */
private fun WorkoutSet.goalText(type: RecordType, unit: WeightUnit): String {
    val kindText = if (isMain) "" else "${kind.label} "
    return kindText + when {
        error(type) == null -> text(type, unit)
        reps.isNotEmpty() -> "${reps}회"
        else -> "빈칸"
    }
}

/** 오늘 실적이 루틴 목표와 다른 종목 */
data class GoalChange(val exerciseId: String, val name: String, val goal: String, val today: String)

fun goalChanges(workout: Workout, routine: Routine, exercises: Exercises, unit: WeightUnit): List<GoalChange> =
    workout.items.mapNotNull { item ->
        val goal = routine.items.firstOrNull { it.exerciseId == item.exerciseId } ?: return@mapNotNull null
        val done = item.sets.onlyDone()
        if (done.isEmpty()) return@mapNotNull null
        val exercise: Exercise = exercises[item.exerciseId]
        val show = { set: WorkoutSet -> set.goalText(exercise.type, unit) }
        val goals = goal.sets.bySlot()
        val same = done.zip(done.slots()).all { (set, slot) -> goals[slot.key]?.let(show) == show(set) }
        if (same) null else GoalChange(exercise.id, exercise.name, goal.sets.joinToString(transform = show), done.joinToString(transform = show))
    }.distinctBy { it.exerciseId }
