package com.setive.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerBlock
import com.setive.core.domain.timer.durationText

/** 남은 시간을 칸으로 표시하는 막대 */
@Composable
fun TimerBlocks(blocks: List<TimerBlock>, on: Color, off: Color, modifier: Modifier = Modifier, gap: Dp = 3.fixed, radius: Dp = 2.fixed) {
    Spacer(
        modifier.clearAndSetSemantics { }.drawBehind {
            val total = blocks.sumOf { it.weight.toDouble() }.toFloat()
            val unit = (size.width - gap.toPx() * (blocks.size - 1)) / total
            var x = 0f
            blocks.forEach { block ->
                val width = unit * block.weight
                val shape = Path().apply { addRoundRect(RoundRect(Rect(x, 0f, x + width, size.height), CornerRadius(radius.toPx()))) }
                clipPath(shape) {
                    drawRect(off, Offset(x, 0f), Size(width, size.height))
                    drawRect(on, Offset(x, 0f), Size(width * block.fill, size.height))
                }
                x += width + gap.toPx()
            }
        },
    )
}

/** 휴식 시간 고르기. [selected]가 있으면 고른 칸만, 없으면 전체를 노란 띠로 표시. [action]은 누르면 하는 일의 낭독 */
@Composable
fun RestPresets(onPick: (Int) -> Unit, modifier: Modifier = Modifier, selected: Int? = null, action: String = "") {
    val colors = LocalColors.current
    val band = selected == null
    val columns = when (LocalFit.current) {
        Fit.Wide -> 5
        Fit.Compact, Fit.Narrow -> 3
        Fit.Tiny -> 2
    }
    val shape = RoundedCornerShape(Radius.medium.fixed)
    Column(modifier.then(if (band) Modifier.background(colors.rest, shape) else Modifier)) {
        RestTimer.PRESETS.chunked(columns).forEach { row ->
            Row {
                row.forEach { sec ->
                    val on = sec == selected
                    val label = durationText(sec) + action
                    Preset(
                        sec,
                        if (band || on) colors.onRest else colors.ink,
                        Modifier
                            .weight(1f)
                            .then(if (band) Modifier.press(shape) { onPick(sec) } else Modifier.pick(shape, on) { onPick(sec) })
                            .then(if (on) Modifier.background(colors.rest) else Modifier)
                            .semantics { contentDescription = label },
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Preset(sec: Int, ink: Color, modifier: Modifier) {
    val count = sec / RestTimer.STEP_SEC
    val rows = (count + 3) / 4
    val height = 5.fixed
    val gap = 2.fixed
    val radius = 1.fixed
    Column(
        modifier.heightIn(min = 4.5.rem).padding(0.625.rem),
        verticalArrangement = Arrangement.spacedBy(0.375.rem, Alignment.Bottom),
    ) {
        Spacer(
            Modifier.fillMaxWidth().height(height * rows + gap * (rows - 1)).drawBehind {
                val w = (size.width - gap.toPx() * 3) / 4
                repeat(count) { i ->
                    drawRoundRect(
                        ink,
                        Offset((i % 4) * (w + gap.toPx()), (i / 4) * (height + gap).toPx()),
                        Size(w, height.toPx()),
                        CornerRadius(radius.toPx()),
                    )
                }
            },
        )
        val text = buildAnnotatedString {
            append(if (sec < 120) "$sec" else "${sec / 60}")
            withStyle(SpanStyle(fontFamily = Pretendard, fontSize = 0.8125.remText, fontWeight = FontWeight(600))) { append(if (sec < 120) "초" else "분") }
        }
        Txt(text, textStyle(1.375, 700, 1.0, number = true), color = ink, maxLines = 1, beside = textStyle(0.8125, 600).copy(lineHeight = TextUnit.Unspecified))
    }
}

/** 지난 운동의 세트 모양. 종목마다 한 묶음이고 막대 높이는 기록에 비례 */
@Composable
fun SetMarks(groups: List<List<Float>>, modifier: Modifier = Modifier) {
    val shown = groups.filter { it.isNotEmpty() }
    val color = LocalColors.current.done
    val bar = 4.fixed
    val gap = 2.fixed
    val between = 7.fixed
    val radius = 1.fixed
    val count = shown.sumOf { it.size }
    Spacer(
        modifier
            .size(bar * count + gap * (count - shown.size) + between * (shown.size - 1).coerceAtLeast(0), 1.75.rem)
            .drawBehind {
                var x = 0f
                shown.forEach { group ->
                    group.forEach { value ->
                        val h = size.height * value.coerceAtLeast(0.12f)
                        drawRoundRect(color, Offset(x, size.height - h), Size(bar.toPx(), h), CornerRadius(radius.toPx()))
                        x += (bar + gap).toPx()
                    }
                    x += (between - gap).toPx()
                }
            },
    )
}

/** 세트 한 개의 막대. [value]와 [previous]는 가장 큰 기록 기준 0~1. [kind]는 본 세트가 아닐 때의 이름 */
class SetBar(val label: AnnotatedString, val value: Float, val previous: Float? = null, val kind: String? = null)

/** 세트별 기록 막대. 점선은 지난 기록 */
@Composable
fun SetBars(bars: List<SetBar>, modifier: Modifier = Modifier) {
    val colors = LocalColors.current
    WrapRow(modifier, gap = 0.5.rem, vertical = Alignment.Bottom) {
        bars.forEach { bar ->
            Column(Modifier.width(4.5.rem)) {
                if (bar.kind != null) Txt(bar.kind, textStyle(0.75, lineHeight = 1.2), Modifier, color = colors.ink2)
                val radius = 3.fixed
                val line = 1.fixed
                val dash = 2.fixed
                val barHeight = 2.75.rem
                // 여백까지 한 번에 반올림해 줄이 많아도 높이가 밀리지 않게 함
                val above = if (bar.kind != null) 0.125.rem else 0.rem
                Spacer(
                    Modifier.fillMaxWidth().height(above + barHeight + 0.25.rem).drawBehind {
                        val top = above.toPx()
                        val height = barHeight.toPx() - line.toPx()
                        val h = height * bar.value.coerceAtLeast(0.04f)
                        val r = CornerRadius(radius.toPx())
                        drawPath(Path().apply { addRoundRect(RoundRect(0f, top + height - h, size.width, top + height, r, r)) }, colors.done, alpha = if (bar.kind == null) 1f else 0.55f)
                        drawRect(colors.control, Offset(0f, top + height), Size(size.width, line.toPx()))
                        if (bar.previous != null) {
                            val w = dash.toPx()
                            val y = top + height * (1 - bar.previous) - w / 2
                            // 양 끝에서 선이 끝나도록 사이 간격을 맞춤
                            val length = size.width + w * 2
                            val on = w * 3
                            val steps = ((length - on) / (w * 5)).toInt().coerceAtLeast(1)
                            val off = (length - on * (steps + 1)) / steps
                            drawLine(colors.ink, Offset(-w, y), Offset(size.width + w, y), w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(on, off)))
                        }
                    },
                )
                Txt(bar.label, textStyle(0.8125, lineHeight = 1.2, number = true), beside = textStyle(0.8125, lineHeight = 1.2))
            }
        }
    }
}
