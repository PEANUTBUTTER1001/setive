package com.setive.feature.exercise

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import com.setive.core.designsystem.AddButton
import com.setive.core.designsystem.ChartPoint
import com.setive.core.designsystem.LineChart
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.Stat
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.small
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.health.DayWeight
import com.setive.core.domain.health.bodySign
import com.setive.core.domain.health.bodyText
import com.setive.core.domain.health.heaviest
import com.setive.core.domain.health.ofKg
import com.setive.core.domain.health.realTop
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.trimmed

/** 체중을 더한 실제 중량. 몸 전체를 드는 종목에만 표시하고 볼륨과 신기록에는 넣지 않음 */
@Composable
internal fun RealWeights(exercise: Exercise, past: List<Pair<Workout, WorkoutItem>>, weights: List<DayWeight>, unit: WeightUnit, onWeigh: () -> Unit) {
    val colors = LocalColors.current
    val tops = remember(exercise.id, past, weights) { past.mapNotNull { (workout, item) -> realTop(exercise, item.sets, workout.startAt, weights) }.asReversed() }
    val best = tops.heaviest()
    SectionTitle("실제 중량")
    if (best == null) {
        val why = if (weights.isNotEmpty() && past.isNotEmpty()) "운동한 날과 30일 안에 잰 체중이 없습니다." else "체중을 기록하면 체중을 더한 실제 중량을 표시합니다."
        Txt(why, textStyle(), color = colors.ink2)
        AddButton("체중 기록", onWeigh)
        return
    }
    val value = buildAnnotatedString {
        append(trimmed(unit.ofKg(best.kg)))
        small(unit.label, 600)
    }
    val sign = exercise.bodySign ?: 0
    val added = if (sign == 0) "" else " ${if (sign > 0) "+" else "−"} ${unit.bodyText(best.set.weightIn(WeightUnit.Kg) ?: 0.0)}"
    val note = "체중 ${unit.bodyText(best.body)}$added · ${trimmed(best.set.repsCount ?: 0.0)}회 · ${dateText(dayOf(best.at))}"
    Stat("가장 무거운 세트", value, colors.weight, Modifier.fillMaxWidth().padding(top = 0.25.rem), note = AnnotatedString(note))
    if (tops.size > 1) {
        val points = remember(tops, unit) { tops.map { ChartPoint(it.at, unit.ofKg(it.kg)) } }
        LineChart(points, colors.weight, "실제 중량 변화", { trimmed(it) + unit.label })
    }
}
