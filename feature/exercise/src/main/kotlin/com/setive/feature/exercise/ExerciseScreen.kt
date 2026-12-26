package com.setive.feature.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.buildAnnotatedString
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LegendItem
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.MenuItem
import com.setive.core.designsystem.OptionRow
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.RestTimeSheet
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.SetRecordBars
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Stat
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.figure.BodyMap
import com.setive.core.designsystem.figure.FigureSpec
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.figure.normalizedLoad
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.of
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.small
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.health.DayWeight
import com.setive.core.domain.health.bodySign
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.historyOf
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.tone
import com.setive.core.domain.workout.topRecords
import java.time.LocalDate

private const val PAST_ROWS = 8

/** 종목 하나의 동작, 기본 휴식, 나의 기록, 변화 그래프, 지난 기록 */
@Composable
fun ExerciseScreen(
    exercise: Exercise,
    state: RecordState.Ready,
    editor: RecordEditor,
    today: LocalDate,
    onEdit: () -> Unit,
    onRecord: (String) -> Unit,
    /** 표시할 체중. 날짜순 */
    weights: List<DayWeight>,
    onWeigh: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalColors.current
    val sheets = LocalSheets.current
    val records = state.records
    val unit = records.settings.unit
    val known = state.problem != LoadProblem.Unavailable
    val past = remember(exercise.id, records.workouts, known) { if (known) historyOf(exercise.id, records.workouts) else emptyList() }
    Column(Modifier.fillMaxSize()) {
        TopBar(exercise.name, onBack) {
            if (exercise.custom) IconButton(SetiveIcon.More, "종목 메뉴", { sheets.show { close -> ExerciseMenuSheet(exercise, editor, close, onEdit) } })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            ExerciseDemo(exercise.figure())
            val facts = listOfNotNull(exercise.equipment.label, exercise.type.label, "목록에서 숨김".takeIf { exercise.archived }).joinToString(" · ")
            Txt(listOf(exercise.english, facts).filter { it.isNotEmpty() }.joinToString("\n"), textStyle(), Modifier.padding(top = 0.5.rem), color = colors.ink2)
            val own = records.restByExercise[exercise.id]
            val common = durationText(records.settings.restSec)
            OptionRow(
                "기본 휴식", Modifier.padding(top = 0.75.rem), framed = true, leading = { Icon(SetiveIcon.Timer, colors.ink) }, value = own?.let(::durationText) ?: "공통 $common", valueColor = colors.ink,
                onClick = {
                    sheets.show { close ->
                        RestTimeSheet("${exercise.name} 기본 휴식", own, close, "공통 기본값 쓰기 ($common)") {
                            close()
                            editor.setRest(exercise.id, it)
                        }
                    }
                },
            )
            val tops = remember(past, unit) { topRecords(exercise, past.map { it.second }, unit) }
            if (tops.isNotEmpty()) {
                SectionTitle("나의 기록")
                WrapRow(Modifier.fillMaxWidth().padding(top = 0.25.rem), gap = 2.rem, lineGap = 0.75.rem) {
                    tops.forEach { top -> Stat(top.label, buildAnnotatedString { append(top.number); small(top.unit, 600) }, colors.of(top.tone)) }
                }
            }
            if (records.settings.realWeight && exercise.bodySign != null) RealWeights(exercise, past, weights, unit, onWeigh)
            if (tops.isNotEmpty()) ExerciseTrend(exercise, records.workouts, unit, today)
            SectionTitle("지난 기록")
            if (past.isEmpty()) {
                Txt(if (known) "이 종목의 기록이 없습니다." else "지난 기록을 불러오지 못했습니다.", textStyle(), color = colors.ink2)
            } else {
                Rows(past.take(PAST_ROWS)) { (workout, item) ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 0.75.rem)) {
                        Box(Modifier.press(RectangleShape) { onRecord(workout.id) }.heightIn(min = 3.rem), contentAlignment = Alignment.CenterStart) {
                            Txt("${dateText(dayOf(workout.startAt))} · ${workout.name}", textStyle(weight = 700))
                        }
                        SetRecordBars(item.sets, exercise.type, unit)
                    }
                }
            }
        }
    }
}

/** 움직이는 동작 그림과 쓰는 부위 */
@Composable
internal fun ExerciseDemo(figure: FigureSpec) {
    val colors = LocalColors.current
    val load = normalizedLoad(mapOf(figure.part to 1.0) + figure.helpers.filter { it != figure.part }.associateWith { 0.5 })
    val box = Modifier.fillMaxWidth().background(colors.tile, RoundedCornerShape(Radius.large.fixed)).padding(horizontal = 1.25.rem, vertical = 1.rem)
    if (LocalFit.current == Fit.Tiny) {
        Column(box, verticalArrangement = Arrangement.spacedBy(1.rem)) {
            MotionFigure(figure, Modifier.fillMaxWidth().aspectRatio(1f), moving = true)
            BodyMap(load, Modifier.fillMaxWidth())
        }
    } else {
        Row(box, horizontalArrangement = Arrangement.spacedBy(1.rem), verticalAlignment = Alignment.CenterVertically) {
            MotionFigure(figure, Modifier.weight(1.5f).aspectRatio(1f), moving = true)
            BodyMap(load, Modifier.weight(1f))
        }
    }
    WrapRow(Modifier.fillMaxWidth().padding(top = 0.75.rem), gap = 1.rem, lineGap = 0.25.rem) {
        LegendItem(colors.muscle, "주로 쓰는 부위 ${figure.part.label}")
        if (figure.helpers.isNotEmpty()) LegendItem(colors.muscleHelper, "함께 쓰는 부위 ${figure.helpers.joinToString { it.label }}")
    }
}

@Composable
fun ExerciseMenuSheet(exercise: Exercise, editor: RecordEditor, close: () -> Unit, onEdit: () -> Unit) {
    BottomSheet(exercise.name, close) {
        MenuItem(SetiveIcon.Edit, "종목 수정", {
            close()
            onEdit()
        })
        MenuItem(SetiveIcon.Archive, if (exercise.archived) "목록에 되돌리기" else "목록에서 숨기기", {
            close()
            if (exercise.archived) editor.showExercise(exercise.id) else editor.hideExercise(exercise.id)
        })
    }
}
