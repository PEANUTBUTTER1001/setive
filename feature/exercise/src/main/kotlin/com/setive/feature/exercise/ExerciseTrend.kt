package com.setive.feature.exercise

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetiveColors
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.bleed
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.of
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.workout.Metric
import com.setive.core.domain.workout.TrendPoint
import com.setive.core.domain.workout.TrendValue
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.label
import com.setive.core.domain.workout.monthDay
import com.setive.core.domain.workout.text
import com.setive.core.domain.workout.tone
import com.setive.core.domain.workout.trendMetrics
import com.setive.core.domain.workout.trendOf
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

/** 이보다 많으면 점을 그리지 않고 선만 이음 */
private const val MOST_DOTS = 40

/** 기록의 변화 그래프. 점을 누르거나 양옆 버튼으로 하나씩 살펴봄 */
@Composable
internal fun ExerciseTrend(exercise: Exercise, workouts: List<Workout>, unit: WeightUnit, today: LocalDate) {
    val metrics = exercise.type.trendMetrics
    var metricAt by rememberSaveable(exercise.type) { mutableIntStateOf(0) }
    var all by rememberSaveable { mutableStateOf(false) }
    val metric = metrics[metricAt]
    val points = remember(exercise.id, metric, workouts, unit, today, all) { trendOf(exercise.id, metric, workouts, unit, today, recentOnly = !all) }
    var chosen by rememberSaveable(metric, all) { mutableStateOf<Int?>(null) }
    SectionTitle(if (metrics.size > 1) "변화" else metric.label(exercise.type)) {
        Segments(listOf(Segment("3개월"), Segment("전체")), if (all) 1 else 0, { all = it == 1 }, "기간", small = true)
    }
    if (metrics.size > 1) {
        Segments(metrics.map { Segment(it.label(exercise.type)) }, metricAt, { metricAt = it }, "그래프 기준", Modifier.padding(bottom = 0.5.rem), small = true)
    }
    if (points.isEmpty()) return Txt("최근 3개월에는 기록이 없습니다.", textStyle(), color = LocalColors.current.ink2)
    val now = (chosen ?: points.lastIndex).coerceIn(points.indices)
    Reading(points, now, LocalColors.current.of(metric.tone), { chosen = it }) { metric.text(it, exercise.type, unit) }
    if (points.size > 1) {
        // 세로축에는 더한 중량의 +와 보조 중량을 적지 않음
        val axis = if (metric == Metric.AssistedReps) Metric.TopReps else metric
        Graph(points, now, LocalColors.current.of(metric.tone), { chosen = it }) { axis.text(TrendValue(it), RecordType.Weight, unit) }
    }
}

/** 고른 점의 값과 날짜 */
@Composable
private fun Reading(points: List<TrendPoint>, now: Int, color: Color, onMove: (Int) -> Unit, text: (TrendValue) -> String) {
    val colors = LocalColors.current
    val point = points[now]
    val one = points.size == 1
    val align = if (one) TextAlign.Start else TextAlign.Center
    Row(Modifier.bleed(0.6875.rem).fillMaxWidth().heightIn(min = 3.5.rem), verticalAlignment = Alignment.CenterVertically) {
        if (!one) IconButton(SetiveIcon.Back, "이전 기록", { onMove(now - 1) }, enabled = now > 0)
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }.padding(start = if (one) 0.6875.rem else 0.rem)) {
            Txt(text(point.value), textStyle(1.75, 700, 1.1, number = true), Modifier.fillMaxWidth(), color = color, align = align)
            Txt(dateText(dayOf(point.at)), textStyle(0.875), Modifier.fillMaxWidth(), color = colors.ink2, align = align, beside = textStyle())
        }
        if (!one) IconButton(SetiveIcon.Right, "다음 기록", { onMove(now + 1) }, enabled = now < points.lastIndex)
    }
}

/** 점의 자리. 양 끝에서 가로 3%, 세로 12%씩 띄움 */
private class Plot(points: List<TrendPoint>) {
    val high = points.maxOf { it.value.value }
    val low = points.minOf { it.value.value }
    private val from = points.first().at
    private val span = points.last().at - from
    val places = points.map { point ->
        val x = 0.03f + 0.94f * (point.at - from).toFloat() / span
        val y = if (high == low) 0.5f else (0.88 - 0.76 * (point.value.value - low) / (high - low)).toFloat()
        Offset(x, y)
    }
}

@Composable
private fun Graph(points: List<TrendPoint>, now: Int, color: Color, onPick: (Int) -> Unit, axis: (Double) -> String) {
    val colors = LocalColors.current
    val plot = remember(points) { Plot(points) }
    val height = 9.rem
    val line = 1.fixed
    // 값과 날짜는 위의 글과 양옆 버튼으로 낭독
    Row(Modifier.fillMaxWidth().padding(top = 0.25.rem).semantics { hideFromAccessibility() }, horizontalArrangement = Arrangement.spacedBy(0.5.rem)) {
        Column(Modifier.height(height).width(IntrinsicSize.Max)) {
            Box(Modifier.fillMaxSize()) {
                val marks = if (plot.high == plot.low) listOf(plot.high to 0.5f) else listOf(plot.high to 0.12f, plot.low to 0.88f)
                marks.forEach { (value, at) ->
                    Txt(axis(value), textStyle(0.8125, 600, 1.0, number = true, tabular = false), Modifier.centeredAt(at).fillMaxWidth(), color = colors.ink2, align = TextAlign.End, maxLines = 1)
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .pointerInput(plot) {
                        detectTapGestures { tap -> onPick(plot.places.indices.minBy { abs(plot.places[it].x * size.width - tap.x) }) }
                    }
                    .drawBehind { drawTrend(plot, now, color, colors, line.toPx()) },
            )
            BothEnds(Modifier.padding(top = 0.375.rem)) {
                listOf(points.first(), points.last()).forEach { Txt(monthDay(dayOf(it.at)), textStyle(0.8125), color = colors.ink2) }
            }
        }
    }
}

/** 둘을 양 끝에 놓음. 한 줄에 들어가지 않으면 제 폭에 비례해 줄임 */
@Composable
private fun BothEnds(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier.fillMaxWidth()) { items, constraints ->
        val widths = items.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val scale = minOf(1f, constraints.maxWidth / widths.sum().toFloat())
        val placed = items.mapIndexed { i, it -> it.measure(Constraints.fixedWidth((widths[i] * scale).toInt())) }
        layout(constraints.maxWidth, placed.maxOf { it.height }) {
            placed.first().placeRelative(0, 0)
            placed.last().placeRelative(constraints.maxWidth - placed.last().width, 0)
        }
    }
}

/** 부모 높이의 [fraction] 자리에 가운데를 맞춤 */
private fun Modifier.centeredAt(fraction: Float) = layout { measurable, constraints ->
    // 폭을 미리 잴 때는 높이가 정해지지 않음
    if (!constraints.hasBoundedHeight) return@layout measurable.measure(constraints).run { layout(width, height) { place(0, 0) } }
    val item = measurable.measure(constraints.copy(minHeight = 0))
    layout(item.width, constraints.maxHeight) { item.place(0, (constraints.maxHeight * fraction - item.height / 2f).roundToInt()) }
}

private fun DrawScope.drawTrend(plot: Plot, now: Int, color: Color, colors: SetiveColors, unit: Float) {
    fun at(place: Offset) = Offset(place.x * size.width, place.y * size.height)
    (if (plot.high == plot.low) listOf(0.5f) else listOf(0.12f, 0.88f)).forEach { y ->
        drawLine(colors.line, Offset(0f, y * size.height), Offset(size.width, y * size.height), unit)
    }
    val x = at(plot.places[now]).x
    drawLine(colors.control, Offset(x, 0f), Offset(x, size.height), unit, pathEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 3, unit * 3)))
    val line = Path().apply { plot.places.map(::at).forEachIndexed { i, it -> if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
    drawPath(line, color, style = Stroke(2.5f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (plot.places.size <= MOST_DOTS) plot.places.forEachIndexed { i, it -> if (i != now) drawCircle(color, 0.25.rem.toPx(), at(it)) }
    val center = at(plot.places[now])
    drawCircle(color, 0.4375.rem.toPx() + 2 * unit, center)
    drawCircle(colors.background, 0.4375.rem.toPx(), center)
    drawCircle(color, 0.4375.rem.toPx() - 2 * unit, center)
}
