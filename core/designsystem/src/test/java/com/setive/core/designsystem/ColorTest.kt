package com.setive.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 색이 프로토타입 `style.css`와 같은지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ColorTest {
    private val names: Map<String, (SetiveColors) -> Color> = mapOf(
        "bg" to { it.background }, "surface" to { it.surface }, "sunken" to { it.sunken }, "tile" to { it.tile },
        "ink" to { it.ink }, "ink2" to { it.ink2 }, "ink3" to { it.ink3 }, "line" to { it.line }, "edge" to { it.edge }, "ctl" to { it.control },
        "cta" to { it.cta }, "on-cta" to { it.onCta }, "cta-off" to { it.ctaOff }, "soft" to { it.soft }, "now" to { it.now }, "sel-bg" to { it.selected },
        "rest" to { it.rest }, "on-rest" to { it.onRest }, "rest-dim" to { it.restDim }, "rest-off" to { it.restOff }, "rest-soft" to { it.restSoft },
        "prep" to { it.prepare }, "on-prep" to { it.onPrepare }, "prep-off" to { it.prepareOff },
        "danger" to { it.danger }, "on-danger" to { it.onDanger }, "danger-bg" to { it.dangerSoft }, "done" to { it.done }, "done-bg" to { it.doneSoft },
        "tm" to { it.time }, "wt" to { it.weight }, "rp" to { it.reps }, "st" to { it.steps }, "hr" to { it.heart }, "sun" to { it.sun }, "moon" to { it.moon }, "focus" to { it.focus }, "snk" to { it.snackIcon },
        "move" to { it.muscle }, "move2" to { it.muscleHelper }, "fig" to { it.figure }, "fig2" to { it.figureFar }, "fig3" to { it.figureNear },
        "prop" to { it.prop }, "gear" to { it.gear }, "m1" to { it.map1 }, "m2" to { it.map2 }, "m3" to { it.map3 }, "m4" to { it.map4 }, "scrim" to { it.scrim },
    )

    @Test
    fun matchesPrototype() {
        val data = ScreenComparison.data().getJSONObject("colors")
        listOf("light" to LightColors, "dark" to DarkColors).forEach { (theme, colors) ->
            val expected = data.getJSONObject(theme)
            compare("$theme 기본", expected.getJSONObject("base"), colors, emptySet())
            // 진한 영역의 바탕과 글자색은 변수가 아니라 영역에 직접 정해져 있어 화면 비교로 확인
            compare("$theme 진한 영역", expected.getJSONObject("hero"), colors.onHero(), setOf("bg", "ink"))
            val background = Regex("\\d+").findAll(expected.getString("heroBg")).map { it.value.toInt() }.toList()
            assertEquals("$theme 진한 영역 바탕", Color(background[0], background[1], background[2]), colors.onHero().background)
        }
    }

    private fun compare(label: String, expected: JSONObject, colors: SetiveColors, skip: Set<String>) {
        assertEquals(label, names.keys, expected.keys().asSequence().toSet())
        val wrong = (names.keys - skip).filter { argb(expected.getString(it)) != names.getValue(it)(colors).toArgb() }
        assertEquals("$label 다른 색", emptyList<String>(), wrong)
    }

    private fun argb(css: String): Int {
        val hex = css.removePrefix("#").let { if (it.length == 3) it.map { c -> "$c$c" }.joinToString("") else it }
        return ((if (hex.length == 8) hex.drop(6) else "ff") + hex.take(6)).toLong(16).toInt()
    }
}
