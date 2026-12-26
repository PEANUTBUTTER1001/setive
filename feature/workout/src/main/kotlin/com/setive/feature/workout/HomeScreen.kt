package com.setive.feature.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Hero
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.MainTopBar
import com.setive.core.designsystem.Notice
import com.setive.core.designsystem.PictureRow
import com.setive.core.designsystem.Pretendard
import com.setive.core.designsystem.RecordRow
import com.setive.core.designsystem.RestPresets
import com.setive.core.designsystem.ResumeBar
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionLink
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.StartButton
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
import com.setive.core.designsystem.mapPictureWidth
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.remText
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.health.WatchActivity
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RoutineTurn
import com.setive.core.domain.workout.Week
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.agoText
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.doneCount
import com.setive.core.domain.workout.grouped
import com.setive.core.domain.workout.lengthText
import com.setive.core.domain.workout.mainCount
import com.setive.core.domain.workout.next
import com.setive.core.domain.workout.partSets
import com.setive.core.domain.workout.routineTurns
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.text
import com.setive.core.domain.workout.weekOf
import java.time.LocalDate

/** 앱의 첫 화면. 할 운동 하나를 크게 보여 줌 */
@Composable
fun HomeScreen(
    viewModel: WorkoutViewModel,
    state: RecordState.Ready,
    onOpenTimer: () -> Unit,
    /** 루틴이 하나도 없을 때 보여 줄 기본 루틴 목록 */
    starters: @Composable () -> Unit,
    loadNotice: @Composable (LoadProblem) -> Unit,
    onHelp: () -> Unit,
    /** 이번 주 통계 */
    onWeek: () -> Unit,
    onRoutine: (String) -> Unit,
    onRecords: () -> Unit,
    onRecord: (String) -> Unit,
    activity: WatchActivity,
    /** 오늘 걸음수. 읽을 수 없으면 null */
    steps: Int?,
    /** 오늘의 기록 */
    onToday: () -> Unit,
    /** 워치에만 있는 운동의 내용, 기록 추가, 안내 닫기 */
    onMissed: (WatchWorkout) -> Unit,
    onAddMissed: (WatchWorkout) -> Unit,
    onSkipMissed: (WatchWorkout) -> Unit,
) {
    val colors = LocalColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val today = rememberToday(viewModel.clock)
    val records = state.records
    val active = records.active
    val turns = remember(records.routines, records.workouts) { routineTurns(records.routines, records.workouts) }
    val next = turns.firstOrNull { it.routine.items.isNotEmpty() }
    // 기록 파일을 열지 못하는 동안에는 지난 기록에 관한 내용을 숨김
    val known = state.problem != LoadProblem.Unavailable
    Column(Modifier.fillMaxSize()) {
        MainTopBar("Setive") {
            Txt(dateText(today), textStyle(), Modifier.padding(end = 0.25.rem), color = colors.ink2)
            IconButton(SetiveIcon.Help, "도움말", onHelp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            if (known) ThisWeek(remember(records.workouts, today) { weekOf(records.workouts, today) }, onWeek)
            steps?.let { TodaySteps(it, records.health.stepGoal, activity.reachedGoal(today), onToday) }
            activity.missed?.takeIf { known }?.let {
                Notice(
                    "${dateText(dayOf(it.startAt))} 근력 운동 ${lengthText(it.durationMs)}", "워치에만 있는 운동입니다.", "기록 추가", { onAddMissed(it) },
                    Modifier.padding(top = 0.25.rem, bottom = 0.625.rem), onOpen = { onMissed(it) }, onClose = { onSkipMissed(it) },
                )
            }
            when {
                active != null -> ActiveHero(viewModel, state, active)
                next != null -> RoutineHero(viewModel, state, next, today, known)
                else -> FreeHero(viewModel)
            }
            val others = if (active != null) turns else turns - setOfNotNull(next)
            if (records.routines.isEmpty()) {
                SectionTitle("기본 루틴")
                starters()
            } else if (others.isNotEmpty()) {
                SectionTitle(if (active != null) "루틴으로 시작" else "다른 루틴")
                Rows(others) { turn ->
                    val routine = turn.routine
                    val last = turn.last?.let { agoText(dayOf(it.startAt), today) + " · " }.orEmpty()
                    PictureRow(
                        routine.name, "$last${routine.items.size}종목 · ${routine.setCount}세트", { onRoutine(routine.id) },
                        picture = { BodyMap(normalizedLoad(routine.partSets(state.exercises)), Modifier.width(mapPictureWidth)) },
                        trailing = { StartButton("${routine.name} 시작", { viewModel.request(Start.Routine(routine.id)) }) },
                    )
                }
            }
            SectionLink("휴식 타이머", "시간 직접 입력", onOpenTimer)
            RestPresets({ viewModel.request(Start.Timer(it)) }, action = " 타이머 시작")
            val recent = records.workouts.take(4)
            if (recent.isEmpty()) SectionTitle("최근 운동") else SectionLink("최근 운동", "전체 기록", onRecords)
            state.problem?.let { loadNotice(it) }
            when {
                !known -> Unit
                recent.isEmpty() -> if (state.problem == null) Txt("아직 운동 기록이 없습니다.", textStyle(), color = colors.ink2)
                else -> Rows(recent) { workout -> RecordRow(workout, state.exercises, settings.unit) { onRecord(workout.id) } }
            }
        }
    }
}

/** 오늘 걸음수. 목표가 있으면 채운 만큼을 막대로 표시 */
@Composable
private fun TodaySteps(steps: Int, goal: Int, reached: Boolean, onClick: () -> Unit) {
    val colors = LocalColors.current
    val tiny = LocalFit.current == Fit.Tiny
    val spoken = "오늘 ${grouped(steps.toLong())}걸음" + (if (goal > 0) ", 목표 ${grouped(goal.toLong())}걸음" + (if (reached) " 달성" else "") else "") + ", 오늘 기록 보기"
    val line = 1.fixed
    Column(
        Modifier
            .fillMaxWidth()
            .press(RectangleShape, onClick = onClick)
            .semantics { contentDescription = spoken }
            .drawBehind { drawRect(colors.line, size = Size(size.width, line.toPx())) }
            .heightIn(min = 3.rem)
            .padding(top = line + 0.625.rem),
        verticalArrangement = Arrangement.Center,
    ) {
        val label = @Composable { m: Modifier -> Txt("오늘", textStyle(0.9375), m, color = colors.ink2) }
        val count = @Composable { m: Modifier ->
            val number = buildAnnotatedString {
                append(grouped(steps.toLong()))
                addStyle(SpanStyle(letterSpacing = (if (goal > 0) 0.03 else 0.0625).remText), length - 1, length)
                withStyle(SpanStyle(fontFamily = Pretendard, fontSize = 0.875.remText, fontWeight = FontWeight(600), fontFeatureSettings = "")) {
                    append((if (goal > 0) " / ${grouped(goal.toLong())}" else "") + "걸음")
                }
            }
            val mark = 1.125.rem
            val indent = if (reached) TextIndent(firstLine = 1.375.remText) else null
            Box(m) {
                if (reached) Icon(SetiveIcon.Check, colors.steps, Modifier.padding(top = if (tiny) 0.1875.rem else 0.25.rem), size = mark)
                Txt(number, textStyle(1.125, 700, if (tiny) 1.3 else 1.4, number = true).merge(TextStyle(textIndent = indent)), color = colors.steps)
            }
        }
        val arrow = @Composable { Icon(SetiveIcon.Right, colors.ink, Modifier.outdent()) }
        if (tiny) label(Modifier.padding(bottom = 0.5.rem))
        Row(Modifier.padding(bottom = 0.5.rem), Arrangement.spacedBy(0.5.rem), Alignment.CenterVertically) {
            if (!tiny) label(Modifier.weight(1f))
            count(if (tiny) Modifier.weight(1f) else Modifier)
            arrow()
        }
        if (goal > 0) {
            val round = RoundedCornerShape(0.1875.rem)
            Box(Modifier.padding(top = 0.5.rem, bottom = 0.625.rem).fillMaxWidth().height(0.375.rem).background(colors.tile, round)) {
                Spacer(Modifier.fillMaxWidth((steps.toFloat() / goal).coerceIn(0f, 1f)).fillMaxHeight().background(colors.steps, round))
            }
        }
    }
}

@Composable
private fun ThisWeek(week: Week, onClick: () -> Unit) {
    val fit = LocalFit.current
    val modifier = Modifier
        .fillMaxWidth()
        .press(RectangleShape, onClick = onClick)
        .semantics { contentDescription = "이번 주 운동 ${week.workouts}회, 통계 보기" }
        .heightIn(min = 3.75.rem)
        .padding(top = 0.25.rem, bottom = 0.75.rem)
    val arrow = @Composable { Icon(SetiveIcon.Right, LocalColors.current.ink, Modifier.outdent()) }
    if (fit == Fit.Narrow || fit == Fit.Tiny) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(0.625.rem, Alignment.CenterVertically)) {
            Days(week, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(0.625.rem), verticalAlignment = Alignment.CenterVertically) {
                WeekTotal(week, Modifier.weight(1f), Alignment.Start)
                arrow()
            }
        }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(0.625.rem), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Days(week, Modifier.widthIn(max = 17.rem).fillMaxWidth()) }
            WeekTotal(week, Modifier, Alignment.End)
            arrow()
        }
    }
}

@Composable
private fun WeekTotal(week: Week, modifier: Modifier, align: Alignment.Horizontal) {
    val colors = LocalColors.current
    val trained = week.workouts > 0
    Column(modifier, horizontalAlignment = align) {
        Txt("${week.workouts}회", textStyle(1.125, 700, 1.2, number = true), color = if (trained) colors.done else colors.ink, beside = textStyle(lineHeight = 1.2))
        if (trained) {
            Txt(lengthText(week.totalMs), textStyle(0.75, 700, 1.2), color = colors.time)
        } else {
            Txt("이번 주", textStyle(0.75, lineHeight = 1.2), color = colors.ink2)
        }
    }
}

/** 이번 주의 하루하루. 운동한 날은 채우고 오늘은 테두리를 두름 */
@Composable
private fun Days(week: Week, modifier: Modifier) {
    val colors = LocalColors.current
    val size = if (LocalFit.current == Fit.Tiny) 1.rem else 1.625.rem
    val gap = 2.fixed
    Row(modifier) {
        week.days.forEach { day ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.25.rem)) {
                val ring = Modifier.drawBehind {
                    // 바탕색으로 2px 띄우고 두른 2px 테두리
                    listOf(2 to colors.ink, 1 to colors.background).forEach { (n, color) ->
                        val out = gap.toPx() * n
                        drawRoundRect(color, Offset(-out, -out), Size(this.size.width + out * 2, this.size.height + out * 2), CornerRadius(0.5.rem.toPx() + out))
                    }
                }
                Box(
                    Modifier
                        .size(size)
                        .then(if (day.today) ring else Modifier)
                        .background(if (day.trained) colors.done else colors.tile, RoundedCornerShape(0.5.rem)),
                    contentAlignment = Alignment.Center,
                ) { if (day.trained) Icon(SetiveIcon.Check, colors.surface, size = 1.rem, thickness = 3f) }
                Txt(day.name, textStyle(0.75, if (day.today) 800 else 400, 1.0), color = colors.ink2)
            }
        }
    }
}

/** 운동 중일 때 */
@Composable
private fun ActiveHero(viewModel: WorkoutViewModel, state: RecordState.Ready, workout: Workout) {
    Hero(Modifier.padding(top = 0.25.rem)) {
        val colors = LocalColors.current
        val tiny = LocalFit.current == Fit.Tiny
        val open by viewModel.session.openItem.collectAsStateWithLifecycle()
        val next = workout.next(open)
        val clock = elapsedText(workout.startAt, viewModel.clock)
        BoxWithConstraints {
            // 아주 좁으면 화면 폭의 16%
            val screen = with(LocalDensity.current) { constraints.maxWidth.toDp() } + 2.5.rem + Gutter * 2
            WrapRow(Modifier.fillMaxWidth(), gap = 1.rem, lineGap = 0.5.rem, vertical = Alignment.Top, spread = true) {
                Column {
                    Txt(workout.name, textStyle(1.25, 800, 1.2), Modifier.padding(top = 0.125.rem).semantics { heading() })
                    Txt(
                        clock, textStyle(if (tiny) screen.value * 0.16 / 16 else 3.75, 700, 1.0, number = true, spacing = -0.02),
                        Modifier.padding(vertical = 0.25.rem).semantics { contentDescription = "운동 시간 $clock" }, color = colors.time, maxLines = 1,
                    )
                }
                if (next != null) Box(Modifier.size(if (tiny) 4.rem else 6.5.rem)) { MotionFigure(state.exercises[next.item.exerciseId].figure(), Modifier.fillMaxSize(), moving = true) }
            }
        }
        val progress = buildAnnotatedString {
            if (workout.mainCount > 0) {
                colored("${workout.doneCount}", colors.done)
                append("/${workout.mainCount}세트")
            } else {
                append("종목 없음")
            }
            if (next != null) append(" · 다음 ${state.exercises[next.item.exerciseId].name} ${next.slot.name}")
        }
        Txt(progress, textStyle(0.9375), Modifier.padding(top = 0.5.rem), color = colors.ink2)
        SetiveButton("이어하기", viewModel::resume, Modifier.padding(top = 1.rem).fillMaxWidth(), size = 1.125, minHeight = 3.5.rem)
    }
}

/** 가장 오래 쉰 루틴 */
@Composable
private fun RoutineHero(viewModel: WorkoutViewModel, state: RecordState.Ready, turn: RoutineTurn, today: LocalDate, known: Boolean) {
    val routine = turn.routine
    StartHero(normalizedLoad(routine.partSets(state.exercises)), "루틴 시작", { viewModel.request(Start.Routine(routine.id)) }, onFree = { viewModel.request(Start.Free) }) {
        val colors = LocalColors.current
        val last = when {
            !known -> ""
            turn.last == null -> "아직 하지 않음\n"
            else -> agoText(dayOf(turn.last!!.startAt), today) + "\n"
        }
        Txt("다음 루틴", textStyle(1.0, 600, 1.15), Modifier.semantics { heading() }, color = colors.ink2)
        Txt(routine.name, textStyle(1.75, 800, 1.2, spacing = -0.02), Modifier.padding(top = 0.25.rem, bottom = 0.5.rem))
        Txt("$last${routine.items.size}종목 · ${routine.setCount}세트", textStyle(0.9375), color = colors.ink2)
    }
}

/** 루틴이 없을 때 */
@Composable
private fun FreeHero(viewModel: WorkoutViewModel) {
    StartHero(loadOf(BodyPart.FullBody), "운동 시작", { viewModel.request(Start.Free) }) {
        val colors = LocalColors.current
        Txt("자유 운동", textStyle(1.0, 600, 1.15), Modifier.semantics { heading() }, color = colors.ink2)
        Txt("운동 시간을 재면서\n종목을 고릅니다.", textStyle(0.9375), Modifier.padding(top = 0.25.rem), color = colors.ink2)
    }
}

@Composable
private fun StartHero(load: Map<BodyPart, Double>, action: String, onStart: () -> Unit, onFree: (() -> Unit)? = null, text: @Composable () -> Unit) {
    Hero(Modifier.padding(top = 0.25.rem)) {
        WrapRow(Modifier.fillMaxWidth(), gap = 1.rem, lineGap = 0.5.rem, vertical = Alignment.Top) {
            Column(Modifier.grow(basis = 9.rem)) { text() }
            BodyMap(load, Modifier.width(7.rem))
        }
        SetiveButton(
            action, onStart, Modifier.padding(top = 1.rem).fillMaxWidth(),
            icon = SetiveIcon.Play, filledIcon = true, size = 1.125, minHeight = 3.5.rem,
        )
        if (onFree != null) SetiveButton("자유 운동 시작", onFree, Modifier.padding(top = 0.25.rem).fillMaxWidth(), ButtonKind.Text)
    }
}

/** 다른 화면에서 진행 중인 운동으로 돌아가는 줄 */
@Composable
fun ResumeWorkout(viewModel: WorkoutViewModel, workout: Workout) = ResumeBar(workout.name, elapsedText(workout.startAt, viewModel.clock), viewModel::resume)
