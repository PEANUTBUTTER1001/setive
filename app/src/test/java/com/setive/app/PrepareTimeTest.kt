package com.setive.app

import android.app.Application
import android.content.ComponentName
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.setive.core.designsystem.SetiveTheme
import com.setive.core.domain.timer.RestLabel
import com.setive.core.domain.timer.RestTimer
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 설정에서 준비 시간을 정하는 과정과, 준비 중인 작은 창의 색 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w412dp-h2000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrepareTimeTest {
    private val rule = createComposeRule()

    /** 시험용 화면을 띄울 빈 액티비티를 먼저 등록 */
    @get:Rule
    val rules = TestRule { base, description ->
        object : Statement() {
            override fun evaluate() {
                val app = RuntimeEnvironment.getApplication()
                shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
                rule.apply(base, description).evaluate()
            }
        }
    }

    @Test
    fun timeIsChosenOrTypedInSettings() {
        val scene = PrototypeScene("set-train")
        fun saved() = scene.timer.options.value.prepareSec
        fun choice(label: String) = rule.onNode(hasText(label) and isSelectable())
        fun open() = rule.onNodeWithText("준비 시간").performScrollTo().performClick()
        // 백업의 저장 버튼 위에 뜬 창의 버튼
        fun save() = rule.onAllNodesWithText("저장").onLast().performClick()
        rule.setContent { SetiveTheme { scene.App() } }
        assertEquals(5, saved())

        open()
        choice("5초").assertIsSelected()
        rule.onNodeWithContentDescription("초").performTextReplacement("7")
        choice("5초").assertIsNotSelected()
        rule.onNodeWithContentDescription("초").performTextReplacement("61")
        save()
        rule.onNodeWithText("0초부터 60초까지 입력할 수 있습니다").assertIsDisplayed()
        assertEquals(5, saved())
        rule.onNodeWithContentDescription("초").performTextReplacement("7")
        save()
        assertEquals(7, saved())
        rule.onNodeWithText("7초").assertExists()

        open()
        choice("없음").performClick()
        save()
        assertEquals(0, saved())
        rule.onNodeWithText("없음").assertExists()
    }

    @Test
    fun smallWindowChangesColorWhenMeasuringBegins() {
        val timer = RestTimer.start(1, 40, 0, RestLabel("i", "s", "플랭크 1세트", ""), timed = true)
        var now = 1_000L
        rule.setContent { SetiveTheme { Box(Modifier.size(200.dp, 118.dp)) { SmallWindow(timer) { now } } } }
        fun back(): Color {
            val file = File("build/screens/small-window.png")
            rule.onRoot().captureRoboImage(file)
            return Color(BitmapFactory.decodeFile(file.path).getPixel(2, 2))
        }
        rule.onNodeWithText("준비 · 플랭크 1세트").assertExists()
        assertEquals(Color(0xFFC2410C), back())
        now = 6_000
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithText("플랭크 1세트").assertExists()
        assertEquals(Color(0xFF2350E8), back())
    }
}
