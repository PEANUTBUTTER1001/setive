package com.setive.core.designsystem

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.monthDay
import kotlin.math.abs
import kotlin.math.roundToInt

/** 이보다 많으면 점을 그리지 않고 선만 이음 */
private const val MOST_DOTS = 40

class ChartPoint(val at: Long, val value: Double)

/** 그래프에서 고른 점의 값과 설명. 점이 여럿이면 양옆 버튼으로 하나씩 옮김 */
@Composable
fun ChartReading(value: String, note: String, now: Int, count: Int, onMove: (Int) -> Unit, modifier: Modifier = Modifier, color: Color = LocalColors.current.ink) {
    val one = count == 1
    val align = if (one) TextAlign.Start else TextAlign.Center
    Row(modifier.bleed(0.6875.rem).fillMaxWidth().heightIn(min = 3.5.rem), verticalAlignment = Alignment.CenterVertically) {
        if (!one) IconButton(SetiveIcon.Back, "이전 기록", { onMove(now - 1) }, enabled = now > 0)
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }.padding(start = if (one) 0.6875.rem else 0.rem)) {
            Txt(value, textStyle(1.75, 700, 1.1, number = true), Modifier.fillMaxWidth(), color = color, align = align)
            // 줄 높이와 밑줄의 자리는 본문 크기 글과 같음
            val drop = 1.fixed
            Txt(note, textStyle(0.875, lineHeight = 1.6), Modifier.fillMaxWidth().offset { IntOffset(0, drop.roundToPx()) }, color = LocalColors.current.ink2, align = align)
        }
        if (!one) IconButton(SetiveIcon.Right, "다음 기록", { onMove(now + 1) }, enabled = now < count - 1)
    }
}

/** 점의 자리. 양 끝에서 가로는 [side], 세로는 12%씩 띄움 */
private class Plot(points: List<ChartPoint>, side: Float) {
    val high = points.maxOf { it.value }
    val low = points.minOf { it.value }
    private val from = points.first().at
    private val span = (points.last().at - from).coerceAtLeast(1)
    val places = points.map { point ->
        val x = side + (1 - 2 * side) * (point.at - from).toFloat() / span
        val y = if (high == low) 0.5f else (0.88 - 0.76 * (point.value - low) / (high - low)).toFloat()
        Offset(x, y)
    }
}

/**
 * 시간에 따른 변화를 잇는 선 그래프. 점은 둘 이상이어야 함.
 * [now]가 있으면 고른 점을 표시하고 눌러서 고름. 없으면 [label]을 낭독하는 그림
 */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    color: Color,
    label: String,
    axis: (Double) -> String,
    modifier: Modifier = Modifier,
    now: Int? = null,
    onPick: (Int) -> Unit = {},
    side: Float = 0.02f,
) {
    val colors = LocalColors.current
    val plot = remember(points, side) { Plot(points, side) }
    val height = if (now != null) 9.rem else 7.5.rem
    val line = 1.fixed
    // 고르는 그래프의 값과 날짜는 위의 글과 양옆 버튼으로 낭독
    val spoken = if (now != null) Modifier.semantics { hideFromAccessibility() } else Modifier.semantics { contentDescription = label }
    Row(modifier.fillMaxWidth().padding(top = 0.25.rem).then(spoken), horizontalArrangement = Arrangement.spacedBy(0.5.rem)) {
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
                    .then(
                        if (now == null) Modifier else Modifier.pointerInput(plot) {
                            detectTapGestures { tap -> onPick(plot.places.indices.minBy { abs(plot.places[it].x * size.width - tap.x) }) }
                        },
                    )
                    .drawBehind { drawLines(plot, now, color, colors, line.toPx()) },
            )
            BothEnds(listOf(points.first(), points.last()).map { monthDay(dayOf(it.at)) }, textStyle(0.8125), Modifier.padding(top = 0.375.rem))
        }
    }
}

/** 둘을 양 끝에 놓음. 한 줄에 들어가지 않으면 제 폭에 비례해 줄임 */
@Composable
private fun BothEnds(texts: List<String>, style: TextStyle, modifier: Modifier) {
    val color = LocalColors.current.ink2
    val measurer = rememberTextMeasurer()
    // 배치에 쓰는 폭은 점 단위로 올림한 값이라, 한 줄에 들어가는지는 열 배로 키워 잰 폭으로 정함
    val large = style.merge(TextStyle(fontSize = style.fontSize * 10, lineHeight = style.lineHeight * 10))
    val real = texts.sumOf { measurer.measure(it, large, softWrap = false).multiParagraph.maxIntrinsicWidth / 10.0 }
    Layout({ texts.forEach { Txt(it, style, color = color) } }, modifier.fillMaxWidth()) { items, constraints ->
        val widths = items.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val scale = if (real <= constraints.maxWidth) 1f else constraints.maxWidth / widths.sum().toFloat()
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

private fun DrawScope.drawLines(plot: Plot, now: Int?, color: Color, colors: SetiveColors, unit: Float) {
    fun at(place: Offset) = Offset(place.x * size.width, place.y * size.height)
    (if (plot.high == plot.low) listOf(0.5f) else listOf(0.12f, 0.88f)).forEach { y ->
        drawLine(colors.line, Offset(0f, y * size.height), Offset(size.width, y * size.height), unit)
    }
    if (now != null) {
        val x = at(plot.places[now]).x
        drawLine(colors.control, Offset(x, 0f), Offset(x, size.height), unit, pathEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 3, unit * 3)))
    }
    val line = Path().apply { plot.places.map(::at).forEachIndexed { i, it -> if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
    drawPath(line, color, style = Stroke(2.5f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (plot.places.size <= MOST_DOTS) plot.places.forEachIndexed { i, it -> if (i != now) drawCircle(color, 0.25.rem.toPx(), at(it)) }
    if (now == null) return
    val center = at(plot.places[now])
    drawCircle(color, 0.4375.rem.toPx() + 2 * unit, center)
    drawCircle(colors.background, 0.4375.rem.toPx(), center)
    drawCircle(color, 0.4375.rem.toPx() - 2 * unit, center)
}
