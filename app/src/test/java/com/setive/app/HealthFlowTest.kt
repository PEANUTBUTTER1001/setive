package com.setive.app

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.setive.core.designsystem.SetiveTheme
import com.setive.core.domain.health.HealthAccess
import com.setive.core.domain.health.HealthApp
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.workout.ready
import com.setive.feature.settings.HealthActions
import com.setive.feature.workout.Start
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 체중을 기록하고 건강 데이터를 연결하는 조작을 처음부터 끝까지 확인. 지금은 2026년 12월 24일 21:00 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class HealthFlowTest {
    private val compose = createComposeRule()

    @get:Rule
    val rule = TestRule { base, description ->
        object : Statement() {
            override fun evaluate() {
                val app = RuntimeEnvironment.getApplication()
                shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
                compose.apply(base, description).evaluate()
            }
        }
    }

    private val today = LocalDate.of(2026, 12, 24)
    private lateinit var app: PrototypeScene
    private val records get() = app.store.ready!!.records
    private fun weightOn(day: LocalDate) = records.weights.firstOrNull { it.day == day }?.value

    private fun open(scene: String, phone: HealthActions = HealthActions()) {
        app = PrototypeScene(scene)
        app.phone = phone
        compose.setContent { SetiveTheme { app.App() } }
        compose.waitForIdle()
    }

    private fun SemanticsNodeInteraction.tap() {
        performClick()
        compose.waitForIdle()
    }

    /** 줄바꿈 위치를 정하는 보이지 않는 글자를 빼고 견줌 */
    private fun text(text: String, whole: Boolean = true) = SemanticsMatcher("'$text'") { node ->
        val config = node.config
        val shown = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + listOfNotNull(config.getOrNull(SemanticsProperties.EditableText)?.text)
        shown.map { it.replace("\u2060", "").replace("\u200B", "") }.any { if (whole) it == text else text in it }
    }

    private fun tap(text: String) = compose.onAllNodes(text(text)).onLast().tap()
    private fun scrollTap(text: String) = compose.onAllNodes(text(text)).onLast().performScrollTo().tap()
    private fun button(name: String) = compose.onNodeWithContentDescription(name)
    private fun shown(text: String) = compose.onAllNodes(text(text, whole = false)).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun weightIsSavedOncePerDayAndDeleteIsUndone() {
        open("settings")
        tap("체중")
        // 체중 화면으로 들어가 아래의 버튼을 누름
        repeat(2) { tap("체중 기록") }
        assertTrue(shown("12월 24일 목"))
        button("체중").performTextReplacement("310")
        tap("저장")
        assertTrue(shown("20kg부터 300kg까지"))
        assertNull(weightOn(today))

        button("체중").performTextReplacement("71")
        button("0.1 늘리기").tap()
        tap("저장")
        assertEquals(71.1, weightOn(today)!!, 0.0)
        val count = records.weights.size

        // 같은 날 다시 저장하면 바꿈
        scrollTap("12월 24일 목")
        assertTrue(shown("체중 수정"))
        button("0.1 줄이기").tap()
        tap("저장")
        assertEquals(71.0 to count, weightOn(today)!! to records.weights.size)

        scrollTap("12월 24일 목")
        tap("기록 삭제")
        assertNull(weightOn(today))
        tap("되돌리기")
        assertEquals(71.0, weightOn(today)!!, 0.0)
    }

    @Test
    fun weightIsAddedToAnEarlierDay() {
        open("body")
        tap("체중 기록")
        repeat(2) { button("하루 전").tap() }
        button("체중").performTextReplacement("70.5")
        tap("저장")
        assertEquals(70.5, weightOn(LocalDate.of(2026, 12, 22))!!, 0.0)
        assertNull(weightOn(today))
    }

    @Test
    fun usesAreShownBeforeThePhoneAsksAndPartialPermissionConnects() {
        var asked = 0
        open("settings", HealthActions(ask = { asked++ }))
        tap("건강 데이터")
        assertFalse(records.health.on)
        button("워치·걸음수").tap()
        assertTrue(shown("걸음수와 워치 운동을 함께 표시하시겠습니까"))
        assertEquals(0, asked)
        tap("계속")
        assertEquals(1, asked)
        assertFalse(records.health.on)

        // 걸음수만 허용
        app.source.access = HealthAccess(HealthApp.Ready, setOf(HealthItem.Steps))
        app.health.answered()
        compose.waitForIdle()
        assertTrue(records.health.on)
        assertTrue(shown("${HealthItem.entries.size}개 중 1개"))
        assertTrue(shown("운동을 허용하면 쓸 수 있습니다"))
        assertEquals(setOf(HealthItem.Steps), app.source.asked!!.second)

        button("워치·걸음수").tap()
        assertFalse(records.health.on)
        assertFalse(shown("걸음 목표"))
    }

    @Test
    fun secondRefusalOffersPhoneSettings() {
        var opened = 0
        open("settings", HealthActions(openSettings = { opened++ }))
        tap("건강 데이터")
        repeat(2) { app.health.answered() }
        compose.waitForIdle()
        assertFalse(records.health.on)
        tap("설정에서 허용")
        assertEquals(1, opened)

        // 휴대폰 설정에서 허용하고 돌아오면 바로 켜짐
        app.source.access = HealthAccess(HealthApp.Ready, HealthItem.entries.toSet())
        app.health.refresh()
        compose.waitForIdle()
        assertTrue(records.health.on)
        assertTrue(shown("모두 허용"))
    }

    @Test
    fun searchButtonOpensThePickerReadyToType() {
        open("settings")
        app.viewModel.request(Start.Free)
        compose.waitForIdle()
        tap("검색")
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }
}
