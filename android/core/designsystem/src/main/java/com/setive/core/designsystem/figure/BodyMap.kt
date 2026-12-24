package com.setive.core.designsystem.figure

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.SetiveColors
import com.setive.core.domain.exercise.BodyPart
import kotlin.math.min
import kotlin.math.roundToInt

enum class BodySide { Both, Front, Back }

private const val BODY = "M50 24L55 25L57 31Q66 33 73 37Q79 41 79 50L82 70L86 92L88 104L83 106L79 94L74 74L70 58Q68 70 66 80L70 100Q72 116 68 132L66 146Q70 158 67 170L62 188L66 196L54 197L54 186Q51 170 54 150L53 128L50 108Z"

private val frontMuscles = mapOf(
    BodyPart.Chest to "M51.5 42Q60 37 68 42Q71 51 65 56Q57 60 51.5 56Z",
    BodyPart.Shoulders to "M69.5 38Q78 40 78.5 52Q74.5 53 71.5 48Q70 43 67.5 41Z",
    BodyPart.Biceps to "M73 55Q79 53 80 64Q80.5 72 77.5 73Q73.5 69 72.5 61Z",
    BodyPart.Abs to "M51.5 61L59 62L60 70L51.5 70ZM51.5 72L60 72L60 81L51.5 81ZM51.5 83L60 83Q60 94 51.5 102Z",
    BodyPart.Legs to "M54.5 110Q66 104 68.5 116Q69 134 63 143Q57.5 143 55.5 134ZM57.5 152Q66 150 66.5 162Q64 176 60 181Q57 170 57.5 152Z",
)

private val backMuscles = mapOf(
    BodyPart.Back to "M51.5 29L56 32Q64 37 63 43L51.5 60ZM52 64L65 46Q70 53 67 66Q63 80 52 90Z",
    BodyPart.Shoulders to "M69.5 38Q78 40 78.5 52Q74.5 53 71.5 48Q70 43 67.5 41Z",
    BodyPart.Triceps to "M73 55Q79 53 80 64Q80.5 72 77.5 73Q73.5 69 72.5 61Z",
    BodyPart.Glutes to "M51.5 95Q66 91 69 105Q65 117 51.5 114Z",
    BodyPart.Legs to "M54.5 119Q67 116 67.5 126Q66 140 62.5 145Q57 145 55.5 136ZM56 151Q67 148 67.5 160Q64 174 60 180Q56 168 56 151Z",
)

private class Side(muscles: Map<BodyPart, String>) {
    val muscles: List<Pair<BodyPart, Path>> = muscles.map { (part, path) -> part to parse(path) }
}

private fun parse(path: String) = PathParser().parsePathString(path).toPath()
private val body by lazy { parse(BODY) }
private val frontSide by lazy { Side(frontMuscles) }
private val backSide by lazy { Side(backMuscles) }

/** 그림에 나오는 부위 전체 */
val mappedParts: Set<BodyPart> = frontMuscles.keys + backMuscles.keys

/** 부위별 세트 수를 가장 많이 쓴 부위 기준 0~1로 바꿈 */
fun normalizedLoad(sets: Map<BodyPart, Double>): Map<BodyPart, Double> {
    val max = sets.filterKeys { it in mappedParts }.values.maxOrNull() ?: 0.0
    return if (max > 0) sets.mapValues { it.value / max } else emptyMap()
}

/** 부위 하나만 보여 줄 때, 그 부위가 보이는 쪽 */
fun sideOf(part: BodyPart): BodySide =
    if (part == BodyPart.Back || part == BodyPart.Triceps || part == BodyPart.Glutes) BodySide.Back else BodySide.Front

/** 고르기 화면에서 부위 하나를 나타내는 진하기 */
fun loadOf(part: BodyPart): Map<BodyPart, Double> = when (part) {
    BodyPart.FullBody -> mappedParts.associateWith { 1.0 }
    BodyPart.Cardio -> mapOf(BodyPart.Legs to 1.0, BodyPart.Glutes to 1.0)
    else -> mapOf(part to 1.0)
}

/** 근육 지도. [load]는 부위별 0~1이고 많이 쓴 부위일수록 진함. 꾸밈 그림이므로 화면 낭독 대상이 아님 */
@Composable
fun BodyMap(load: Map<BodyPart, Double>, modifier: Modifier = Modifier, side: BodySide = BodySide.Both) {
    val colors = LocalColors.current
    val width = if (side == BodySide.Both) 184f else 84f
    // 높이가 정해지지 않은 자리에서는 폭에 맞춰 높이를 정함
    val ratio = Modifier.layout { measurable, constraints ->
        val w = constraints.maxWidth
        val h = if (constraints.hasFixedHeight) constraints.maxHeight else (w * 200 / width).roundToInt()
        val placeable = measurable.measure(Constraints.fixed(w, h))
        layout(w, h) { placeable.place(0, 0) }
    }
    Canvas(modifier.then(ratio)) {
        val scale = min(size.width / width, size.height / 200f)
        withTransform({
            translate((size.width - width * scale) / 2, (size.height - 200 * scale) / 2)
            scale(scale, scale, Offset.Zero)
            translate(-8f, 0f)
        }) {
            if (side != BodySide.Back) drawSide(frontSide, load, colors)
            if (side != BodySide.Front) translate(if (side == BodySide.Both) 100f else 0f) { drawSide(backSide, load, colors) }
        }
    }
}

private fun DrawScope.drawSide(side: Side, load: Map<BodyPart, Double>, colors: SetiveColors) {
    drawOval(colors.figure, Offset(41.5f, 2.5f), Size(17f, 21f))
    val half: DrawScope.() -> Unit = {
        drawPath(body, colors.figure)
        drawPath(body, colors.figure, style = Stroke(2f, join = StrokeJoin.Round))
        side.muscles.forEach { (part, path) -> drawPath(path, colors.mapLevel(load[part] ?: 0.0)) }
    }
    half()
    scale(-1f, 1f, Offset(50f, 0f), half)
}

private fun SetiveColors.mapLevel(load: Double): Color = when {
    load <= 0 -> figureNear
    load > .75 -> map4
    load > .45 -> map3
    load > .2 -> map2
    else -> map1
}
