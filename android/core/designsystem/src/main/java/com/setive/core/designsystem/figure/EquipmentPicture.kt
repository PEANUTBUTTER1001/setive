package com.setive.core.designsystem.figure

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.SetiveColors
import com.setive.core.domain.exercise.Equipment
import kotlin.math.min

private sealed interface Piece
private class Stick(path: String, val width: Float, val color: (SetiveColors) -> Color) : Piece {
    val path: Path = PathParser().parsePathString(path).toPath()
}
private class Ball(val x: Float, val y: Float, val radius: Float) : Piece

private fun thin(path: String) = Stick(path, 1.4f) { it.gear }
private fun bar(path: String) = Stick(path, 2.4f) { it.gear }
private fun plate(path: String) = Stick(path, 4f) { it.gear }
private fun bigPlate(path: String) = Stick(path, 5.5f) { it.gear }
private fun frame(path: String) = Stick(path, 2.6f) { it.figure }
private fun grip(path: String) = Stick(path, 4f) { it.muscle }

private val pictures: Map<Equipment, List<Piece>> by lazy { mapOf(
    Equipment.Barbell to listOf(bar("M4 18H44"), bigPlate("M11 8V28M37 8V28"), plate("M17 12V24M31 12V24"), grip("M21 18H27")),
    Equipment.Dumbbell to listOf(bar("M14 18H34"), bigPlate("M12 9V27M36 9V27"), plate("M6 13V23M42 13V23"), grip("M20 18H28")),
    Equipment.Machine to listOf(frame("M9 33V4H25V33M4 33H44"), plate("M12 20H22M12 25H22M12 30H22"), frame("M17 4V17M38 33V22"), bigPlate("M31 21H43"), grip("M25 11H37V15")),
    Equipment.Cable to listOf(frame("M9 33V4M4 33H15M9 6H16"), Ball(18f, 8f, 4f), thin("M21 10L37 24"), grip("M33 28L41 20")),
    Equipment.Smith to listOf(frame("M13 33V3M35 33V3M8 33H18M30 33H40"), bar("M3 16H45"), bigPlate("M6 8V24M42 8V24"), grip("M20 16H28")),
    Equipment.Kettlebell to listOf(grip("M17 17Q14 5 24 5Q34 5 31 17"), Ball(24f, 23f, 10.5f), frame("M18 33H30")),
    Equipment.Bodyweight to listOf(Ball(24f, 6f, 4f), plate("M24 13V22M24 22L18 33M24 22L30 33"), grip("M24 14L12 7M24 14L36 7")),
) }

/** 기구 그림. 손으로 잡는 부분은 강조색. 꾸밈 그림이므로 화면 낭독 대상이 아님 */
@Composable
fun EquipmentPicture(equipment: Equipment, modifier: Modifier = Modifier) {
    val colors = LocalColors.current
    Canvas(modifier) {
        val scale = min(size.width / 48f, size.height / 36f)
        withTransform({
            translate((size.width - 48 * scale) / 2, (size.height - 36 * scale) / 2)
            scale(scale, scale, Offset.Zero)
        }) {
            pictures.getValue(equipment).forEach {
                when (it) {
                    is Ball -> drawCircle(colors.gear, it.radius, Offset(it.x, it.y))
                    is Stick -> drawPath(it.path, it.color(colors), style = Stroke(it.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}
