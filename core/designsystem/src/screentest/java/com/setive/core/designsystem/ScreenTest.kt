package com.setive.core.designsystem

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runners.model.Statement
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 라이트·다크 × 폭 320·360·412dp × 글자 100·130·200%에서 프로토타입과 비교 */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class)
abstract class ScreenTest(private val scene: String, private val case: Case, private val content: @Composable () -> Unit) {
    class Case(val theme: String, val width: Int, val font: Int) {
        override fun toString() = "$theme-$width-$font"
    }

    /** 프로토타입과 일부러 다르게 둔 곳 */
    protected open fun known(case: Case): Set<String> = emptySet()

    /** 견줄 수 없는 경우. 통과가 아니라 건너뜀으로 남김 */
    protected open fun skipped(case: Case) = false

    /** 견주기 전에 화면에서 할 조작 */
    protected open fun ComposeTestRule.prepare() = Unit

    /** 다시 배치한 뒤에 할 정리 */
    protected open fun ComposeTestRule.settle() = Unit

    private val compose = createComposeRule()

    @get:Rule
    val rule = TestRule { base, description ->
        // 화면이 열리기 전에 크기, 테마, 글자 크기를 맞춤
        object : Statement() {
            override fun evaluate() {
                val (w, h) = ScreenComparison.size("$scene-${case.width}-${case.font}")
                RuntimeEnvironment.setQualifiers("w${w}dp-h${h}dp-${if (case.theme == "dark") "night" else "notnight"}-xxhdpi")
                RuntimeEnvironment.setFontScale(case.font / 100f)
                val app = RuntimeEnvironment.getApplication()
                shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
                compose.apply(base, description).evaluate()
            }
        }
    }

    @Test
    fun matchesPrototype() {
        assumeFalse("$scene $case", skipped(case))
        // 실제 기기에서는 시스템 막대의 크기가 늦게 정해져 화면을 여러 번 배치함. 다시 배치해도 모양이 같아야 함
        var side by mutableStateOf(10.dp)
        compose.setContent { SetiveTheme { Box(Modifier.padding(end = side)) { content() } } }
        compose.waitForIdle()
        compose.prepare()
        side = 0.dp
        compose.waitForIdle()
        compose.settle()
        assertEquals("$scene $case 이름 없는 버튼·입력칸", emptyList<String>(), compose.unnamed())
        val problems = ScreenComparison.compare(compose, scene, case.theme, case.width, case.font)
        val known = known(case)
        if (known.isNotEmpty()) {
            // 알고 있는 차이가 있으면 글자는 그 차이뿐이어야 하고, 줄바꿈이 달라지는 그림은 비교하지 않음
            assertEquals(known, problems.filterNot { it.startsWith("그림:") }.map { it.substringBefore(" (") }.toSet())
            return
        }
        assertTrue("$scene $case\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    /** 화면 낭독이 읽을 이름이 없는 버튼과 입력칸의 위치. 입력한 값은 이름으로 치지 않음 */
    private fun ComposeTestRule.unnamed() = onAllNodes(hasClickAction() or hasSetTextAction()).fetchSemanticsNodes().filter { node ->
        val config = node.config
        val name = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
            if (SemanticsActions.SetText in config) emptyList() else config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        name.all { it.isBlank() }
    }.map { it.boundsInRoot.toString() }

    companion object {
        fun cases() = listOf("light", "dark").flatMap { theme ->
            listOf(320, 360, 412).flatMap { width -> listOf(100, 130, 200).map { arrayOf<Any>(Case(theme, width, it)) } }
        }
    }
}
