package com.setive.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

/** 프로토타입과 같은 24칸 선 그림 */
enum class SetiveIcon(internal val path: String) {
    Heart("M12 20C5 15 3.5 11.5 3.5 8.7A4.2 4.2 0 0 1 12 7a4.2 4.2 0 0 1 8.5 1.7C20.5 11.5 19 15 12 20z"),
    Trophy("M8 4h8v5a4 4 0 0 1 -8 0zM8 5.5H4.5a3.5 3.5 0 0 0 3.7 4M16 5.5h3.5a3.5 3.5 0 0 1 -3.7 4M12 13v4M8.5 20h7M10 17h4"),
    Plate("M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0 -16zM12 10a2 2 0 1 0 0 4 2 2 0 0 0 0 -4z"),
    DropSet("M5 5h6v5h4v5h4v4"),
    Sun("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0 -8zM12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M18.7 5.3l-1.4 1.4M6.7 17.3l-1.4 1.4"),
    Moon("M19.5 14.5A8 8 0 0 1 9.5 4.5a8 8 0 1 0 10 10z"),
    Help("M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0 -17zM9.5 9.5a2.5 2.5 0 1 1 4 2c-1 .7-1.5 1.2-1.5 2.2M12 16.8h.01"),
    Home("M4 11l8-7 8 7v9h-5v-6H9v6H4z"),
    List("M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01"),
    Calendar("M4 6h16v14H4zM4 10h16M8 3v4M16 3v4"),
    Settings("M4 7h9M17 7h3M4 17h3M11 17h9M15 4.5v5M9 14.5v5"),
    Play("M8 5l11 7-11 7z"),
    Pause("M8 5v14M16 5v14"),
    Check("M5 12.5l4.5 4.5L19 7.5"),
    Plus("M12 5v14M5 12h14"),
    More("M12 5h.01M12 12h.01M12 19h.01"),
    Back("M15 5l-7 7 7 7"),
    Search("M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0 -14zM16 16l4.5 4.5"),
    Close("M6 6l12 12M18 6L6 18"),
    Up("M6 15l6-6 6 6"),
    Down("M6 9l6 6 6-6"),
    Right("M9 5l7 7-7 7"),
    Delete("M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"),
    Edit("M4 20l1-4L16 5l3 3L8 19z"),
    Copy("M8 8h12v12H8zM16 8V4H4v12h4"),
    Timer("M12 6a7.5 7.5 0 1 0 0 15 7.5 7.5 0 0 0 0 -15zM12 10v4M9.5 2.5h5"),
    Pip("M3 5h18v14H3zM12 12h6v4h-6z"),
    Bell("M6 16V11a6 6 0 1 1 12 0v5l2 2H4zM10 21h4"),
    Skip("M6 5l9 7-9 7zM18 5v14"),
    Expand("M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5"),
    Alert("M12 4l9 16H3zM12 10v4M12 17h.01"),
    Info("M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0 -16zM12 11v5M12 8h.01"),
    Reset("M5 12a7 7 0 1 0 7 -7H7M10 2L7 5l3 3"),
    Circle("M12 5a7 7 0 1 0 0 14 7 7 0 0 0 0 -14z"),
    Archive("M4 8h16v12H4zM3 4h18v4H3zM10 12h4"),
}

@Composable
fun Icon(icon: SetiveIcon, color: Color, modifier: Modifier = Modifier, size: Dp = 1.375.rem, filled: Boolean = false, thickness: Float = 2f) {
    val path = remember(icon) { PathParser().parsePathString(icon.path).toPath() }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, color, style = if (filled) Fill else Stroke(thickness, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
