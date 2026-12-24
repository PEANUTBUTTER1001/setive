package com.setive.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.setive.core.designsystem.sample.BarsSample
import com.setive.core.designsystem.sample.ConfirmSample
import com.setive.core.designsystem.sample.HomeSample
import com.setive.core.designsystem.sample.ListsSample
import com.setive.core.designsystem.sample.MenuSample
import com.setive.core.designsystem.sample.PartsSample
import com.setive.core.designsystem.sample.PicturesSample
import com.setive.core.designsystem.sample.SnackSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 라이트·다크 × 폭 320·360·412dp × 글자 100·130·200%에서 프로토타입과 비교 */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
abstract class ScreenTest(private val scene: String, private val case: Case, private val content: @Composable () -> Unit) {
    class Case(val theme: String, val width: Int, val font: Int) {
        override fun toString() = "$theme-$width-$font"
    }

    /** 프로토타입과 일부러 다르게 둔 곳 */
    protected open fun known(case: Case): Set<String> = emptySet()

    private val compose = createComposeRule()

    @get:Rule
    val rule = TestRule { base, description ->
        // 화면이 열리기 전에 크기, 테마, 글자 크기를 맞춤
        object : Statement() {
            override fun evaluate() {
                val (w, h) = ScreenComparison.size("$scene-${case.width}-${case.font}")
                RuntimeEnvironment.setQualifiers("w${w}dp-h${h}dp-${if (case.theme == "dark") "night" else "notnight"}-xxhdpi")
                RuntimeEnvironment.setFontScale(case.font / 100f)
                compose.apply(base, description).evaluate()
            }
        }
    }

    @Test
    fun matchesPrototype() {
        // 실제 기기에서는 시스템 막대의 크기가 늦게 정해져 화면을 여러 번 배치함. 다시 배치해도 모양이 같아야 함
        var side by mutableStateOf(10.dp)
        compose.setContent { SetiveTheme { Box(Modifier.padding(end = side)) { content() } } }
        compose.waitForIdle()
        side = 0.dp
        compose.waitForIdle()
        val problems = ScreenComparison.compare(compose, scene, case.theme, case.width, case.font)
        val known = known(case)
        if (known.isNotEmpty()) {
            // 알고 있는 차이가 있으면 글자는 그 차이뿐이어야 하고, 줄바꿈이 달라지는 그림은 비교하지 않음
            assertEquals(known, problems.filterNot { it.startsWith("그림:") }.map { it.substringBefore(" (") }.toSet())
            return
        }
        assertTrue("$scene $case\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    companion object {
        fun cases() = listOf("light", "dark").flatMap { theme ->
            listOf(320, 360, 412).flatMap { width -> listOf(100, 130, 200).map { arrayOf<Any>(Case(theme, width, it)) } }
        }
    }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class HomeScreenTest(case: Case) : ScreenTest("home", case, { HomeSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class PartsScreenTest(case: Case) : ScreenTest("parts", case, { PartsSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ListsScreenTest(case: Case) : ScreenTest("lists", case, { ListsSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class BarsScreenTest(case: Case) : ScreenTest("bars", case, { BarsSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class PicturesScreenTest(case: Case) : ScreenTest("pictures", case, { PicturesSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ConfirmScreenTest(case: Case) : ScreenTest("confirm", case, { ConfirmSample() }) {
    // 한 줄보다 긴 낱말을 나눌 때 프로토타입은 물음표만 다음 줄에 남기고, 앱은 앞 글자와 함께 내림
    override fun known(case: Case) = if (case.width == 360 && case.font == 200) {
        setOf("글자 없음: \"삭제하시겠습니까\"", "글자 없음: \"?\"", "남는 글자: \"삭제하시겠습니\"", "남는 글자: \"까?\"")
    } else {
        emptySet()
    }

    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class MenuScreenTest(case: Case) : ScreenTest("menu", case, { MenuSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class SnackScreenTest(case: Case) : ScreenTest("snack", case, { SnackSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}
