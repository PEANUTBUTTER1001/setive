package com.setive.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

private class Growth(val share: Float, val basis: Dp?, val fraction: Float?) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?) = this@Growth
}

/** [WrapRow]에서 남는 폭을 나눠 가지는 칸. [basis]나 전체 폭의 [fraction]이 없으면 내용의 폭에서 시작 */
fun Modifier.grow(share: Float = 1f, basis: Dp? = null, fraction: Float? = null): Modifier = then(Growth(share, basis, fraction))

/** 한 줄에 놓고, 내용이 들어가지 않으면 다음 줄로 내리는 배치 */
@Composable
fun WrapRow(
    modifier: Modifier = Modifier,
    gap: Dp,
    lineGap: Dp = gap,
    vertical: Alignment.Vertical = Alignment.CenterVertically,
    /** 남는 폭을 칸 사이에 나눔 */
    spread: Boolean = false,
    /** 줄마다 가운데에 모음 */
    center: Boolean = false,
    /** [vertical] 대신 글자의 밑줄 자리를 맞춤 */
    baseline: Boolean = false,
    /** 폭이 거의 꽉 차면 다음 줄로 내림 */
    tight: Boolean = false,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val max = constraints.maxWidth
        val between = gap.roundToPx()
        val lines = mutableListOf<MutableList<Pair<Measurable, Int>>>()
        var used = 0
        measurables.forEach { item ->
            val growth = item.parentData as? Growth
            val basis = growth?.basis?.roundToPx()
                ?: growth?.fraction?.let { (max * it).roundToInt() }
                ?: item.maxIntrinsicWidth(Constraints.Infinity)
            // 내용의 폭은 점 단위로 올림한 값이라, 칸마다 반 점까지는 넘쳐도 같은 줄에 둠
            val slack = if (lines.isEmpty() || tight) 0 else (lines.last().size + 1) / 2
            if (lines.isEmpty() || constraints.hasBoundedWidth && used + between + basis > max + slack) {
                lines += mutableListOf(item to basis)
                used = basis
            } else {
                lines.last() += item to basis
                used += between + basis
            }
        }
        // 한 줄에 들어가고 폭이 정해지지 않았으면 내용만큼만 차지
        val fill = constraints.hasFixedWidth || spread || lines.size > 1
        val rows: List<Pair<List<Placeable>, Int>> = lines.map { line ->
            val left = if (fill) max - line.sumOf { it.second } - between * (line.size - 1) else 0
            val shares = line.sumOf { ((it.first.parentData as? Growth)?.share ?: 0f).toDouble() }
            val placeables = line.map { (item, basis) ->
                val share = (item.parentData as? Growth)?.share ?: 0f
                if (share > 0 && constraints.hasBoundedWidth) {
                    item.measure(Constraints.fixedWidth((basis + (left.coerceAtLeast(0) * share / shares).toInt()).coerceAtMost(max)))
                } else {
                    item.measure(Constraints(maxWidth = if (constraints.hasBoundedWidth) minOf(basis, max) else basis))
                }
            }
            placeables to left
        }
        fun Placeable.ascent() = if (baseline) this[FirstBaseline] else 0
        val ascents = rows.map { row -> row.first.maxOf { it.ascent() } }
        val heights = rows.mapIndexed { i, row -> row.first.maxOf { it.height + if (baseline) ascents[i] - it.ascent() else 0 } }
        val content = rows.maxOfOrNull { row -> row.first.sumOf { it.width } + between * (row.first.size - 1) } ?: 0
        val width = if (fill) max else content.coerceIn(constraints.minWidth, max)
        // 줄이 많아도 반올림이 쌓이지 않게 줄 간격은 소수로 더함
        val lineGaps = lineGap.toPx() * (rows.size - 1).coerceAtLeast(0)
        val height = (heights.sum() + lineGaps).roundToInt().coerceAtLeast(constraints.minHeight)
        layout(width, height) {
            // 정해진 최소 높이가 더 크면 가운데에 놓음
            var y = (height - heights.sum() - lineGaps) / 2
            rows.forEachIndexed { i, (items, _) ->
                val free = if (spread && items.size > 1) max - items.sumOf { it.width } - between * (items.size - 1) else 0
                var x = if (center) (width - items.sumOf { it.width } - between * (items.size - 1)) / 2f else 0f
                items.forEach {
                    it.placeRelative(x.roundToInt(), y.roundToInt() + if (baseline) ascents[i] - it.ascent() else vertical.align(it.height, heights[i]))
                    x += it.width + between + free / (items.size - 1).coerceAtLeast(1).toFloat()
                }
                y += heights[i] + lineGap.toPx()
            }
        }
    }
}
