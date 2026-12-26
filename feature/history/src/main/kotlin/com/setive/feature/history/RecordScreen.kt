package com.setive.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.setive.core.designsystem.AddButton
import com.setive.core.designsystem.FigureFrame
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Hero
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.NoteText
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.SetRecordBars
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Stat
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.figure.BodyMap
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.figure.normalizedLoad
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.small
import com.setive.core.designsystem.styled
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.health.DayWeight
import com.setive.core.domain.health.RealSet
import com.setive.core.domain.health.bodySign
import com.setive.core.domain.health.bodyText
import com.setive.core.domain.health.realTop
import com.setive.core.domain.health.summary
import com.setive.core.domain.workout.Best
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.Gain
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.TextPart
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.bestsOf
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.endDayText
import com.setive.core.domain.workout.gainsOf
import com.setive.core.domain.workout.grouped
import com.setive.core.domain.workout.lengthText
import com.setive.core.domain.workout.partSets
import com.setive.core.domain.workout.previousSets
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.timeText
import com.setive.core.domain.workout.totals
import com.setive.core.domain.workout.trimmed

/** 끝낸 운동 하나. [fresh]이면 운동을 끝낸 직후의 요약 */
@Composable
fun RecordScreen(
    workout: Workout,
    fresh: Boolean,
    state: RecordState.Ready,
    editor: RecordEditor,
    onEdit: () -> Unit,
    onRepeat: () -> Unit,
    onSaveRoutine: () -> Unit,
    onDeleted: () -> Unit,
    /** 맨몸 종목의 실제 중량에 쓰는 체중. 표시하지 않으면 비어 있음 */
    weights: List<DayWeight>,
    watch: WatchView,
    /** 요약에서는 홈으로 */
    onBack: () -> Unit,
) {
    val colors = LocalColors.current
    val sheets = LocalSheets.current
    val small = textStyle(0.8125)
    val exercises = state.exercises
    val history = state.records.workouts
    val unit = state.records.settings.unit
    val bests = remember(workout, history) { bestsOf(workout, history, exercises) }
    val gains = remember(workout, history) { gainsOf(workout, history, exercises, unit, bests) }
    val delete = { sheets.show { close -> RecordDeleteSheet(workout, state, editor, close, onDeleted, watch.activity.during(workout)) } }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (fresh) "운동 완료" else workout.name, onBack) {
            IconButton(SetiveIcon.Edit, "기록 수정", onEdit)
            IconButton(SetiveIcon.More, "기록 메뉴", { sheets.show { close -> RecordMenuSheet(workout, close, onRepeat, onSaveRoutine, delete) } })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            RecordHero(workout, fresh, exercises, unit)
            RecordNumbers(workout, exercises, unit)
            if (bests.isNotEmpty()) {
                SectionTitle("신기록")
                Rows(bests.groupBy { it.exercise.id }.values.toList()) { BestRow(it, unit) }
            }
            if (gains.isNotEmpty()) {
                SectionTitle("지난번보다 늘어난 점")
                Rows(gains) { GainRow(it, unit) }
            }
            val cardio = remember(watch.activity, workout) { watch.activity.cardioDuring(workout) }
            if (cardio.isNotEmpty()) {
                LaunchedEffect(cardio) { watch.onNeed(cardio) }
                SectionTitle("몸 상태")
                Rows(cardio, Modifier.padding(top = 0.25.rem)) { WatchRow("워치에서 잰 ${it.type.label}", it.summary()) { watch.onOpen(listOf(it)) } }
                SourceNote(cardio)
            }
            if (workout.note.isNotEmpty()) NoteText(workout.note, Modifier.padding(top = 0.75.rem))
            SectionTitle("종목별 기록")
            Rows(workout.items) { item -> ItemRecord(item, exercises, unit, remember(workout, history) { previousSets(workout, item.exerciseId, history) }, realTop(exercises[item.exerciseId], item.sets, workout.startAt, weights)) }
            Txt("점선: 이전 운동의 같은 세트", small, color = colors.ink2)
            if (fresh && workout.routineId == null) AddButton("루틴으로 저장", onSaveRoutine)
        }
        ActionBar { if (fresh) SetiveButton("홈으로", onBack, Modifier.weight(1f)) else SetiveButton("이 운동 다시 하기", onRepeat, Modifier.weight(1f)) }
    }
}

/** 19:12–20:04, 23:30–다음 날 00:40 */
internal fun timesText(workout: Workout): String {
    val endAt = workout.endAt ?: workout.startAt
    return "${timeText(workout.startAt)}–${endDayText(workout.startAt, endAt)}${timeText(endAt)}"
}

@Composable
private fun RecordHero(workout: Workout, fresh: Boolean, exercises: Exercises, unit: WeightUnit) {
    Hero(Modifier.padding(top = 0.25.rem)) {
        val colors = LocalColors.current
        val tiny = LocalFit.current == Fit.Tiny
        val load = normalizedLoad(workout.partSets(exercises))
        val title = buildAnnotatedString {
            if (!fresh) return@buildAnnotatedString append(workout.name)
            withStyle(SpanStyle(color = colors.done)) { append("${workout.totals(exercises, unit).sets}세트") }
            append("\n완료")
        }
        val note = (if (fresh) workout.name + "\n" else "") + "${dateText(dayOf(workout.startAt))}\n${timesText(workout)}"
        val text = @Composable { m: Modifier ->
            Column(m) {
                // 줄어든 글자 사이만큼 끝 글자가 더 들어감
                Txt(title, textStyle(2.25, 800, 1.15, spacing = -0.03), Modifier.outdent(0.07.rem).semantics { heading() })
                Txt(note, textStyle(0.9375), Modifier.padding(top = 0.25.rem), color = colors.ink2)
            }
        }
        if (tiny) {
            BodyMap(load, Modifier.padding(bottom = 0.5.rem).wrapContentWidth(Alignment.Start, unbounded = true).width(7.75.rem))
            text(Modifier.padding(bottom = 0.25.rem))
        } else {
            Box(Modifier.fillMaxWidth().padding(bottom = 0.25.rem).heightIn(min = 6.75.rem)) {
                text(Modifier.fillMaxWidth(0.62f))
                // 오른쪽 위 모서리에서 1rem 떨어뜨림. 글보다 길어도 영역의 높이를 늘리지 않음
                Box(Modifier.matchParentSize().offset(0.25.rem, (-0.25).rem).wrapContentSize(Alignment.TopEnd, unbounded = true)) {
                    BodyMap(load, Modifier.width(7.75.rem))
                }
            }
        }
    }
}

/** 시간, 종목, 세트, 횟수, 볼륨과 집계 기준 */
@Composable
internal fun RecordNumbers(workout: Workout, exercises: Exercises, unit: WeightUnit) {
    val colors = LocalColors.current
    val totals = workout.totals(exercises, unit)
    val volume = buildAnnotatedString {
        append(if (totals.hasVolume) grouped(totals.volume) else "–")
        if (totals.hasVolume) small(unit.label)
    }
    WrapRow(Modifier.fillMaxWidth().padding(top = 0.75.rem, bottom = 0.25.rem), gap = 1.rem, lineGap = 0.75.rem, vertical = Alignment.Top, spread = true) {
        Stat("운동 시간", AnnotatedString(lengthText(workout.durationMs)), colors.time)
        Stat("종목", AnnotatedString("${workout.items.size}"), colors.ink)
        Stat("세트", AnnotatedString("${totals.sets}"), colors.done)
        Stat("횟수", AnnotatedString("${totals.reps}"), colors.reps)
        Stat("볼륨", volume, colors.weight)
    }
    Txt("운동 시간은 휴식을 포함합니다.\n볼륨은 중량 × 횟수 종목만 더합니다.", textStyle(0.8125), color = colors.ink2)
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
        // 폭에 꼭 맞는 글이 소수점 차이로 넘어가지 않게 함
        Txt(gain.sentence(unit).styled(), textStyle(1.0, 700, 1.35), Modifier.outdent(0.5.fixed))
        Txt(listOf(TextPart("${gain.beforeText(unit)} → "), gain.nowText(unit)).styled(), textStyle(0.875, lineHeight = 1.45), color = colors.ink2)
    }
}

/** 종목 하나의 세트별 막대. 점선은 직전 같은 종목의 같은 세트 */
@Composable
private fun ItemRecord(item: WorkoutItem, exercises: Exercises, unit: WeightUnit, previous: List<WorkoutSet>?, real: RealSet?) {
    val exercise = exercises[item.exerciseId]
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
        SetRecordBars(item.sets, exercise.type, unit, previous)
        if (real != null) RealWeight(real, exercise.bodySign ?: 0, unit)
        if (item.note.isNotEmpty()) NoteText(item.note, Modifier.padding(vertical = 0.25.rem))
    }
}

/** 체중 71.4kg 포함 81.4kg × 8회 */
@Composable
private fun RealWeight(real: RealSet, sign: Int, unit: WeightUnit) {
    val colors = LocalColors.current
    val how = if (sign > 0) " 포함" else if (sign < 0) "에서 보조 제외" else " 기준"
    val text = buildAnnotatedString {
        append("체중 ${unit.bodyText(real.body)}$how ")
        colored(unit.bodyText(real.kg), colors.weight)
        append(" × ")
        colored("${trimmed(real.set.repsCount ?: 0.0)}회", colors.reps)
    }
    Txt(text, textStyle(0.875), Modifier.padding(top = 0.375.rem), color = colors.ink2)
}
