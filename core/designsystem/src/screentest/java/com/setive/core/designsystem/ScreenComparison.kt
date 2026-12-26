package com.setive.core.designsystem

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import com.github.takahirom.roborazzi.captureRoboImage
import org.json.JSONObject
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.hypot

/** 그림에 있는 글자 한 줄. 왼쪽, 오른쪽, 글자 밑줄의 위치는 dp. [input]은 입력 칸으로, 칸 안의 글자 위치를 알 수 없어 그림으로만 비교 */
class TextLine(val text: String, val left: Float, val right: Float, val baseline: Float, val colors: List<String>, val input: Boolean) {
    /** 줄바꿈 없는 빈칸은 띄어쓰기로도, 여백 대신으로도 씀 */
    fun reads(expected: String) = text.replace('\u00A0', ' ') == expected || text.replace("\u00A0", "") == expected
}

/**
 * 프로토타입에서 뽑은 기준과 앱 화면의 비교.
 * 문구와 줄바꿈은 완전 일치, 위치는 1dp까지, 그림은 1dp 안에서 같은 색이 있어야 통과
 */
object ScreenComparison {
    private val reference = File(System.getProperty("setive.reference")!!)
    private val output = File(System.getProperty("setive.screens")!!)
    private const val PX = 3
    /** 그림에서 살펴보는 이웃. 1dp에 화면 점 단위로 맞추며 생기는 1점을 더함 */
    private const val NEAR = PX + 1
    /** 입력 칸 테두리에서 글자까지의 여백 */
    private const val INPUT_LEFT = 32f
    private const val INPUT_TOP = 24f
    private const val POSITION = 1.01f

    fun size(name: String): Pair<Int, Int> =
        JSONObject(File(reference, "$name.json").readText()).let { it.getInt("w") to Math.round(it.getDouble("h")).toInt() }

    fun data(): JSONObject = JSONObject(File(reference, "data.json").readText())

    /** 다른 점을 사람이 읽을 수 있는 글로 돌려줌. 비어 있으면 통과 */
    fun compare(rule: ComposeTestRule, scene: String, theme: String, width: Int, font: Int): List<String> {
        val name = "$scene-$theme-$width-$font"
        val app = File(output, "$name.png").apply { parentFile!!.mkdirs() }
        rule.onRoot().captureRoboImage(app)
        val lines = appLines(rule)
        return compareText("$scene-$width-$font", width, theme, lines) + compareImage(name, ImageIO.read(app), lines)
    }

    /** 낱말 가운데에서 끊긴 줄 */
    fun brokenWords(node: SemanticsNode): List<String> {
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.flatMap { layout ->
            val text = layout.layoutInput.text.text
            (0 until layout.lineCount - 1).map { layout.getLineEnd(it) }
                .filter { text[it - 1] !in " \u200B" && text[it] != ' ' }
                .map { "${text.substring(0, it)}|${text.substring(it)}" }
        }
    }

    private fun appLines(rule: ComposeTestRule): List<TextLine> {
        val nodes = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
        return nodes.flatMap(::lines)
    }

    private fun lines(node: SemanticsNode): List<TextLine> {
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        val origin: Offset = node.layoutInfo.coordinates.positionInRoot()
        return results.flatMap { layout ->
            (0 until layout.lineCount).mapNotNull { i ->
                val start = layout.getLineStart(i)
                val end = layout.getLineEnd(i, visibleEnd = true)
                val raw = layout.layoutInput.text.text.substring(start, end)
                if (raw.isBlank()) return@mapNotNull null
                TextLine(
                    raw.replace(Regex("[\u200B\u2060\u202F]"), "").trim { it == ' ' },
                    // 들여 쓴 줄은 줄의 처음이 아니라 첫 글자부터 잼
                    (origin.x + if (i == 0 && layout.layoutInput.style.textIndent != null) layout.getBoundingBox(start).left else layout.getLineLeft(i)) / PX,
                    (origin.x + layout.getBoundingBox(end - 1).right) / PX,
                    (origin.y + layout.getLineBaseline(i)) / PX,
                    (start until end).filter { !layout.layoutInput.text.text[it].isWhitespace() }.map { colorAt(layout, it) }
                        .fold(emptyList()) { runs, color -> if (runs.lastOrNull() == color) runs else runs + color },
                    node.config.contains(SemanticsProperties.EditableText),
                )
            }
        }
    }

    private fun colorAt(layout: TextLayoutResult, index: Int): String {
        val span = layout.layoutInput.text.spanStyles.lastOrNull { index in it.start until it.end && it.item.color.isSpecified }
        return "%06x".format((span?.item?.color ?: layout.layoutInput.style.color).toArgb() and 0xFFFFFF)
    }

    private fun compareText(name: String, width: Int, theme: String, app: List<TextLine>): List<String> {
        val left = app.toMutableList()
        val expected = JSONObject(File(reference, "$name.json").readText()).getJSONArray("lines")
        val problems = mutableListOf<String>()
        val gaps = mutableListOf("왼쪽 오른쪽 높이  기준높이 글자")
        for (i in 0 until expected.length()) {
            val line = expected.getJSONObject(i)
            val text = line.getString("t")
            val x = line.getDouble("x").toFloat()
            val b = if (line.isNull("b")) null else line.getDouble("b").toFloat()
            val match = left.filter { it.reads(text) }.minByOrNull { hypot(it.left - x, if (b == null) 0f else it.baseline - b) }
            if (match == null) {
                problems += "글자 없음: \"$text\" (${x}, $b)"
                continue
            }
            left -= match
            if (match.input || line.has("input")) continue
            val colors = line.optJSONArray("c")
            if (theme == "light" && colors != null) {
                val expectedColors = (0 until colors.length()).map(colors::getString)
                if (expectedColors != match.colors) problems += "글자색: \"$text\" 앱 ${match.colors} 기준 $expectedColors"
            }
            // 옆으로 밀어야 보이는 곳은 문구만 확인
            if (x > width) continue
            // 요소마다 화면 점에 맞춘 차이가 쌓이므로, 긴 화면의 아래쪽은 1000dp마다 1dp를 더 허용
            val allowed = POSITION + (b ?: 0f) * 0.001f
            val dx = match.left - x
            val dy = if (b == null) 0f else match.baseline - b
            // 글자마다 폭을 맞추는 방식이 달라, 긴 줄의 끝은 폭의 0.2%를 더 허용
            val end = POSITION + (match.right - match.left) * 0.002f
            val dr = if (line.isNull("r") || b == null) 0f else match.right - line.getDouble("r").toFloat()
            gaps += "%+.2f %+.2f %+.2f  %.2f %s".format(dx, dr, dy, b, text)
            if (abs(dx) > POSITION || abs(dy) > allowed || abs(dr) > end) problems += "위치: \"$text\" " + "왼쪽 %+.2f 오른쪽 %+.2f 높이 %+.2f".format(dx, dr, dy)
        }
        File(output, "$name.txt").writeText(gaps.joinToString("\n"))
        return problems + left.map { "남는 글자: \"${it.text}\" (${it.left}, ${it.baseline})" }
    }

    private fun compareImage(name: String, app: BufferedImage, lines: List<TextLine>): List<String> {
        val ref = ImageIO.read(File(reference, "$name.png"))
        val w = minOf(app.width, ref.width)
        val h = minOf(app.height, ref.height)
        val a = app.getRGB(0, 0, w, h, null, 0, w)
        val r = ref.getRGB(0, 0, w, h, null, 0, w)
        val text = BooleanArray(w * h)
        lines.forEach { line ->
            val b = line.baseline + if (line.input) INPUT_TOP else 0f
            for (y in ((b - 40) * PX).toInt().coerceAtLeast(0) until ((b + 12) * PX).toInt().coerceAtMost(h)) {
                for (x in ((line.left - 2) * PX).toInt().coerceAtLeast(0) until ((line.right + (if (line.input) INPUT_LEFT else 0f) + 3) * PX).toInt().coerceAtMost(w)) text[y * w + x] = true
            }
        }
        val bad = outside(a, r, w, h, text)
        outside(r, a, w, h, text).forEachIndexed { i, v -> if (v) bad[i] = true }
        // 맨 위와 맨 아래 1dp는 프로토타입 바깥 틀의 가장자리
        for (i in 0 until w * PX) {
            bad[i] = false
            bad[bad.size - 1 - i] = false
        }
        val count = bad.count { it }
        if (count > 0) saveDiff(name, a, r, bad, w, h)
        val size = if (abs(app.width - ref.width) > PX || abs(app.height - ref.height) > PX) listOf("크기: 앱 ${app.width}×${app.height}, 기준 ${ref.width}×${ref.height}") else emptyList()
        return size + if (count > w * h * 0.0001) {
            val first = bad.indexOfFirst { it }
            listOf("그림: 다른 점 ${count}개, 처음 (${first % w / PX}, ${first / w / PX})dp")
        } else {
            emptyList()
        }
    }

    /** [from]의 점마다 [to]의 1dp 이웃에 그 색이 있는지. 글자 가장자리는 그리는 방식이 달라 느슨하게 봄 */
    private fun outside(from: IntArray, to: IntArray, w: Int, h: Int, text: BooleanArray): BooleanArray {
        val bad = BooleanArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            if (from[i] == to[i]) continue
            val slack = if (text[i]) 72 else 10
            bad[i] = intArrayOf(16, 8, 0).any { shift -> !near(from[i] shr shift and 255, to, shift, slack, x, y, w, h) }
        }
        return bad
    }

    /** 이웃의 밝기 범위에 [value]가 드는지. 이웃은 좌우 [NEAR]점, 위아래는 거기에 1000dp마다 1dp를 더함 */
    private fun near(value: Int, to: IntArray, shift: Int, slack: Int, x: Int, y: Int, w: Int, h: Int): Boolean {
        var darker = false
        var lighter = false
        val reach = NEAR + y / 1000
        for (row in maxOf(0, y - reach)..minOf(h - 1, y + reach)) for (column in maxOf(0, x - NEAR)..minOf(w - 1, x + NEAR)) {
            val found = to[row * w + column] shr shift and 255
            if (found <= value + slack) darker = true
            if (found >= value - slack) lighter = true
            if (darker && lighter) return true
        }
        return false
    }

    /** 기준 | 앱 | 다른 곳을 나란히 저장 */
    private fun saveDiff(name: String, a: IntArray, r: IntArray, bad: BooleanArray, w: Int, h: Int) {
        val image = BufferedImage(w * 3, h, BufferedImage.TYPE_INT_RGB)
        image.setRGB(0, 0, w, h, r, 0, w)
        image.setRGB(w, 0, w, h, a, 0, w)
        val marks = IntArray(w * h) { if (bad[it]) 0xFF0000 else (a[it] shr 2 and 0x3F3F3F) + 0xC0C0C0 }
        image.setRGB(w * 2, 0, w, h, marks, 0, w)
        ImageIO.write(image, "png", File(output, "diff-$name.png"))
    }
}
