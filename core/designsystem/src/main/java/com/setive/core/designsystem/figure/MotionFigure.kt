package com.setive.core.designsystem.figure

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.SetiveColors
import kotlin.math.abs
import kotlin.math.min

/** 왕복 한 번에 걸리는 시간 */
private const val LOOP_MS = 2800

/**
 * 종목의 동작 그림. [moving]이면 두 자세 사이를 되풀이하고, 휴대폰에서 애니메이션을 끄면 처음 자세로 멈춤.
 * 꾸밈 그림이므로 화면 낭독 대상이 아님
 */
@Composable
fun MotionFigure(spec: FigureSpec, modifier: Modifier = Modifier, moving: Boolean = false) {
    val colors = LocalColors.current
    val drawing = remember(spec, moving) { figureDrawing(spec, moving) }
    val progress = remember(spec) { mutableFloatStateOf(0f) }
    if (moving) {
        LaunchedEffect(spec) {
            val scale = coroutineContext[MotionDurationScale]
            progress.floatValue = 0f
            val start = withInfiniteAnimationFrameMillis { it }
            // 배율은 읽을 때 내부 값을 기록하기도 하므로 snapshotFlow나 그리기 안에서 읽지 않음
            while (scale == null || scale.scaleFactor > 0f) {
                withInfiniteAnimationFrameMillis { progress.floatValue = ((it - start) % LOOP_MS) / LOOP_MS.toFloat() }
            }
            progress.floatValue = 0f
        }
    }
    val path = remember { Path() }
    Canvas(modifier) {
        val last = drawing.frames.lastIndex
        // 0 → 끝 자세 → 0
        val at = if (last == 0) 0f else (1 - abs(progress.floatValue * 2 - 1)) * last
        val from = at.toInt().coerceAtMost(last)
        val scale = min(size.width, size.height) / drawing.size.toFloat()
        withTransform({
            translate((size.width - drawing.size.toFloat() * scale) / 2, (size.height - drawing.size.toFloat() * scale) / 2)
            scale(scale, scale, Offset.Zero)
            translate(-drawing.x.toFloat(), -drawing.y.toFloat())
        }) {
            val a = drawing.frames[from]
            val b = drawing.frames[min(from + 1, last)]
            for (i in a.indices) drawShape(a[i], b[i], (at - from).toDouble(), colors, path)
        }
    }
}

private fun DrawScope.drawShape(a: Shape, b: Shape, t: Double, colors: SetiveColors, path: Path) {
    val color = colors.of(a.ink)
    when (a) {
        is Box -> drawRoundRect(color, Offset(a.x.toFloat(), a.y.toFloat()), Size(a.width.toFloat(), a.height.toFloat()), CornerRadius(2f))
        is Dot -> {
            val center = lerp(a.center, (b as Dot).center, t)
            val style = a.ring?.let { Stroke(it.toFloat()) } ?: Fill
            drawCircle(color, a.radius.toFloat(), Offset(center.x.toFloat(), center.y.toFloat()), style = style)
        }
        is Polyline -> {
            path.rewind()
            a.lines.forEachIndexed { l, points ->
                points.forEachIndexed { i, from ->
                    val p = lerp(from, (b as Polyline).lines[l][i], t)
                    if (i == 0) path.moveTo(p.x.toFloat(), p.y.toFloat()) else path.lineTo(p.x.toFloat(), p.y.toFloat())
                }
            }
            drawPath(path, color, style = Stroke(a.width.toFloat(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun SetiveColors.of(ink: Ink): Color = when (ink) {
    Ink.Torso, Ink.Chest, Ink.Leg, Ink.Foot, Ink.Head -> figure
    Ink.FarLeg, Ink.FarFoot, Ink.FarArm -> figureFar
    Ink.Arm -> figureNear
    Ink.Main -> muscle
    Ink.Helper -> muscleHelper
    Ink.Prop, Ink.Hub -> prop
    Ink.Gear, Ink.Cable, Ink.Weight -> gear
}
