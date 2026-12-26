package com.setive.feature.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.remText
import com.setive.core.designsystem.styled
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.health.kilometersText
import com.setive.core.domain.health.paceText
import com.setive.core.domain.health.splitText
import com.setive.core.domain.health.summary
import com.setive.core.domain.health.tenths
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.TextPart
import com.setive.core.domain.workout.Tone
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.endDayText
import com.setive.core.domain.workout.grouped
import com.setive.core.domain.workout.lengthText
import com.setive.core.domain.workout.timeText
import com.setive.core.domain.workout.trimmed

private val WatchWorkout.times get() = "${timeText(startAt)}–${endDayText(startAt, endAt)}${timeText(endAt)}"

/** 워치로 잰 운동 하나 또는 하루의 걷기 묶음. 재지 않은 값은 줄을 두지 않음 */
@Composable
fun WatchWorkoutSheet(
    /** 이른 순서 */
    workouts: List<WatchWorkout>,
    close: () -> Unit,
    /** Setive에 없는 근력 운동이면 그 시간의 기록으로 추가 */
    onAdd: (() -> Unit)?,
) {
    val first = workouts.first()
    val title = first.type.label + if (workouts.size > 1) " ${workouts.size}회" else ""
    BottomSheet(title, close, dateText(dayOf(first.startAt))) {
        if (workouts.size > 1) {
            Rows(workouts, Modifier.padding(top = 0.5.rem)) { WatchRow(it.times, it.summary(), null) }
            SourceNote(workouts)
        } else {
            Values(first.values())
            Splits(first.splits)
        }
        SheetActions {
            if (onAdd != null) SetiveButton("기록 추가", onAdd, Modifier.fillMaxWidth())
            SetiveButton("닫기", close, Modifier.fillMaxWidth(), if (onAdd != null) ButtonKind.Text else ButtonKind.Secondary)
        }
    }
}

private fun WatchWorkout.values(): List<Pair<String, List<TextPart>>> = listOfNotNull(
    "시각" to listOf(TextPart(times)),
    "시간" to listOf(TextPart(lengthText(durationMs), Tone.Time)),
    meters?.takeIf { it > 0 }?.let { "거리" to listOf(TextPart(kilometersText(it))) },
    paceText?.let { "1km 평균" to listOf(TextPart(it, Tone.Time)) },
    heartRate?.let { "평균 심박" to listOf(TextPart("${it}bpm", Tone.Heart)) },
    maxHeartRate?.let { "최고 심박" to listOf(TextPart("${it}bpm", Tone.Heart)) },
    calories?.let { "칼로리" to listOf(TextPart("${grouped(it.toLong())}kcal")) },
    oxygen?.let { "최대산소섭취량" to listOf(TextPart("${trimmed(tenths(it))}ml/kg/분")) },
    "제공" to listOf(TextPart(app)),
)

@Composable
private fun Values(values: List<Pair<String, List<TextPart>>>) = Rows(values, Modifier.padding(top = 0.75.rem)) { (name, value) -> ValueRow(name, value.styled()) }

@Composable
private fun ValueRow(name: String, value: AnnotatedString) =
    WrapRow(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.padding(vertical = 0.625.rem), gap = 1.rem, lineGap = 0.rem, spread = true, baseline = true) {
        Txt(name, textStyle(0.9375), color = LocalColors.current.ink2)
        Txt(value, textStyle(weight = 700))
    }

/** 1km마다 걸린 시간. 둘 이상이면 가장 빠른 곳을 표시 */
@Composable
private fun Splits(splits: List<Int>) {
    if (splits.size < 2) return
    val colors = LocalColors.current
    val best = splits.min()
    Txt("1km마다 걸린 시간", textStyle(0.9375, 700), Modifier.padding(top = 1.25.rem).semantics { heading() })
    Column {
        Rows(splits.withIndex().toList(), Modifier.padding(top = 0.75.rem)) { (i, seconds) ->
            ValueRow(
                "${i + 1}km",
                buildAnnotatedString {
                    if (seconds == best) {
                        withStyle(SpanStyle(color = colors.done, fontSize = 0.8125.remText, fontWeight = FontWeight(600))) { append("가장 빠름") }
                        append(" ")
                    }
                    colored(splitText(seconds.toDouble()), colors.time)
                },
            )
        }
    }
}

/** 워치에만 있는 근력 운동을 무엇으로 채울지 고르는 창. 직접 고르면 null을 넘김 */
@Composable
fun AddWatchWorkoutSheet(workout: WatchWorkout, routines: List<Routine>, close: () -> Unit, onPick: (Routine?) -> Unit) =
    PickRoutineSheet("${dateText(dayOf(workout.startAt))} ${timeText(workout.startAt)}–${timeText(workout.endAt)} 운동 추가", routines, close, onPick)
