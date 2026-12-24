package com.setive.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.setive.core.designsystem.ActionBar
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.FigureFrame
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Hero
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.NoteText
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.SetBar
import com.setive.core.designsystem.SetBars
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.figure.BodyMap
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.figure.normalizedLoad
import com.setive.core.designsystem.numberText
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.remText
import com.setive.core.designsystem.styled
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.workout.Best
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.Gain
import com.setive.core.domain.workout.TextPart
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.bestsOf
import com.setive.core.domain.workout.bySlot
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.gainsOf
import com.setive.core.domain.workout.grouped
import com.setive.core.domain.workout.lengthText
import com.setive.core.domain.workout.magnitude
import com.setive.core.domain.workout.partSets
import com.setive.core.domain.workout.parts
import com.setive.core.domain.workout.previousSets
import com.setive.core.domain.workout.slots
import com.setive.core.domain.workout.timeText
import com.setive.core.domain.workout.totals

/** 운동을 끝낸 직후의 요약 */
@Composable
fun SummaryScreen(
    workout: Workout,
    history: List<Workout>,
    exercises: Exercises,
    unit: WeightUnit,
    onHome: () -> Unit,
    /** 기록 수정, 기록 메뉴, 루틴으로 저장 */
    onManage: () -> Unit,
) {
    val colors = LocalColors.current
    val small = textStyle(0.8125)
    val bests = remember(workout, history) { bestsOf(workout, history, exercises) }
    val gains = remember(workout, history) { gainsOf(workout, history, exercises, unit, bests) }
    Column(Modifier.fillMaxSize()) {
        TopBar("운동 완료", onHome) {
            IconButton(SetiveIcon.Edit, "기록 수정", onManage)
            IconButton(SetiveIcon.More, "기록 메뉴", onManage)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            SumHero(workout, exercises, unit)
            Stats(workout, exercises, unit)
            Txt("운동 시간은 휴식을 포함합니다.\n볼륨은 중량 × 횟수 종목만 더합니다.", small, color = colors.ink2)
            if (bests.isNotEmpty()) {
                SectionTitle("신기록")
                Rows(bests.groupBy { it.exercise.id }.values.toList()) { BestRow(it, unit) }
            }
            if (gains.isNotEmpty()) {
                SectionTitle("지난번보다 늘어난 점")
                Rows(gains) { GainRow(it, unit) }
            }
            if (workout.note.isNotEmpty()) NoteText(workout.note, Modifier.padding(top = 0.75.rem))
            SectionTitle("종목별 기록")
            Rows(workout.items) { item -> ItemRecord(item, exercises, unit, remember(workout, history) { previousSets(workout, item.exerciseId, history) }) }
            Txt("점선: 이전 운동의 같은 세트", small, color = colors.ink2)
            if (workout.routineId == null) {
                SetiveButton(
                    "루틴으로 저장", onManage, Modifier.padding(top = 0.25.rem).outdent(end = 0.rem, start = 0.25.rem), ButtonKind.Text,
                    icon = SetiveIcon.Plus, padding = PaddingValues(start = 0.25.rem, end = 0.625.rem, top = 0.5.rem, bottom = 0.5.rem),
                )
            }
        }
        ActionBar { SetiveButton("홈으로", onHome, Modifier.weight(1f)) }
    }
}

@Composable
private fun SumHero(workout: Workout, exercises: Exercises, unit: WeightUnit) {
    Hero(Modifier.padding(top = 0.25.rem)) {
        val colors = LocalColors.current
        val tiny = LocalFit.current == Fit.Tiny
        val load = normalizedLoad(workout.partSets(exercises))
        val title = buildAnnotatedString {
            withStyle(SpanStyle(color = colors.done)) { append("${workout.totals(exercises, unit).sets}세트") }
            append("\n완료")
        }
        val note = "${workout.name}\n${dateText(dayOf(workout.startAt))}\n${timeText(workout.startAt)}–${timeText(workout.endAt ?: workout.startAt)}"
        val text = @Composable { m: Modifier ->
            Column(m) {
                Txt(title, textStyle(2.25, 800, 1.15, spacing = -0.03), Modifier.semantics { heading() })
                Txt(note, textStyle(0.9375), Modifier.padding(top = 0.25.rem), color = colors.ink2)
            }
        }
        if (tiny) {
            BodyMap(load, Modifier.padding(bottom = 0.5.rem).wrapContentWidth(Alignment.Start, unbounded = true).width(7.75.rem))
            text(Modifier.padding(bottom = 0.25.rem))
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 0.25.rem).heightIn(min = 6.75.rem)) {
                text(Modifier.fillMaxWidth(0.62f))
                // 프로토타입처럼 오른쪽 위 모서리에서 1rem 떨어뜨림
                BodyMap(load, Modifier.align(Alignment.TopEnd).offset(0.25.rem, (-0.25).rem).width(7.75.rem))
            }
        }
    }
}

@Composable
private fun Stats(workout: Workout, exercises: Exercises, unit: WeightUnit) {
    val colors = LocalColors.current
    val totals = workout.totals(exercises, unit)
    val volume = buildAnnotatedString {
        append(if (totals.hasVolume) grouped(totals.volume) else "–")
        if (totals.hasVolume) withStyle(SpanStyle(fontSize = 0.875.remText)) { append(unit.label) }
    }
    WrapRow(Modifier.fillMaxWidth().padding(top = 0.75.rem, bottom = 0.25.rem), gap = 1.rem, lineGap = 0.75.rem, vertical = Alignment.Top, spread = true) {
        Stat("운동 시간", numberText(lengthText(workout.durationMs)), colors.time)
        Stat("종목", AnnotatedString("${workout.items.size}"), colors.ink)
        Stat("세트", AnnotatedString("${totals.sets}"), colors.done)
        Stat("횟수", AnnotatedString("${totals.reps}"), colors.reps)
        Stat("볼륨", volume, colors.weight)
    }
}

@Composable
private fun Stat(label: String, value: AnnotatedString, color: Color) {
    Column(Modifier.semantics(mergeDescendants = true) { }) {
        Txt(label, textStyle(0.8125), color = LocalColors.current.ink2)
        Txt(value, textStyle(1.5, 700, 1.1, number = true), color = color)
    }
}

@Composable
private fun PointRow(icon: SetiveIcon, background: Color, ink: Color, text: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 3.5.rem).padding(vertical = 0.75.rem),
        horizontalArrangement = Arrangement.spacedBy(0.75.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(2.5.rem).background(background, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, ink) }
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) { text() }
    }
}

@Composable
private fun BestRow(bests: List<Best>, unit: WeightUnit) {
    val colors = LocalColors.current
    PointRow(SetiveIcon.Trophy, colors.rest, colors.onRest) {
        Txt(bests.first().exercise.name, textStyle(1.0, 700, 1.35))
        bests.forEach { Txt((listOf(TextPart("${it.label} ")) + it.value(unit)).styled(), textStyle(0.875, lineHeight = 1.45), color = colors.ink2) }
    }
}

@Composable
private fun GainRow(gain: Gain, unit: WeightUnit) {
    val colors = LocalColors.current
    PointRow(SetiveIcon.Up, colors.doneSoft, colors.done) {
        Txt(gain.sentence(unit).styled(), textStyle(1.0, 700, 1.35))
        Txt(listOf(TextPart("${gain.beforeText(unit)} → "), gain.nowText(unit)).styled(), textStyle(0.875, lineHeight = 1.45), color = colors.ink2)
    }
}

/** 종목 하나의 세트별 막대. 점선은 직전 같은 종목의 같은 세트 */
@Composable
private fun ItemRecord(item: WorkoutItem, exercises: Exercises, unit: WeightUnit, previous: List<WorkoutSet>?) {
    val exercise = exercises[item.exerciseId]
    val type = exercise.type
    val slots = item.sets.slots()
    val before = previous?.bySlot().orEmpty()
    val max = (item.sets + previous.orEmpty()).maxOf { it.magnitude(type) }.coerceAtLeast(1.0)
    Column(Modifier.fillMaxWidth().padding(vertical = 1.rem)) {
        if (LocalFit.current == Fit.Tiny) {
            Column(Modifier.padding(bottom = 0.5.rem), Arrangement.spacedBy(0.75.rem)) {
                FigureFrame(wide = true) { MotionFigure(exercise.figure()) }
                Txt(exercise.name, textStyle(1.0625, 700, 1.3), Modifier.semantics { heading() })
            }
        } else {
            Row(Modifier.padding(bottom = 0.5.rem), Arrangement.spacedBy(0.75.rem), Alignment.CenterVertically) {
                FigureFrame { MotionFigure(exercise.figure()) }
                Txt(exercise.name, textStyle(1.0625, 700, 1.3), Modifier.weight(1f).semantics { heading() })
            }
        }
        SetBars(
            item.sets.mapIndexed { i, set ->
                SetBar(
                    set.parts(type, unit).styled(), (set.magnitude(type) / max).toFloat(),
                    before[slots[i].key]?.let { (it.magnitude(type) / max).toFloat() }, slots[i].short.takeUnless { set.isMain },
                )
            },
        )
        if (item.note.isNotEmpty()) NoteText(item.note, Modifier.padding(vertical = 0.25.rem))
    }
}
