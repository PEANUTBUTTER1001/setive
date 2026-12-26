package com.setive.feature.workout

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.AddButton
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.FigureFrame
import com.setive.core.designsystem.FilterChips
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.NoteText
import com.setive.core.designsystem.OptionRow
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.bleed
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.numberText
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.styled
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.TextPart
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.agoText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.doneCount
import com.setive.core.domain.workout.error
import com.setive.core.domain.workout.frequentExercises
import com.setive.core.domain.workout.item
import com.setive.core.domain.workout.label
import com.setive.core.domain.workout.lastTime
import com.setive.core.domain.workout.lead
import com.setive.core.domain.workout.mainCount
import com.setive.core.domain.workout.next
import com.setive.core.domain.workout.parts
import com.setive.core.domain.workout.problem
import com.setive.core.domain.workout.settings
import java.time.LocalDate
import kotlinx.coroutines.flow.map

/** 운동 진행 화면 */
@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel,
    state: RecordState.Ready,
    workout: Workout,
    phone: PhoneActions,
    /** 설정 화면의 알림 묶음을 엶 */
    onSettings: () -> Unit,
    onBack: () -> Unit,
    onPickExercises: () -> Unit,
    /** 종목 고르기를 열고 바로 검색 */
    onSearch: () -> Unit,
    onExercise: (String) -> Unit,
    /** 저장에 실패했을 때의 안내 자리 */
    saveNotice: @Composable () -> Unit,
    loadNotice: @Composable (LoadProblem) -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val open by viewModel.session.openItem.collectAsStateWithLifecycle()
    val next = workout.next(open)
    val today = rememberToday(viewModel.clock)
    Column(Modifier.fillMaxSize()) {
        WorkoutBar(workout.name, onBack, { viewModel.sheet.value = WorkoutSheet.WorkoutMenu }, viewModel::requestFinish)
        Progress(viewModel, workout)
        saveNotice()
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            if (workout.note.isNotEmpty()) NoteText(workout.note, Modifier.padding(vertical = 0.25.rem)) { viewModel.sheet.value = WorkoutSheet.Note(null) }
            if (state.problem != null) Box(Modifier.padding(bottom = 0.5.rem)) { loadNotice(state.problem!!) }
            PhoneNotice(viewModel, phone, onSettings, Modifier.padding(bottom = 0.625.rem))
            val first = workout.note.isEmpty() && state.problem == null && !hasPhoneNotice(viewModel)
            workout.items.forEachIndexed { i, item ->
                val exercise = state.exercises[item.exerciseId]
                if (item.id == open) {
                    OpenItem(viewModel, state, item, exercise, settings.unit, today, workout.items.size > 1, if (next?.item?.id == item.id) next.set.id else null) { onExercise(exercise.id) }
                } else {
                    if (i > 0 && workout.items[i - 1].id != open || i == 0 && !first) Line()
                    ClosedItem(item, exercise, settings.unit) { viewModel.session.open(item.id) }
                }
            }
            if (workout.routineId != null) {
                AddButton("종목 추가", onPickExercises)
            } else {
                QuickPick(viewModel, state, settings.unit, today, onPickExercises, onSearch)
            }
        }
    }
}

@Composable
private fun Line() = Spacer(Modifier.fillMaxWidth().height(1.fixed).background(LocalColors.current.line))

@Composable
private fun WorkoutBar(title: String, onBack: () -> Unit, onMenu: () -> Unit, onFinish: () -> Unit) {
    val fit = LocalFit.current
    val tiny = fit == Fit.Tiny
    val actions = @Composable {
        IconButton(SetiveIcon.More, "운동 메뉴", onMenu)
        SetiveButton(
            "종료", onFinish, if (tiny) Modifier.padding(end = 0.25.rem) else Modifier, ButtonKind.Text, small = true, size = 1.0,
            minHeight = if (tiny) 2.25.rem else 2.5.rem,
            padding = if (tiny) PaddingValues(0.5.rem, 0.25.rem) else PaddingValues(0.625.rem, 0.375.rem),
        )
    }
    if (fit != Fit.Narrow && !tiny) return TopBar(title, onBack) { actions() }
    Column(Modifier.fillMaxWidth().padding(start = 0.375.rem, end = 0.5.rem, top = 0.125.rem, bottom = 0.125.rem), verticalArrangement = Arrangement.spacedBy(0.25.rem)) {
        Row(horizontalArrangement = Arrangement.spacedBy(0.25.rem), verticalAlignment = Alignment.CenterVertically) {
            IconButton(SetiveIcon.Back, "뒤로", onBack)
            Spacer(Modifier.weight(1f))
            actions()
        }
        Txt(title, textStyle(0.9375, 700, 1.25), Modifier.fillMaxWidth().padding(start = 0.75.rem, end = 0.75.rem, bottom = 0.25.rem).semantics { heading() })
    }
}

/** 운동 시간과 세트 진행 */
@Composable
private fun Progress(viewModel: WorkoutViewModel, workout: Workout) {
    val colors = LocalColors.current
    val tiny = LocalFit.current == Fit.Tiny
    val clock = elapsedText(workout.startAt, viewModel.clock)
    WrapRow(
        Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, bottom = if (tiny) 0.25.rem else 0.75.rem),
        // Android 15부터 글 끝의 좁힌 자간을 폭에서 빼지 않아 그만큼 당김
        gap = (if (tiny) 0.5.rem else 1.25.rem) - if (Build.VERSION.SDK_INT >= 35) (if (tiny) 0.0275.rem else 0.07.rem) else 0.rem,
        lineGap = if (tiny) 0.125.rem else 0.25.rem,
    ) {
        Txt(
            clock, textStyle(if (tiny) 1.375 else 3.5, 700, 1.0, number = true, spacing = -0.02),
            Modifier.semantics { contentDescription = "운동 시간 $clock" }, color = colors.time, maxLines = 1,
        )
        if (workout.mainCount > 0) {
            Column(Modifier.grow(basis = if (tiny) 2.75.rem else 9.rem), verticalArrangement = Arrangement.spacedBy(if (tiny) 0.125.rem else 0.375.rem)) {
                val text = buildAnnotatedString {
                    colored("${workout.doneCount}", colors.done)
                    append(numberText("/${workout.mainCount}세트"))
                }
                Txt(text, textStyle(if (tiny) 0.75 else 0.9375, 700, number = true), Modifier.fillMaxWidth(), align = if (tiny) TextAlign.Start else TextAlign.End)
                SetProgress(workout.items.map { item -> item.sets.filter { it.isMain }.map { it.done } }.filter { it.isNotEmpty() }, tiny)
            }
        }
    }
}

/** 종목마다 묶은 세트 칸. 끝낸 세트를 채움 */
@Composable
private fun SetProgress(groups: List<List<Boolean>>, tiny: Boolean) {
    val colors = LocalColors.current
    val between = if (tiny) 3.fixed else 7.fixed
    val gap = if (tiny) 1.fixed else 2.fixed
    val radius = 2.fixed
    val line = 1.fixed
    Spacer(
        Modifier.fillMaxWidth().height(0.5.rem).drawBehind {
            val unit = (size.width - between.toPx() * (groups.size - 1)) / groups.sumOf { it.size }
            var x = 0f
            groups.forEach { sets ->
                val width = (unit * sets.size - gap.toPx() * (sets.size - 1)) / sets.size
                sets.forEachIndexed { i, done ->
                    val left = x + i * (width + gap.toPx())
                    val corner = CornerRadius(radius.toPx())
                    drawRoundRect(if (done) colors.done else colors.surface, Offset(left, 0f), Size(width, size.height), corner)
                    if (!done) {
                        val w = line.toPx()
                        drawRoundRect(colors.control, Offset(left + w / 2, w / 2), Size(width - w, size.height - w), CornerRadius(radius.toPx() - w / 2), Stroke(w))
                    }
                }
                x += unit * sets.size + between.toPx()
            }
        },
    )
}

@Composable
private fun ClosedItem(item: WorkoutItem, exercise: Exercise, unit: WeightUnit, onOpen: () -> Unit) {
    val colors = LocalColors.current
    val sets = item.sets
    val all = sets.isNotEmpty() && sets.all { it.done }
    val count = "${sets.doneCount}/${sets.mainCount}"
    Row(
        Modifier.fillMaxWidth().press(RectangleShape, onClick = onOpen).semantics { stateDescription = "접힘" }.heightIn(min = 3.75.rem).padding(vertical = 0.5.rem),
        horizontalArrangement = Arrangement.spacedBy(0.5.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FigureFrame { MotionFigure(exercise.figure()) }
        Column(Modifier.weight(1f)) {
            Txt(exercise.name, textStyle(1.0625, 700, 1.3), beside = textStyle(lineHeight = 1.3))
            val now = sets.firstOrNull { !it.done } ?: sets.firstOrNull()
            val summary = when {
                now == null -> emptyList()
                now.error(exercise.type) != null -> listOf(TextPart("${sets.mainCount}세트"))
                else -> now.parts(exercise.type, unit)
            } + if (item.note.isNotEmpty()) listOf(TextPart(" · 메모")) else emptyList()
            if (summary.isNotEmpty()) Txt(summary.styled(), textStyle(0.875, lineHeight = 1.3), color = colors.ink2)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(0.25.rem), verticalAlignment = Alignment.CenterVertically) {
            if (all) Icon(SetiveIcon.Check, colors.done)
            Txt(count, textStyle(1.0, 700, 1.0, number = true, tabular = false), color = if (all) colors.done else colors.ink, maxLines = 1)
        }
        Icon(SetiveIcon.Down, colors.ink, Modifier.outdent(0.3125.rem))
    }
}

@Composable
private fun OpenItem(
    viewModel: WorkoutViewModel,
    state: RecordState.Ready,
    item: WorkoutItem,
    exercise: Exercise,
    unit: WeightUnit,
    today: LocalDate,
    follow: Boolean,
    turn: String?,
    onExercise: () -> Unit,
) {
    val colors = LocalColors.current
    val fit = LocalFit.current
    val narrow = fit == Fit.Narrow || fit == Fit.Tiny
    val last = remember(state.records.workouts, item.exerciseId) { lastTime(item.exerciseId, state.records.workouts) }
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(item.id) { if (follow) view.bringIntoView() }
    Column(
        Modifier
            .bringIntoViewRequester(view)
            .bleed()
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(Radius.large.fixed))
            .padding(horizontal = Gutter, vertical = 0.75.rem),
    ) {
        val picture = @Composable {
            Box(
                Modifier
                    .padding(end = 0.5.rem)
                    .size(if (fit == Fit.Tiny) 3.rem else 5.5.rem)
                    .press(RoundedCornerShape(Radius.medium.fixed), onClick = onExercise)
                    .background(colors.tile)
                    .semantics { contentDescription = "${exercise.name} 동작 보기" }
                    .padding(0.375.rem),
                propagateMinConstraints = true,
            ) { MotionFigure(exercise.figure(), moving = true) }
        }
        val name = @Composable { m: Modifier -> Txt(exercise.name, textStyle(1.375, 800, 1.2, spacing = -0.02), m.semantics { heading() }) }
        val more = @Composable { IconButton(SetiveIcon.More, "${exercise.name} 메뉴", { viewModel.sheet.value = WorkoutSheet.ItemMenu(item.id) }, Modifier.outdent(1.rem)) }
        Row(horizontalArrangement = Arrangement.spacedBy(0.25.rem), verticalAlignment = Alignment.CenterVertically) {
            picture()
            if (narrow) Spacer(Modifier.weight(1f)) else name(Modifier.weight(1f))
            more()
        }
        if (narrow) name(Modifier.fillMaxWidth().padding(top = 0.75.rem))
        WrapRow(Modifier.fillMaxWidth(), gap = 1.rem, lineGap = 0.rem) {
            LinkButton("휴식 ${durationText(viewModel.session.restSec(item))}", SetiveIcon.Timer, colors.sun) { viewModel.sheet.value = WorkoutSheet.RestTime(item.id) }
            if (exercise.usesPlates) LinkButton("원판", SetiveIcon.Plate) { viewModel.openPlates(item.id) }
            LinkButton("지난 기록", onClick = onExercise)
            if (item.newGoal) {
                Box(Modifier.background(colors.selected, RoundedCornerShape(Radius.small.fixed)).padding(horizontal = 0.5.rem, vertical = 0.125.rem)) {
                    Txt("새 목표 적용", textStyle(0.8125, 700))
                }
            }
        }
        if (item.note.isNotEmpty()) NoteText(item.note, Modifier.padding(top = 0.25.rem)) { viewModel.sheet.value = WorkoutSheet.Note(item.id) }
        SetTable(viewModel, item, exercise, unit, last?.sets, last?.let { agoText(dayOf(it.workout.startAt), today) }, turn)
        AddButton("세트 추가", { viewModel.session.addSet(item.id) })
    }
}

@Composable
private fun LinkButton(label: String, icon: SetiveIcon? = null, iconColor: Color? = null, onClick: () -> Unit) {
    val colors = LocalColors.current
    Row(
        Modifier.press(RectangleShape, onClick = onClick).heightIn(min = 3.rem),
        horizontalArrangement = Arrangement.spacedBy(0.25.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, iconColor ?: colors.ink2)
        Txt(label, textStyle(0.875, 600), color = colors.ink2)
    }
}

/** 운동 중에 자주 한 종목부터 바로 추가 */
@Composable
private fun QuickPick(viewModel: WorkoutViewModel, state: RecordState.Ready, unit: WeightUnit, today: LocalDate, onAll: () -> Unit, onSearch: () -> Unit) {
    val colors = LocalColors.current
    val tiny = LocalFit.current == Fit.Tiny
    var part by rememberSaveable { mutableStateOf<BodyPart?>(null) }
    val list = remember(state.records.workouts, state.records.active?.items?.map { it.exerciseId }, state.exercises, part) {
        state.records.frequentExercises(state.exercises, part)
    }
    Column {
        WrapRow(Modifier.fillMaxWidth().padding(top = 1.25.rem, bottom = 0.25.rem), gap = 0.rem, spread = true) {
            Txt("종목 고르기", textStyle(weight = 700), Modifier.semantics { heading() })
            SetiveButton("검색", onSearch, Modifier.outdent(0.625.rem), ButtonKind.Text, icon = SetiveIcon.Search, description = "종목 검색")
        }
        FilterChips(listOf("자주 한 종목") + BodyPart.entries.map { it.label }, part?.let { it.ordinal + 1 } ?: 0, { part = BodyPart.entries.getOrNull(it - 1) })
        Rows(list + null) { exercise ->
            if (exercise == null) return@Rows OptionRow("전체 종목", onClick = onAll)
            WrapRow(
                Modifier
                    .fillMaxWidth()
                    .press(RectangleShape) { viewModel.session.add(listOf(exercise.id), open = true) }
                    .semantics { contentDescription = "${exercise.name} 추가" }
                    .heightIn(min = 3.75.rem)
                    .padding(vertical = 0.625.rem),
                gap = 0.75.rem,
            ) {
                FigureFrame { MotionFigure(exercise.figure()) }
                Column(if (tiny) Modifier.grow(fraction = 0.55f) else Modifier.grow(basis = 1.rem)) {
                    Txt(exercise.name, textStyle(1.0, 700, 1.3))
                    val last = remember(state.records.workouts, exercise.id) { lastTime(exercise.id, state.records.workouts) }
                    val note = if (last == null) {
                        listOf(TextPart("${exercise.part.label} · ${exercise.equipment.label}"))
                    } else {
                        listOf(TextPart(agoText(dayOf(last.workout.startAt), today) + " · ")) + last.sets.lead!!.parts(exercise.type, unit)
                    }
                    Txt(note.styled(), textStyle(0.875, lineHeight = 1.3), color = colors.ink2)
                }
                Icon(SetiveIcon.Plus, colors.cta, Modifier.outdent(if (tiny) 0.rem else 0.25.rem).padding(bottom = 0.36.rem).clearAndSetSemantics { })
            }
        }
    }
}
