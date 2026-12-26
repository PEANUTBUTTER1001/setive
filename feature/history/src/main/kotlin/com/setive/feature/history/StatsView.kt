package com.setive.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.setive.core.designsystem.FigureFrame
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.OptionRow
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.RecordRow
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Stat
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.bleed
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.figure.BodyMap
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.figure.normalizedLoad
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.of
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.pick
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.rowPadding
import com.setive.core.designsystem.small
import com.setive.core.designsystem.softened
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.DayWeight
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.health.bodyText
import com.setive.core.domain.health.kilometersText
import com.setive.core.domain.health.tenths
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.workout.PartExercise
import com.setive.core.domain.workout.PartTotals
import com.setive.core.domain.workout.Period
import com.setive.core.domain.workout.PeriodTotals
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.StatMetric
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.grouped
import com.setive.core.domain.workout.inSpan
import com.setive.core.domain.workout.lengthText
import com.setive.core.domain.workout.minutesText
import com.setive.core.domain.workout.previousTotals
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.text
import com.setive.core.domain.workout.tone
import com.setive.core.domain.workout.totalsOf
import com.setive.core.domain.workout.trimmed
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

/** 기간별 합계, 이전 기간과의 비교, 추이, 부위별 세트 */
@Composable
internal fun ColumnScope.Stats(
    state: RecordState.Ready,
    view: RecordsView,
    onView: (RecordsView) -> Unit,
    today: LocalDate,
    clock: () -> Long,
    onRecord: (String) -> Unit,
    onExercise: (String) -> Unit,
    weights: List<DayWeight>,
    onWeights: () -> Unit,
    watch: WatchView,
) {
    val colors = LocalColors.current
    val workouts = state.records.workouts
    val unit = state.records.settings.unit
    val (period, back) = view.period to view.back
    val now = remember(workouts, state.exercises, unit, period, back, today) { totalsOf(workouts.inSpan(period.span(today, back)), state.exercises, unit) }
    val before = remember(workouts, state.exercises, unit, period, back, today) { previousTotals(workouts, state.exercises, unit, period, back, clock()) }
    // 막대 한 벌에 들어가는 기간. 이전 기간으로 넘어가면 한 벌씩 바뀜
    val first = back / period.shown * period.shown
    val shown = remember(workouts, state.exercises, unit, period, first, today) {
        (first + period.shown - 1 downTo first).map { it to totalsOf(workouts.inSpan(period.span(today, it)), state.exercises, unit) }
    }
    fun select(at: Int) = onView(view.copy(back = at.coerceAtLeast(0)))

    Segments(Period.entries.map { Segment(it.label) }, period.ordinal, { onView(view.copy(period = Period.entries[it], back = 0)) }, "기간 단위", Modifier.padding(top = 0.5.rem), full = true)
    Row(Modifier.padding(top = 0.5.rem), verticalAlignment = Alignment.CenterVertically) {
        IconButton(SetiveIcon.Back, "이전 기간", { select(back + 1) })
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Txt(period.name(today, back), textStyle(1.125, 700, 1.25), Modifier.fillMaxWidth(), align = TextAlign.Center)
            val nickname = if (back == 0) period.now else if (back == 1) period.previous else ""
            if (nickname.isEmpty()) Spacer(Modifier.height(0.8125.rem)) else Txt(nickname, textStyle(0.8125, 500, 1.25), Modifier.fillMaxWidth(), color = colors.ink2, align = TextAlign.Center)
        }
        IconButton(SetiveIcon.Right, "다음 기간", { select(back - 1) }, enabled = back > 0)
    }

    val past = if (back == 0 && period != Period.Day) "${period.previous} 이맘때" else period.before
    fun change(now: Long, before: Long, text: (Long) -> String) = buildAnnotatedString {
        if (now == before) {
            append(if (past.endsWith("날") || past.endsWith("달")) "${past}과 같음" else "${past}와 같음")
        } else {
            append("${past}보다 ")
            // 화살표와 값은 한 줄에 둠
            val gap = text(abs(now - before)).replace(' ', '\u00A0')
            if (now > before) colored("▲\u00A0$gap", colors.done) else append("▼\u00A0$gap")
        }
    }
    val days = buildAnnotatedString {
        append(if (period == Period.Day) "${now.workouts.size}회" else "${now.days}일")
        if (period != Period.Day && now.workouts.size > now.days) small(" ${now.workouts.size}회", 600)
    }
    val sets = buildAnnotatedString {
        append("${now.sets}")
        if (now.reps > 0) {
            small(" ", 600)
            withStyle(SpanStyle(color = colors.reps)) { small(grouped(now.reps.toLong()) + "회") }
        }
    }
    val volume = buildAnnotatedString {
        append(grouped(now.volume))
        small(unit.label, 600)
    }
    Cells(
        {
            Stat(
                if (period == Period.Day) "운동" else "운동한 날", days, colors.ink,
                note = if (period == Period.Day) change(now.workouts.size.toLong(), before.workouts.size.toLong()) { "${it}회" } else change(now.days.toLong(), before.days.toLong()) { "${it}일" },
            )
        },
        { Stat("운동 시간", AnnotatedString(minutesText(now.minutes)), colors.time, note = change(now.minutes, before.minutes, ::minutesText)) },
        { Stat("세트", sets, colors.done, note = change(now.sets.toLong(), before.sets.toLong()) { "${it}세트" }) },
        { Stat("볼륨", volume, colors.weight, note = change(now.volume, before.volume) { grouped(it) + unit.label }) },
    )

    @Composable
    fun Bars(value: (PeriodTotals) -> Long, text: (Long) -> String, short: (Long) -> String, label: String, color: Color, height: Dp) = Trend(
        shown.map { (at, totals) -> TrendBar(value(totals), period.tick(today, at), "${period.name(today, at)}, ${text(value(totals))}", selected = at == back) },
        short, label, color, height,
    ) { select(shown[it].first) }

    val metric = view.metric
    SectionTitle("추이") {
        Segments(StatMetric.entries.map { Segment(it.label) }, metric.ordinal, { onView(view.copy(metric = StatMetric.entries[it])) }, "추이 기준", small = true)
    }
    Bars(metric::of, { metric.text(it, unit) }, metric::shortText, "${period.label} ${metric.label} 추이", colors.of(metric.tone), 7.5.rem)

    SectionTitle("부위별 세트")
    if (now.parts.isEmpty()) {
        Txt(if (workouts.isEmpty()) "아직 운동 기록이 없습니다." else "이 기간에는 운동 기록이 없습니다.", textStyle(), color = colors.ink2)
    } else {
        PartsMap(now)
        val widest = now.parts.values.maxOf { it.main + it.helping }
        Rows(now.rankedParts) { (part, totals) ->
            val open = view.part == part
            Column {
                PartRow(part, totals, now.sets, widest, open) { onView(view.copy(part = part.takeUnless { open })) }
                if (open) {
                    Column(Modifier.padding(bottom = 0.75.rem)) {
                        Txt("${part.label} ${period.label} 추이", textStyle(0.9375, 700), Modifier.padding(vertical = 0.25.rem).semantics { heading() })
                        Bars({ it.parts[part]?.main?.toLong() ?: 0 }, { "${it}세트" }, { "$it" }, "${part.label} 세트 추이", colors.done, 5.rem)
                        totals.exercises.forEach { use ->
                            OptionRow(use.exercise.name, note = use.text(unit), leading = { FigureFrame { MotionFigure(use.exercise.figure()) } }, onClick = { onExercise(use.exercise.id) })
                        }
                    }
                }
            }
        }
        val rest = BodyPart.entries.filter { it !in now.parts }
        if (rest.isNotEmpty()) Txt("하지 않은 부위: ${rest.joinToString { it.label }}", textStyle(0.875), Modifier.padding(top = 0.5.rem), color = colors.ink2)
    }
    val weight: @Composable () -> Unit = { LinkRow("체중", weights.lastOrNull()?.let { unit.bodyText(it.kg) } ?: "기록 없음", onWeights) }
    if (HealthItem.Steps in watch.items || HealthItem.Exercise in watch.items) {
        ActivityStats(watch, state.records.health.stepGoal, period, back, today, shown.map { it.first }, ::select, ::change, weight)
    } else {
        SectionTitle("몸")
        Rows(listOf(weight)) { it() }
    }
    if (now.workouts.isNotEmpty()) {
        SectionTitle("이 기간의 운동")
        Rows(now.workouts) { workout -> RecordRow(workout, state.exercises, unit) { onRecord(workout.id) } }
    }
    Txt(
        "완료한 세트만 집계합니다. 워밍업은 빼고, 드롭 세트는 앞 세트와 묶어 1세트로 셉니다.\n볼륨은 중량 × 횟수 종목만 더합니다.",
        textStyle(0.8125), Modifier.padding(top = 1.rem), color = colors.ink2,
    )
}

/** 걸음수와 유산소. 세트·볼륨과 섞지 않고 따로 셈 */
@Composable
private fun ActivityStats(
    watch: WatchView,
    goal: Int,
    period: Period,
    back: Int,
    today: LocalDate,
    /** 막대로 그릴 기간 */
    shown: List<Int>,
    onSelect: (Int) -> Unit,
    change: (now: Long, before: Long, text: (Long) -> String) -> AnnotatedString,
    weight: @Composable () -> Unit,
) {
    val colors = LocalColors.current
    val activity = watch.activity
    val now = remember(activity, period, back, today) { activity.totals(period.span(today, back)) }
    val before = remember(activity, period, back) { activity.before(period, back) }
    val hasSteps = HealthItem.Steps in watch.items
    val hasCardio = HealthItem.Exercise in watch.items
    val day = period == Period.Day
    val runs = remember(activity) { activity.bests(Activity.Run) }
    if (hasCardio) LaunchedEffect(runs) { watch.onNeed(runs.workouts) }

    SectionTitle("활동")
    val steps: @Composable () -> Unit = {
        val average = now.steps?.toLong()
        val past = before.steps?.toLong()
        Stat(
            if (day) "걸음수" else "하루 평균 걸음", AnnotatedString(average?.let(::grouped) ?: "–"), colors.steps,
            note = if (average != null && past != null) change(average, past) { "${grouped(it)}걸음" } else null,
        )
    }
    val cardio: @Composable () -> Unit = {
        val value = buildAnnotatedString {
            append(if (now.cardioMs > 0) lengthText(now.cardioMs) else "0분")
            if (now.cardioCount > 0) small(" ${now.cardioCount}회", 600)
        }
        Stat("유산소", value, colors.time, note = before.cardioMs?.let { change(minutes(now.cardioMs), minutes(it), ::minutesText) })
    }
    Cells(*listOfNotNull(steps.takeIf { hasSteps }, cardio.takeIf { hasCardio }).toTypedArray(), top = 0.25.rem)
    Spacer(Modifier.height(0.25.rem))
    if (hasSteps && goal > 0 && !day) {
        WrapRow(Modifier.padding(bottom = 0.5.rem).semantics(mergeDescendants = true) { }, gap = 0.25.rem, lineGap = 0.rem, baseline = true) {
            GoalReached("목표 달성 ${now.goalDays}일", 0.875)
            Txt("· 하루 ${grouped(goal.toLong())}걸음", textStyle(0.875), color = colors.ink2)
        }
    }
    if (hasSteps) {
        val bars = remember(activity, period, shown, today) { shown.map { it to (activity.totals(period.span(today, it)).steps ?: 0).toLong() } }
        Trend(
            bars.map { (at, value) -> TrendBar(value, period.tick(today, at), "${period.name(today, at)}, ${if (value > 0) "${grouped(value)}걸음" else "기록 없음"}", selected = at == back) },
            ::shortSteps, "${period.label} 걸음 추이", colors.steps, 7.5.rem,
        ) { onSelect(bars[it].first) }
    }
    if (hasCardio && now.liftMs + now.cardioMs > 0) WorkoutMix(now.liftMs, now.cardioMs)
    val notes = listOfNotNull("하루 평균에 오늘은 넣지 않습니다.".takeIf { hasSteps && !day }, "유산소에 걷기는 넣지 않습니다.".takeIf { hasCardio })
    if (notes.isNotEmpty()) SmallNote(notes.joinToString("\n"))
    val best = runs.farthest?.meters?.let { "달리기 최장 ${kilometersText(it)}" }.orEmpty()
    val links = listOfNotNull(weight, (@Composable { LinkRow("유산소 기록", best, watch.onCardio) }).takeIf { hasCardio })
    Rows(links, Modifier.padding(top = 0.75.rem)) { it() }
}

private fun minutes(ms: Long) = (ms + 30_000) / 60_000

/** 막대 위의 짧은 걸음수. 1만부터 1.2만 */
private fun shortSteps(steps: Long) = if (steps >= 10_000) trimmed(tenths(steps / 10_000.0)) + "만" else if (steps > 0) grouped(steps) else ""

/** 근력과 유산소에 쓴 시간의 비율 */
@Composable
private fun WorkoutMix(liftMs: Long, cardioMs: Long) {
    val colors = LocalColors.current
    fun text(ms: Long) = if (ms > 0) lengthText(ms) else "0분"
    Txt("운동 구성", textStyle(0.9375, 700), Modifier.padding(top = 1.25.rem, bottom = 0.5.rem).semantics { heading() })
    val gap = 2.fixed
    Spacer(
        Modifier.fillMaxWidth().height(0.875.rem).clip(RoundedCornerShape(0.25.rem)).drawBehind {
            val width = (size.width - gap.toPx()) * liftMs / (liftMs + cardioMs)
            drawRect(colors.done, size = Size(width, size.height))
            drawRect(colors.time, Offset(width + gap.toPx(), 0f), Size(size.width - gap.toPx() - width, size.height))
        },
    )
    WrapRow(Modifier.padding(top = 0.5.rem), gap = 1.rem, lineGap = 0.25.rem) {
        listOf("근력 ${text(liftMs)}" to colors.done, "유산소 ${text(cardioMs)}" to colors.time).forEach { (text, color) ->
            Row(horizontalArrangement = Arrangement.spacedBy(0.375.rem), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(1.rem, 0.625.rem).background(color, RoundedCornerShape(2.fixed)))
                Txt(text, textStyle(0.875))
            }
        }
    }
}

/** 값이 길면 다음 줄로 내리는 이동 행 */
@Composable
private fun LinkRow(title: String, value: String, onClick: () -> Unit) {
    val colors = LocalColors.current
    WrapRow(Modifier.press(RectangleShape, onClick = onClick).fillMaxWidth().heightIn(min = 3.5.rem).padding(vertical = 0.5.rem), gap = 0.75.rem, lineGap = 0.rem) {
        Txt(title, textStyle(1.0, 700, 1.35), Modifier.grow())
        Txt(value, textStyle(), color = colors.ink2)
        Icon(SetiveIcon.Right, colors.ink, Modifier.outdent())
    }
}

/** 3세트 · 1,600kg · 함께 쓴 종목 */
private fun PartExercise.text(unit: WeightUnit): String {
    val amount = when {
        exercise.type == RecordType.Weight -> grouped(volume.roundToLong()) + unit.label
        exercise.type.hasTime -> durationText(seconds.toInt())
        else -> "${reps.toInt()}회"
    }
    return "${sets}세트 · $amount" + if (helping) " · 함께 쓴 종목" else ""
}

/** 두 칸씩 놓고, 글씨가 아주 크면 한 칸씩 */
@Composable
internal fun Cells(vararg cells: @Composable () -> Unit, top: Dp = 0.75.rem) {
    val columns = if (LocalFit.current == Fit.Tiny) 1 else 2
    Column(Modifier.padding(top = top), Arrangement.spacedBy(1.rem)) {
        cells.toList().chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(1.rem)) {
                row.forEach { Box(Modifier.weight(1f)) { it() } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private class TrendBar(val value: Long, val tick: String, val description: String, val selected: Boolean)

/** 기간별 막대. 누르면 그 기간으로 이동. 값은 고른 막대와 가장 큰 막대에만 표시 */
@Composable
private fun Trend(bars: List<TrendBar>, short: (Long) -> String, label: String, color: Color, height: Dp, onSelect: (Int) -> Unit) {
    val colors = LocalColors.current
    val most = bars.maxOf { it.value }.coerceAtLeast(1)
    val least = 2.75.rem
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.bleed(Gutter - 6.fixed).semantics { contentDescription = label }) {
        val fits = maxWidth >= least * bars.size
        Row(Modifier.fillMaxWidth().then(if (fits) Modifier else Modifier.horizontalScroll(rememberScrollState())).selectableGroup()) {
            bars.forEachIndexed { i, bar ->
                Column(
                    (if (fits) Modifier.weight(1f) else Modifier.width(with(density) { ((least.toPx() * (i + 1)).roundToInt() - (least.toPx() * i).roundToInt()).toDp() }))
                        .pick(RoundedCornerShape(Radius.medium.fixed), bar.selected) { onSelect(i) }
                        .semantics { contentDescription = bar.description }
                        .padding(top = 0.25.rem),
                ) {
                    val line = 1.fixed
                    val room = height - line
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .height(height)
                            .drawBehind { drawRect(colors.control, Offset(0f, size.height - line.toPx()), Size(size.width, line.toPx())) }
                            .padding(bottom = line),
                        Arrangement.Bottom,
                        Alignment.CenterHorizontally,
                    ) {
                        if (bar.selected || bar.value == most) {
                            Txt(
                                short(bar.value), textStyle(0.8125, 700, 1.25 / 0.8125, number = true), Modifier.wrapContentWidth(unbounded = true).semantics { hideFromAccessibility() },
                                color = if (bar.selected) color else colors.ink, maxLines = 1,
                            )
                        }
                        if (bar.value > 0) {
                            Spacer(
                                Modifier
                                    .fillMaxWidth(0.7f)
                                    .wrapContentWidth()
                                    .size(1.5.rem, minOf(room * maxOf(0.04f, bar.value.toFloat() / most), room - 1.25.rem))
                                    .background(if (bar.selected) color else colors.softened(color), RoundedCornerShape(topStart = 4.fixed, topEnd = 4.fixed)),
                            )
                        }
                    }
                    Txt(
                        bar.tick, textStyle(0.8125, if (bar.selected) 700 else 400, 1.25), Modifier.fillMaxWidth().padding(vertical = 0.25.rem).semantics { hideFromAccessibility() },
                        color = if (bar.selected) colors.ink else colors.ink2, align = TextAlign.Center, underline = bar.selected,
                    )
                }
            }
        }
    }
}

/** 근육 지도와 색의 뜻 */
/** 한 줄에 다 들어가지 않으면 모든 칸을 같은 비율로 줄임 */
@Composable
private fun Shrinking(gap: Dp, modifier: Modifier, content: @Composable () -> Unit) = Layout(content, modifier) { items, constraints ->
    val between = gap.toPx()
    val room = constraints.maxWidth - between * (items.size - 1)
    val widths = items.map { it.maxIntrinsicWidth(Constraints.Infinity) }
    val scale = minOf(1f, room / widths.sum())
    val placed = items.zip(widths) { item, width -> item.measure(Constraints.fixedWidth((width * scale).roundToInt())) }
    val height = placed.maxOf { it.height }
    layout((placed.sumOf { it.width } + between * (items.size - 1)).roundToInt(), height) {
        var x = 0f
        placed.forEach {
            it.placeRelative(x.roundToInt(), (height - it.height) / 2)
            x += it.width + between
        }
    }
}

@Composable
private fun PartsMap(totals: PeriodTotals) {
    val colors = LocalColors.current
    val load = normalizedLoad(totals.parts.mapValues { (_, part) -> part.main + part.helping / 2.0 })
    Column(
        Modifier.fillMaxWidth().padding(bottom = 0.75.rem).background(colors.tile, RoundedCornerShape(Radius.large.fixed)).padding(1.rem),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BodyMap(load, Modifier.width(14.rem))
        Shrinking(0.25.rem, Modifier.padding(top = 0.5.rem).semantics { hideFromAccessibility() }) {
            Txt("적게", textStyle(0.8125), color = colors.ink2)
            listOf(colors.map1, colors.map2, colors.map3, colors.map4).forEach { Spacer(Modifier.size(1.25.rem, 0.625.rem).background(it, RoundedCornerShape(2.fixed))) }
            Txt("많이", textStyle(0.8125), color = colors.ink2)
        }
    }
    WrapRow(gap = 1.rem, lineGap = 0.25.rem) {
        listOf("주로 쓴 부위" to false, "함께 쓴 부위" to true).forEach { (text, helping) ->
            Row(horizontalArrangement = Arrangement.spacedBy(0.375.rem), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(1.rem, 0.625.rem).then(if (helping) Modifier.hatched(colors.done) else Modifier.background(colors.done, RoundedCornerShape(2.fixed))))
                Txt(text, textStyle(0.8125), color = colors.ink2)
            }
        }
    }
}

@Composable
private fun PartRow(part: BodyPart, totals: PartTotals, allSets: Int, widest: Int, open: Boolean, onClick: () -> Unit) {
    val colors = LocalColors.current
    val tiny = LocalFit.current == Fit.Tiny
    Column(
        Modifier
            .fillMaxWidth()
            .press(RectangleShape, onClick = onClick)
            .semantics { stateDescription = if (open) "펼침" else "접힘" }
            .heightIn(min = 3.5.rem)
            .rowPadding(0.75.rem),
        Arrangement.Center,
    ) {
        val count = @Composable {
            Column(horizontalAlignment = if (tiny) Alignment.Start else Alignment.End) {
                val share = if (allSets > 0 && totals.main > 0) " · ${(totals.main * 100.0 / allSets).roundToInt()}%" else ""
                Txt("${totals.main}세트$share", textStyle(1.0, 600, 1.3, tabular = true))
                if (totals.helping > 0) Txt("함께 ${totals.helping}세트", textStyle(0.8125, 500, 1.3, tabular = true), color = colors.ink2)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
            Txt(part.label, textStyle(1.0, 700), Modifier.weight(1f))
            if (!tiny) count()
            Icon(if (open) SetiveIcon.Up else SetiveIcon.Down, colors.ink, Modifier.outdent(0.3125.rem))
        }
        if (tiny) Box(Modifier.padding(top = 0.25.rem)) { count() }
        PartBar(totals.main / widest.toFloat(), totals.helping / widest.toFloat())
    }
}

/** 주로 쓴 세트는 채우고 함께 쓴 세트는 빗금으로 이어 그림 */
@Composable
private fun PartBar(main: Float, helping: Float) {
    val color = LocalColors.current.done
    val between = 2.fixed
    Layout(
        {
            if (main > 0) Spacer(Modifier.background(color, RoundedCornerShape(2.fixed)))
            if (helping > 0) Spacer(Modifier.hatched(color))
        },
        // 위 1/4은 글과의 간격
        Modifier.fillMaxWidth().height(1.rem),
    ) { items, constraints ->
        val gap = if (items.size > 1) between.toPx() else 0f
        val width = constraints.maxWidth
        val height = (constraints.maxHeight * 0.75f).roundToInt()
        val top = constraints.maxHeight - height
        val scale = minOf(1f, (width - gap) / (width * (main + helping)))
        val placed = items.zip(listOf(main, helping).filter { it > 0 }) { item, share -> item.measure(Constraints.fixed((width * share * scale).roundToInt(), height)) }
        layout(width, constraints.maxHeight) {
            placed.first().placeRelative(0, top)
            if (placed.size > 1) placed.last().placeRelative((placed.first().width + gap).roundToInt(), top)
        }
    }
}

/** 빗금을 긋고 가는 테두리를 두름 */
@Composable
private fun Modifier.hatched(color: Color): Modifier {
    val line = 1.fixed
    val radius = 2.fixed
    return drawBehind {
        val unit = line.toPx()
        val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius.toPx()))) }
        clipPath(shape) {
            // 왼쪽 위에서 오른쪽 아래로 가며 2만큼 긋고 3만큼 비움
            val step = 5 * unit * sqrt(2f)
            val width = 2 * unit * sqrt(2f)
            var x = 0f
            while (x < size.width + size.height) {
                drawPath(
                    Path().apply {
                        moveTo(x, 0f)
                        lineTo(x + width, 0f)
                        lineTo(x + width - size.height, size.height)
                        lineTo(x - size.height, size.height)
                        close()
                    },
                    color,
                )
                x += step
            }
            drawPath(shape, color, style = Stroke(2 * unit))
        }
    }
}
