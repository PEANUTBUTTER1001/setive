package com.setive.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.EmptyState
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.MainTopBar
import com.setive.core.designsystem.Pretendard
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.RecordRow
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.bleed
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.pick
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.remText
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.DayWeight
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.health.ofKg
import com.setive.core.domain.health.summary
import com.setive.core.domain.health.walkSummary
import com.setive.core.domain.workout.Period
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Span
import com.setive.core.domain.workout.StatMetric
import com.setive.core.domain.workout.WEEKDAYS
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.grouped
import com.setive.core.domain.workout.inSpan
import com.setive.core.domain.workout.lengthText
import com.setive.core.domain.workout.monthDay
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.totalsOf
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.trimmed
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/** 기록 탭에서 보던 자리. 다른 탭이나 상세 화면에 다녀와도 유지 */
data class RecordsView(
    val stats: Boolean = false,
    /** 고르지 않았으면 이번 달 */
    val month: YearMonth? = null,
    /** 고르지 않았으면 그 달에 마지막으로 운동한 날 */
    val day: LocalDate? = null,
    val period: Period = Period.Week,
    /** 몇 번째 전 기간인지 */
    val back: Int = 0,
    val metric: StatMetric = StatMetric.Sets,
    /** 펼쳐 둔 부위 */
    val part: BodyPart? = null,
) {
    fun ofDay(day: LocalDate) = copy(month = YearMonth.from(day), day = day)
    fun thisWeek() = copy(stats = true, period = Period.Week, back = 0)

    companion object {
        val Saver = listSaver<RecordsView, Any?>(
            save = { listOf(it.stats, it.month?.toString(), it.day?.toString(), it.period.name, it.back, it.metric.name, it.part?.name) },
            restore = {
                RecordsView(
                    it[0] as Boolean, (it[1] as String?)?.let(YearMonth::parse), (it[2] as String?)?.let(LocalDate::parse),
                    Period.valueOf(it[3] as String), it[4] as Int, StatMetric.valueOf(it[5] as String), (it[6] as String?)?.let(BodyPart::valueOf),
                )
            },
        )
    }
}

/** 기록 탭. 날짜별 목록과 기간별 통계 */
@Composable
fun RecordsScreen(
    state: RecordState.Ready,
    view: RecordsView,
    onView: (RecordsView) -> Unit,
    today: LocalDate,
    clock: () -> Long,
    onRecord: (String) -> Unit,
    onExercise: (String) -> Unit,
    onHome: () -> Unit,
    /** 고른 날에 한 운동을 추가 */
    onAdd: (LocalDate) -> Unit,
    /** 표시할 체중. 날짜순 */
    weights: List<DayWeight>,
    onWeigh: (LocalDate) -> Unit,
    onWeights: () -> Unit,
    watch: WatchView,
    loadNotice: @Composable (LoadProblem) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        MainTopBar("기록") {
            Segments(listOf(Segment("캘린더"), Segment("통계")), if (view.stats) 1 else 0, { onView(view.copy(stats = it == 1)) }, "보기", Modifier.padding(end = 0.75.rem))
        }
        key(view.stats) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
                state.problem?.let { loadNotice(it) }
                // 기록 파일을 열지 못하는 동안에는 기록이 없는 것처럼 보이지 않게 함
                if (state.problem == LoadProblem.Unavailable) return@Column
                if (view.stats) Stats(state, view, onView, today, clock, onRecord, onExercise, weights, onWeights, watch) else Calendar(state, view, onView, today, onRecord, onHome, onAdd, weights, onWeigh, watch)
            }
        }
    }
}

@Composable
private fun ColumnScope.Calendar(
    state: RecordState.Ready,
    view: RecordsView,
    onView: (RecordsView) -> Unit,
    today: LocalDate,
    onRecord: (String) -> Unit,
    onHome: () -> Unit,
    onAdd: (LocalDate) -> Unit,
    weights: List<DayWeight>,
    onWeigh: (LocalDate) -> Unit,
    watch: WatchView,
) {
    val colors = LocalColors.current
    val workouts = state.records.workouts
    val unit = state.records.settings.unit
    val month = view.month ?: YearMonth.from(today)
    val byDay = remember(workouts) { workouts.groupBy { dayOf(it.startAt) } }
    val totals = remember(workouts, state.exercises, unit, month) { totalsOf(workouts.inSpan(Span(month.atDay(1), month.plusMonths(1).atDay(1))), state.exercises, unit) }
    val day = view.day ?: totals.workouts.firstOrNull()?.let { dayOf(it.startAt) } ?: if (month == YearMonth.from(today)) today else month.atDay(1)

    MonthBar(month, today) { onView(view.copy(month = it, day = null)) }
    if (totals.workouts.isNotEmpty()) {
        WrapRow(Modifier.fillMaxWidth().padding(bottom = 0.375.rem), gap = 1.rem, lineGap = 0.rem, center = true) {
            Txt("${totals.workouts.size}회", textStyle(0.9375, 700), color = colors.done)
            Txt(lengthText(totals.durationMs), textStyle(0.9375, 700), color = colors.time)
            if (totals.hasVolume) Txt(grouped(totals.volume) + unit.label, textStyle(0.9375, 700), color = colors.weight)
        }
    }
    MonthGrid(month) { date ->
        Day(date, byDay[date].orEmpty().size, selected = date == day, today = date == today, others = watch.activity.marks[date] ?: 0) { onView(view.copy(month = month, day = date)) }
    }
    SectionTitle(dateText(day))
    DayFacts(watch.activity.stepsOn(day), watch.activity.reachedGoal(day), weights.firstOrNull { it.day == day }, unit)
    val records = byDay[day].orEmpty()
    when {
        records.isNotEmpty() -> Rows(records) { workout -> RecordRow(workout, state.exercises, unit) { onRecord(workout.id) } }
        workouts.isNotEmpty() -> Txt("이날은 기록이 없습니다.", textStyle(), color = colors.ink2)
        else -> EmptyState("아직 기록이 없습니다", "운동을 끝내면 날짜에 표시됩니다.", "운동 시작하러 가기", onHome, Modifier.pullUp(1.5.rem))
    }
    if (day <= today) {
        val weighed = state.records.weights.any { it.day == day }
        WrapRow(Modifier.fillMaxWidth().padding(top = 0.25.rem).outdent(end = 0.rem, start = 0.25.rem), gap = 0.25.rem) {
            SetiveButton(
                "운동 추가", { onAdd(day) }, kind = ButtonKind.Text, icon = SetiveIcon.Plus,
                padding = PaddingValues(start = 0.25.rem, end = 0.625.rem, top = 0.5.rem, bottom = 0.5.rem),
            )
            SetiveButton(if (weighed) "체중 수정" else "체중 기록", { onWeigh(day) }, kind = ButtonKind.Text, icon = if (weighed) SetiveIcon.Edit else SetiveIcon.Plus)
        }
    }
    OtherWorkouts(remember(watch.activity, day) { watch.activity.othersOn(day) }, watch)
}

/** Setive에 없는 그날의 워치 운동. 걷기가 여럿이면 한 줄로 묶어 맨 뒤에 둠 */
@Composable
private fun OtherWorkouts(workouts: List<WatchWorkout>, watch: WatchView) {
    if (workouts.isEmpty()) return
    LaunchedEffect(workouts) { watch.onNeed(workouts) }
    val (walks, others) = workouts.partition { it.type == Activity.Walk }
    SectionTitle("다른 운동")
    Rows(others.map(::listOf) + listOf(walks).filter { it.isNotEmpty() }) { group ->
        val one = group.singleOrNull()
        WatchRow(one?.type?.label ?: "${Activity.Walk.label} ${group.size}회", one?.summary() ?: group.walkSummary()) { watch.onOpen(group) }
    }
    SourceNote(workouts)
}

/** 고른 날의 걸음수, 목표 달성, 체중. 없는 값은 뺌 */
@Composable
private fun DayFacts(steps: Int?, reached: Boolean, weight: DayWeight?, unit: WeightUnit) {
    if (steps == null && weight == null) return
    // 줄 높이는 큰 숫자가 정하므로 숫자의 모양을 바탕으로 하고 나머지 글을 작게 씀
    val number = textStyle(1.25, 700, number = true)
    val plain = SpanStyle(fontFamily = Pretendard, fontSize = 0.9375.remText, fontWeight = FontWeight(400), fontFeatureSettings = "")
    val teal = LocalColors.current.steps

    fun words(text: String) = AnnotatedString(text, plain)

    /** 큰 숫자와 조금 띄운 단위 */
    fun amount(text: String, unit: String, color: Color = Color.Unspecified) = buildAnnotatedString {
        withStyle(SpanStyle(color = color)) { append(text) }
        addStyle(SpanStyle(letterSpacing = 0.125.remText), length - 1, length)
        append(words(unit))
    }
    val none = AnnotatedString("")
    val walked = steps?.let { amount(grouped(it.toLong()), "걸음", teal) } ?: none
    val body = weight?.let { words("체중 ") + amount(trimmed(unit.ofKg(it.kg)), unit.label) } ?: none
    val fact = @Composable { text: AnnotatedString, m: Modifier -> Txt(text, number, m) }
    val room = Modifier.padding(bottom = 0.5.rem)
    if (reached) {
        WrapRow(room.semantics(mergeDescendants = true) { }, gap = 0.25.rem, lineGap = 0.rem, baseline = true) {
            fact(walked + words(" ·"), Modifier)
            GoalReached("목표 달성", 0.9375)
            if (weight != null) fact(words("· ") + body, Modifier)
        }
    } else {
        fact(if (steps != null && weight != null) walked + words(" · ") + body else walked + body, room)
    }
}

/** 위의 내용 쪽으로 당겨 올림. 아래에 오는 내용도 함께 올라감 */
private fun Modifier.pullUp(by: Dp) = layout { measurable, constraints ->
    val item = measurable.measure(constraints)
    layout(item.width, item.height - by.roundToPx()) { item.placeRelative(0, -by.roundToPx()) }
}

/** 보는 달과 앞뒤 달로 가는 버튼. 다음 달은 이번 달까지만 */
@Composable
internal fun MonthBar(month: YearMonth, today: LocalDate, onMonth: (YearMonth) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    IconButton(SetiveIcon.Back, "이전 달", { onMonth(month.minusMonths(1)) })
    Txt("${month.year}년 ${month.monthValue}월", textStyle(1.125, 700), Modifier.weight(1f).semantics { heading() }, align = TextAlign.Center)
    IconButton(SetiveIcon.Right, "다음 달", { onMonth(month.plusMonths(1)) }, enabled = month < YearMonth.from(today))
}

/** 요일과 그달의 날짜 */
@Composable
internal fun MonthGrid(month: YearMonth, day: @Composable (LocalDate) -> Unit) = WeekGrid(Modifier.bleed(Gutter - 6.fixed)) {
    WEEKDAYS.forEach { Txt("$it", textStyle(0.8125), Modifier.padding(vertical = 0.25.rem), color = LocalColors.current.ink2, align = TextAlign.Center) }
    repeat(month.atDay(1).dayOfWeek.value % 7) { Spacer(Modifier) }
    for (n in 1..month.lengthOfMonth()) day(month.atDay(n))
}

/** 날짜 한 칸. 운동한 횟수를 채운 막대로, Setive에 없는 워치 운동([others])을 빈 막대로 모두 세 개까지 표시. 횟수를 보여 주지 않는 달력에서는 [times]가 null */
@Composable
internal fun Day(date: LocalDate, times: Int?, selected: Boolean, today: Boolean, enabled: Boolean = true, others: Int = 0, onClick: () -> Unit) {
    val count = times ?: 0
    val colors = LocalColors.current
    val edge = 2.fixed
    val ink = if (selected) colors.onCta else if (count > 0) colors.done else colors.ink
    val fill = if (selected) colors.cta else if (count > 0) colors.doneSoft else null
    val round = RoundedCornerShape((Radius.medium - 2).fixed)
    Column(
        Modifier
            .alpha(if (enabled) 1f else 0.35f)
            .pick(RoundedCornerShape(Radius.medium.fixed), selected, enabled, onClick = onClick)
            .semantics { contentDescription = monthDay(date) + (if (count > 0) ", 운동 ${count}회" else "") + (if (others > 0) ", 다른 운동 ${others}회" else "") + if (today) ", 오늘" else "" }
            .heightIn(min = 3.rem)
            .padding(edge)
            .then(if (fill != null) Modifier.background(fill, round) else Modifier)
            .then(if (today && !selected) Modifier.border(edge, colors.control, round) else Modifier),
        verticalArrangement = Arrangement.spacedBy(0.1875.rem, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Txt("${date.dayOfMonth}", textStyle(1.0, if (count > 0 && !selected) 800 else 600, 1.0, number = true, tabular = false), Modifier.semantics { hideFromAccessibility() }, color = ink)
        if (times != null) Row(Modifier.height(0.375.rem), Arrangement.spacedBy(2.fixed)) {
            val width = if (LocalFit.current == Fit.Tiny) 0.4375.rem else 0.75.rem
            // 칸이 좁으면 모두 같은 폭으로 줄임
            val bar = Modifier.weight(1f, fill = false).width(width).fillMaxHeight()
            val shape = RoundedCornerShape(2.fixed)
            repeat(minOf(count, 3)) { Spacer(bar.background(ink, shape)) }
            repeat(minOf(others, 3 - count)) { Spacer(bar.border(1.5.fixed, ink, shape)) }
        }
    }
}

/** 한 줄에 일곱 칸. 폭을 똑같이 나눔 */
@Composable
private fun WeekGrid(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier.fillMaxWidth()) { items, constraints ->
        fun x(column: Int) = (constraints.maxWidth * column / 7f).roundToInt()
        val rows = items.mapIndexed { i, item -> item.measure(Constraints.fixedWidth(x(i % 7 + 1) - x(i % 7))) }.chunked(7)
        layout(constraints.maxWidth, rows.sumOf { row -> row.maxOf { it.height } }) {
            var y = 0
            rows.forEach { row ->
                row.forEachIndexed { i, it -> it.placeRelative(x(i), y) }
                y += row.maxOf { it.height }
            }
        }
    }
}
