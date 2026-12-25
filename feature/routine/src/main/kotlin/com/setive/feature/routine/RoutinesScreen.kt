package com.setive.feature.routine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.EmptyState
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.MainTopBar
import com.setive.core.designsystem.MenuItem
import com.setive.core.designsystem.OptionRow
import com.setive.core.designsystem.PictureCard
import com.setive.core.designsystem.PictureStrip
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionLink
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.StartButton
import com.setive.core.designsystem.Stat
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.figure.BodyMap
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.figure.loadOf
import com.setive.core.designsystem.figure.normalizedLoad
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.remText
import com.setive.core.designsystem.small
import com.setive.core.designsystem.softened
import com.setive.core.designsystem.styled
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.RoutineItem
import com.setive.core.domain.workout.Starter
import com.setive.core.domain.workout.TextPart
import com.setive.core.domain.workout.Tone
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.agoText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.error
import com.setive.core.domain.workout.grouped
import com.setive.core.domain.workout.lead
import com.setive.core.domain.workout.mainCount
import com.setive.core.domain.workout.partSets
import com.setive.core.domain.workout.parts
import com.setive.core.domain.workout.routineTurns
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.totals
import java.time.LocalDate
import kotlin.math.floor

/** 내 루틴과 기본 루틴, 종목 찾기가 있는 탭 */
@Composable
fun RoutinesScreen(
    state: RecordState.Ready,
    starters: List<Starter>,
    editor: RecordEditor,
    today: LocalDate,
    onNew: () -> Unit,
    onEdit: (String) -> Unit,
    onStart: (String) -> Unit,
    onStarter: (Starter) -> Unit,
    onExercise: (String) -> Unit,
    onBrowse: (BodyPart?) -> Unit,
    onMyExercises: () -> Unit,
) {
    val records = state.records
    val sheets = LocalSheets.current
    // 기록 파일을 열지 못하는 동안에는 지난 기록에 관한 내용을 숨김
    val workouts = if (state.problem == LoadProblem.Unavailable) emptyList() else records.workouts
    val next = remember(records.routines, records.workouts, records.active) {
        if (records.active != null || records.routines.size < 2) null else routineTurns(records.routines, records.workouts).firstOrNull { it.routine.items.isNotEmpty() }?.routine
    }
    Column(Modifier.fillMaxSize()) {
        MainTopBar("루틴") { IconButton(SetiveIcon.Plus, "루틴 만들기", onNew) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            if (records.routines.isEmpty()) {
                EmptyState("아직 루틴이 없습니다", "자주 하는 종목을 묶어 한 번에 시작합니다.", "루틴 만들기", onNew)
            } else {
                Rows(records.routines) { routine ->
                    val past = remember(workouts, routine.id) { workouts.filter { it.routineId == routine.id } }
                    RoutineCard(
                        routine, past, state.exercises, records.settings.unit, today, isNext = routine.id == next?.id, onExercise,
                        onOpen = { onEdit(routine.id) },
                        onMenu = { sheets.show { close -> RoutineMenuSheet(routine, editor, close) { onEdit(routine.id) } } },
                        onStart = { onStart(routine.id) },
                    )
                }
            }
            SectionTitle("기본 루틴")
            StarterRows(starters, state.exercises, onStarter)
            val all = state.exercises.visible
            SectionLink("종목 찾아보기", "전체 ${all.size}개", { onBrowse(null) })
            PartStrip(all, onBrowse)
            Rows(listOf(records.customExercises.size), Modifier.padding(top = 1.rem)) { count ->
                OptionRow("내 종목", value = "${count}개".takeIf { count > 0 }, onClick = onMyExercises)
            }
        }
    }
}

private const val NBSP = "\u00A0"

/** 루틴 한 개. 쓰는 부위, 지난 기록에서 계산한 숫자, 볼륨의 변화, 종목 그림 */
@Composable
private fun RoutineCard(
    routine: Routine,
    past: List<Workout>,
    exercises: Exercises,
    unit: WeightUnit,
    today: LocalDate,
    isNext: Boolean,
    onExercise: (String) -> Unit,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    onStart: () -> Unit,
) {
    val colors = LocalColors.current
    Column(Modifier.fillMaxWidth().padding(top = 1.rem, bottom = 1.125.rem)) {
        val title = @Composable { modifier: Modifier ->
            Column(modifier.press(RectangleShape, onClick = onOpen).heightIn(min = 3.rem), verticalArrangement = Arrangement.Center) {
                Txt(routine.name, textStyle(1.25, 800, 1.25, spacing = -0.02))
                val note = buildAnnotatedString {
                    if (isNext) {
                        colored("다음 차례", colors.cta)
                        // 빈칸의 폭(글자 크기의 0.251배)과 더해 0.5rem
                        withStyle(SpanStyle(letterSpacing = 0.2804.remText)) { append(NBSP) }
                    }
                    append(past.firstOrNull()?.let { "${agoText(dayOf(it.startAt), today)} · ${past.size}회 완료" } ?: "아직 기록 없음")
                }
                Txt(note, textStyle(0.875), Modifier.padding(top = 0.125.rem), color = colors.ink2)
            }
        }
        val buttons = @Composable {
            IconButton(SetiveIcon.More, "${routine.name} 메뉴", onMenu)
            StartButton("${routine.name} 시작", onStart)
        }
        if (LocalFit.current == Fit.Tiny) {
            WrapRow(Modifier.fillMaxWidth(), gap = 0.5.rem) {
                title(Modifier.grow(fraction = 1f))
                buttons()
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
                title(Modifier.weight(1f))
                buttons()
            }
        }
        if (routine.items.isEmpty()) {
            Txt("종목 없음", textStyle(), color = colors.ink2)
            return@Column
        }
        WrapRow(Modifier.padding(top = 0.75.rem, bottom = 1.rem).fillMaxWidth(), gap = 1.25.rem, lineGap = 0.75.rem) {
            BodyMap(normalizedLoad(routine.partSets(exercises)), Modifier.width(7.rem))
            Numbers(routine, past, exercises, unit, Modifier.grow(basis = 11.rem))
        }
        PictureStrip {
            routine.items.forEach { item ->
                val exercise = exercises[item.exerciseId]
                PictureCard(exercise.name, { onExercise(exercise.id) }, note = goalNote(item, exercise, unit)) { MotionFigure(exercise.figure()) }
            }
        }
    }
}

@Composable
private fun goalNote(item: RoutineItem, exercise: Exercise, unit: WeightUnit): AnnotatedString {
    val goal = item.sets.lead
    val parts = when {
        goal != null && goal.error(exercise.type) == null -> goal.parts(exercise.type, unit)
        goal != null && goal.reps.isNotEmpty() -> listOf(TextPart("${goal.reps}회", Tone.Reps))
        else -> emptyList()
    }.styled()
    return buildAnnotatedString {
        append(parts)
        if (parts.isNotEmpty()) append("\n")
        append("${item.sets.mainCount}세트")
    }
}

/** 세트 수, 평균 시간, 지난 볼륨, 최근 여섯 번의 볼륨 막대 */
@Composable
private fun Numbers(routine: Routine, past: List<Workout>, exercises: Exercises, unit: WeightUnit, modifier: Modifier) {
    val colors = LocalColors.current
    val volumes = remember(past, exercises, unit) { past.take(6).map { it.totals(exercises, unit).volume }.reversed() }
    val most = volumes.maxOrNull() ?: 0
    TwoColumns(modifier) {
        Stat("세트", AnnotatedString("${routine.setCount}"), colors.ink)
        if (past.isNotEmpty()) {
            val minutes = floor(past.map { it.durationMs }.average() / 60_000 + 0.5).toLong()
            Stat("평균 시간", buildAnnotatedString { append("$minutes"); small("분") }, colors.time)
        }
        if (most > 1) {
            Stat("지난 볼륨", buildAnnotatedString { append(grouped(volumes.last())); small(unit.label) }, colors.weight)
            if (volumes.size > 1) {
                val change = volumes.last() - volumes[volumes.lastIndex - 1]
                Column {
                    VolumeBars(volumes.map { it.toFloat() / most })
                    val note = buildAnnotatedString {
                        when {
                            change > 0 -> {
                                append("이전보다 ")
                                colored("▲ ${grouped(change)}${unit.label}", colors.done)
                            }
                            change < 0 -> append("이전보다 ▼ ${grouped(-change)}${unit.label}")
                            else -> append("이전과 같음")
                        }
                    }
                    Txt(note, textStyle(0.8125, lineHeight = 1.3), Modifier.padding(top = 0.1875.rem), color = colors.ink2)
                }
            }
        }
    }
}

@Composable
private fun VolumeBars(values: List<Float>) {
    val colors = LocalColors.current
    val widest = 0.75.rem
    val gap = 3.fixed
    val radius = 2.fixed
    Spacer(
        Modifier.fillMaxWidth().height(1.75.rem).drawBehind {
            val width = minOf(widest.toPx(), (size.width - gap.toPx() * (values.size - 1)) / values.size)
            values.forEachIndexed { i, value ->
                val top = size.height * (1 - value.coerceAtLeast(0.08f))
                val x = i * (width + gap.toPx())
                val corner = CornerRadius(radius.toPx())
                val shape = Path().apply { addRoundRect(RoundRect(x, top, x + width, size.height, corner, corner)) }
                drawPath(shape, if (i == values.lastIndex) colors.weight else colors.softened(colors.weight))
            }
        },
    )
}

/** 두 칸씩 놓고 앞 칸들의 폭을 가장 넓은 것에 맞춤. 같은 줄은 아래쪽 끝을 맞춤 */
@Composable
private fun TwoColumns(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val gap = 1.25.rem.roundToPx()
        val lineGap = 0.625.rem.roundToPx()
        val first = measurables.filterIndexed { i, _ -> i % 2 == 0 }.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }.coerceAtMost(constraints.maxWidth)
        val second = (constraints.maxWidth - first - gap).coerceAtLeast(0)
        // 폭을 점 단위로 올리며 생긴 자투리 때문에 줄이 바뀌지 않게 함
        val rows = measurables.mapIndexed { i, item -> item.measure(Constraints(maxWidth = if (i % 2 == 0) first else second + 1)) }.chunked(2)
        val heights = rows.map { row -> row.maxOf { it.height } }
        layout(constraints.maxWidth, heights.sum() + lineGap * (rows.size - 1)) {
            var y = 0
            rows.forEachIndexed { i, row ->
                row.forEachIndexed { c, item -> item.placeRelative(c * (first + gap), y + heights[i] - item.height) }
                y += heights[i] + lineGap
            }
        }
    }
}

/** 부위를 골라 종목 목록으로 가는 그림들 */
@Composable
private fun PartStrip(exercises: List<Exercise>, onPick: (BodyPart) -> Unit) {
    val colors = LocalColors.current
    PictureStrip(gap = 0.875.rem) {
        BodyPart.entries.forEach { part ->
            Column(
                Modifier.width(5.rem).press(RoundedCornerShape(Radius.medium.fixed)) { onPick(part) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(5.5.rem)) {
                    val sample = exercises.firstOrNull { it.name == "러닝머신" }
                    if (part == BodyPart.Cardio && sample != null) {
                        MotionFigure(sample.figure(), Modifier.fillMaxSize())
                    } else {
                        BodyMap(loadOf(part), Modifier.fillMaxWidth())
                    }
                }
                Txt(part.label, textStyle(0.9375, 700, 1.3), Modifier.padding(top = 0.25.rem))
                Txt("${exercises.count { it.part == part }}개", textStyle(0.8125), color = colors.ink2, beside = textStyle())
            }
        }
    }
}

@Composable
fun RoutineMenuSheet(routine: Routine, editor: RecordEditor, close: () -> Unit, onEdit: () -> Unit) {
    BottomSheet(routine.name, close) {
        MenuItem(SetiveIcon.Edit, "루틴 편집", {
            close()
            onEdit()
        })
        MenuItem(SetiveIcon.Copy, "루틴 복제", {
            close()
            editor.copyRoutine(routine.id)
        })
        MenuItem(SetiveIcon.Delete, "루틴 삭제", {
            close()
            editor.deleteRoutine(routine.id)
        }, danger = true)
    }
}
