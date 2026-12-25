package com.setive.core.designsystem

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.setive.core.designsystem.figure.FigureSpec
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.sample.HomeSample
import com.setive.core.designsystem.sample.ListsSample
import com.setive.core.designsystem.sample.PartsSample
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 보이는 크기가 작은 버튼도 누르는 영역은 48dp 이상 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h3000dp-xxhdpi")
class TouchTargetTest {
    @get:Rule
    val compose = createComposeRule()

    private fun check(content: @Composable () -> Unit) {
        compose.setContent { SetiveTheme { content() } }
        val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.size > 5)
        val small = nodes.filter { it.touchBoundsInRoot.width < 48 * 3 - 1 || it.touchBoundsInRoot.height < 48 * 3 - 1 }
        assertEquals(emptyList<String>(), small.map { "${it.config.getOrNull(SemanticsProperties.Text) ?: it.config.getOrNull(SemanticsProperties.ContentDescription)} ${it.touchBoundsInRoot}" })
    }

    @Test fun home() = check { HomeSample() }
    @Test fun parts() = check { PartsSample() }
    @Test fun lists() = check { ListsSample() }
}

/** 실제 기기의 배율은 처음 읽을 때 값을 기록하므로, 쓰기가 막힌 곳에서 읽으면 앱이 종료됨 */
private class DeviceScale(private val setting: Float) : MotionDurationScale {
    private var value by mutableFloatStateOf(-1f)
    override val scaleFactor: Float
        get() {
            if (value < 0) value = setting
            return value
        }
}

abstract class MotionTest(scale: Float) {
    @get:Rule
    val compose: ComposeContentTestRule = createComposeRule(DeviceScale(scale))

    /** 처음과 [millis] 뒤의 그림이 같은지 */
    protected fun unchangedAfter(millis: Long): Boolean {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            SetiveTheme { MotionFigure(FigureSpec("bench", BodyPart.Chest, equipment = Equipment.Barbell), Modifier.size(100.dp), moving = true) }
        }
        val (before, after) = listOf(0L, millis).map { wait ->
            compose.mainClock.advanceTimeBy(wait)
            File(System.getProperty("setive.screens")!!, "motion-${javaClass.simpleName}-$wait.png").also { it.parentFile!!.mkdirs(); compose.onRoot().captureRoboImage(it) }.readBytes()
        }
        return before.contentEquals(after)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class MotionOnTest : MotionTest(1f) {
    @Test fun moves() = assertFalse(unchangedAfter(1400))
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class MotionOffTest : MotionTest(0f) {
    @Test fun staysStill() = assertTrue(unchangedAfter(1400))
}

/** 낱말 단위 줄바꿈이 없는 Android 11에서도 낱말 가운데에서 줄이 바뀌지 않는지 확인 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30], qualifiers = "w320dp-h3000dp-xxhdpi", fontScale = 1.3f)
class OldAndroidTextTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun keepsWordsTogether() {
        compose.setContent { SetiveTheme { ListsSample() } }
        val broken = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes().flatMap(ScreenComparison::brokenWords)
        assertEquals(emptyList<String>(), broken)
    }
}
