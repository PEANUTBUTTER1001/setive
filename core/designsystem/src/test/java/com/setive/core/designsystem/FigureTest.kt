package com.setive.core.designsystem

import com.setive.core.designsystem.figure.Box
import com.setive.core.designsystem.figure.Dot
import com.setive.core.designsystem.figure.FigureDrawing
import com.setive.core.designsystem.figure.FigureSpec
import com.setive.core.designsystem.figure.Ink
import com.setive.core.designsystem.figure.MOVING_FRAMES
import com.setive.core.designsystem.figure.Polyline
import com.setive.core.designsystem.figure.Shape
import com.setive.core.designsystem.figure.figureDrawing
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/** 종목 150개의 동작 그림이 도형의 종류, 순서, 두께, 좌표까지 프로토타입과 같은지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FigureTest {
    /** 도형 하나. [numbers]는 두께나 반지름, 장면마다의 좌표 */
    private class Item(val kind: String, val numbers: List<Double>)

    @Test
    fun drawsTheSameShapesAsThePrototype() {
        val figures = ScreenComparison.data().getJSONArray("figures")
        assertEquals(150, figures.length())
        val problems = (0 until figures.length()).map(figures::getJSONObject).flatMap { data ->
            val spec = FigureSpec(
                motion = data.getString("key"),
                part = part(data.getString("part")),
                helpers = data.getJSONArray("sub").strings().map(::part),
                equipment = Equipment.entries.first { it.label == data.getString("eq") },
                extraWeight = data.getString("type") == "a",
            )
            listOf("small" to false, "big" to true).mapNotNull { (field, moving) ->
                difference(svg(data.getString(field), if (moving) MOVING_FRAMES else 1), items(figureDrawing(spec, moving)))
                    ?.let { "${data.getString("name")} $field: $it" }
            }
        }
        assertEquals("", problems.joinToString("\n"))
    }

    private fun part(label: String) = BodyPart.entries.first { it.label == label }
    private fun JSONArray.strings() = List(length(), ::getString)

    private fun difference(expected: List<Item>, actual: List<Item>): String? {
        val kinds = expected.map { it.kind }
        if (kinds != actual.map { it.kind }) return "도형 $kinds, 앱 ${actual.map { it.kind }}"
        expected.zip(actual).forEach { (e, a) ->
            if (e.numbers.size != a.numbers.size || e.numbers.zip(a.numbers).any { (x, y) -> abs(x - y) > 0.001 }) {
                return "${e.kind} ${e.numbers}, 앱 ${a.numbers}"
            }
        }
        return null
    }

    private fun svg(text: String, frames: Int): List<Item> {
        val view = numbers(attribute(text, "viewBox")!!)
        val shapes = Regex("<(path|circle|rect)([^>]*?)/?>((?:<animate[^>]*/>)*)").findAll(text).map { match ->
            val (tag, own, animations) = match.destructured
            val css = attribute(own, "class")!!
            fun frames(name: String): List<List<Double>> {
                val moving = Regex("attributeName=\"$name\"[^>]*values=\"([^\"]*)\"").find(animations)?.groupValues?.get(1)?.split(';')?.take(frames)
                return moving?.map(::numbers) ?: List(frames) { numbers(attribute(own, name)!!) }
            }
            fun number(name: String) = attribute(own, name)?.toDouble()
            when (tag) {
                "path" -> Item("path $css", listOf(number("stroke-width") ?: widths.getValue(css)) + frames("d").flatten())
                "circle" -> Item("circle $css", listOf(number("r")!!) + listOfNotNull(number("stroke-width")) + frames("cx").zip(frames("cy")).flatMap { it.first + it.second })
                else -> Item("rect $css", listOf("x", "y", "width", "height").map { number(it)!! })
            }
        }
        return listOf(Item("view", view.take(3))) + shapes
    }

    private fun attribute(text: String, name: String) = Regex("(?:^|\\s)$name=\"([^\"]*)\"").find(text)?.groupValues?.get(1)
    private fun numbers(text: String) = Regex("-?\\d+(?:\\.\\d+)?").findAll(text).map { it.value.toDouble() }.toList()

    private fun items(drawing: FigureDrawing) =
        listOf(Item("view", listOf(drawing.x, drawing.y, drawing.size))) + drawing.frames.first().indices.map { i -> item(drawing.frames.map { it[i] }) }

    private fun item(frames: List<Shape>): Item = when (val first = frames.first()) {
        is Polyline -> Item("path ${css(first.ink)}", listOf(first.width) + frames.flatMap { f -> (f as Polyline).lines.flatten().flatMap { listOf(it.x, it.y) } })
        is Dot -> Item(
            "circle ${if (first.ink == Ink.Gear) "fe" else css(first.ink)}",
            listOf(first.radius) + listOfNotNull(first.ring) + frames.flatMap { f -> (f as Dot).center.let { listOf(it.x, it.y) } },
        )
        is Box -> Item("rect fp", listOf(first.x, first.y, first.width, first.height))
    }

    private fun css(ink: Ink) = when (ink) {
        Ink.Torso -> "fg tor"
        Ink.Chest -> "fg tor2"
        Ink.Leg -> "fg leg"
        Ink.FarLeg -> "fg leg far"
        Ink.Foot -> "fg foot"
        Ink.FarFoot -> "fg foot far"
        Ink.Arm -> "fg arm"
        Ink.FarArm -> "fg arm far"
        Ink.Main -> "fm"
        Ink.Helper -> "fm s"
        Ink.Prop -> "fl"
        Ink.Gear -> "fb"
        Ink.Cable -> "fc"
        Ink.Head -> "fhd"
        Ink.Weight -> "fw"
        Ink.Hub -> "fh"
    }

    /** style.css가 정한 선 두께 */
    private val widths = mapOf(
        "fg tor" to 13.0, "fg tor2" to 12.0, "fg leg" to 8.0, "fg leg far" to 8.0, "fg foot" to 4.4, "fg foot far" to 4.4,
        "fg arm" to 6.0, "fg arm far" to 6.0, "fc" to 1.1,
    )
}
