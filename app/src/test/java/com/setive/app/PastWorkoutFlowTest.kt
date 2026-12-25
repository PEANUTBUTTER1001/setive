package com.setive.app

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.setive.core.designsystem.SetiveTheme
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.ready
import com.setive.core.domain.workout.timeText
import com.setive.feature.workout.Start
import java.time.LocalDate
import org.junit.Assert.assertEquals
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

/** 캘린더에서 지난 운동을 추가하고 기록의 날짜를 고치는 조작을 처음부터 끝까지 확인. 지금은 2026년 12월 24일 21:00 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class PastWorkoutFlowTest {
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

    private val app = PrototypeScene("calendar")
    private val phone = StateRestorationTester(compose)
    private val records get() = app.store.ready!!.records
    private val before = records

    private fun open() {
        phone.setContent { SetiveTheme { app.App() } }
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
    private fun day(label: String) = compose.onNodeWithContentDescription(label).performScrollTo()
    private fun shown(text: String) = compose.onAllNodes(text(text, whole = false)).fetchSemanticsNodes().isNotEmpty()
    private fun type(label: String, text: String) = compose.onNodeWithContentDescription(label).performScrollTo().performTextReplacement(text)

    @Test
    fun routineIsAddedToAnEarlierDay() {
        app.viewModel.request(Start.Free)
        open()
        // 진행 중인 운동을 둔 채 캘린더로
        if (!shown("2026년 12월")) {
            compose.onNodeWithContentDescription("뒤로").tap()
            tap("기록")
        }
        val active = records.active
        day("12월 25일").tap()
        assertTrue(!shown("운동 추가"))
        day("12월 24일, 오늘").tap()
        assertTrue(shown("운동 추가"))
        day("12월 16일").tap()
        assertTrue(shown("이날은 기록이 없습니다."))
        scrollTap("운동 추가")
        assertTrue(shown("12월 16일 수 운동 추가"))
        tap("가슴·삼두")
        assertTrue(shown("18:00–19:00"))
        tap("저장")

        val added = records.workouts.single { w -> before.workouts.none { it.id == w.id } }
        assertEquals(LocalDate.of(2026, 12, 16), dayOf(added.startAt))
        assertEquals("가슴·삼두" to before.routines.first { it.name == "가슴·삼두" }.id, added.name to added.routineId)
        assertEquals(records.workouts.sortedByDescending { it.startAt }, records.workouts)
        assertEquals(before.routines, records.routines)
        assertEquals(active, records.active)
        assertNull(app.timer.timer.value)
        assertEquals("운동을 추가했습니다", app.viewModel.messages.current.value!!.text)
        // 캘린더로 돌아와 그날의 목록에 보임
        compose.onNode(hasContentDescription("12월 16일, 운동 1회")).assertExists()
        assertTrue(shown("12월 16일 수"))
    }

    @Test
    fun draftSurvivesTheAppBeingCleanedUpAndAsksBeforeLeaving() {
        open()
        day("12월 16일").tap()
        scrollTap("운동 추가")
        tap("종목 직접 고르기")
        // 종목 고르기가 먼저 열리고, 고르지 않고 닫으면 빈 화면
        assertTrue(!shown("종목을 추가하고 세트를 기록합니다."))
        compose.onNodeWithContentDescription("뒤로").tap()
        tap("저장")
        assertTrue(shown("종목이 하나 이상 필요합니다"))
        assertEquals(before, records)

        compose.onNodeWithContentDescription("메모").performTextReplacement("체육관에서")
        phone.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertTrue(shown("체육관에서"))
        assertTrue(shown("종목이 하나 이상 필요합니다"))
        compose.onNodeWithContentDescription("뒤로").tap()
        assertTrue(shown("저장하지 않고 나가시겠습니까?"))
        tap("계속 편집")
        assertTrue(shown("체육관에서"))
        tap("취소")
        tap("저장하지 않고 나가기")
        assertTrue(shown("2026년 12월"))
        assertEquals(before, records)
    }

    @Test
    fun chosenExerciseIsFilledFromThatDayAndSavedAfterFixingTheSet() {
        open()
        day("12월 16일").tap()
        scrollTap("운동 추가")
        tap("종목 직접 고르기")
        val name = app.store.ready!!.exercises["e0"].name
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement(name)
        compose.waitForIdle()
        compose.onAllNodes(text(name) and !hasSetTextAction()).onFirst().tap()
        tap("1개 추가")
        assertTrue(shown("18:00–19:00"))
        // 16일보다 먼저 한 마지막 운동의 값
        val past = before.workouts.first { w -> dayOf(w.startAt) < LocalDate.of(2026, 12, 16) && w.items.any { it.exerciseId == "e0" } }.items.first { it.exerciseId == "e0" }
        val reps = compose.onAllNodes(hasSetTextAction() and hasContentDescription("횟수", substring = true))
        reps.onFirst().performScrollTo().performTextReplacement("")
        tap("저장")
        assertEquals(before, records)
        reps.onFirst().performScrollTo().performTextReplacement("7")
        tap("저장")
        val added = records.workouts.single { w -> before.workouts.none { it.id == w.id } }
        assertEquals("자유 운동", added.name)
        assertEquals(past.sets.map { it.weight }, added.items.single().sets.map { it.weight })
        assertEquals("7", added.items.single().sets.first().reps)
    }

    @Test
    fun recordMovesToAnotherDayAndTime() {
        open()
        val target = records.workouts.first()
        tap("하체·어깨")
        compose.onNodeWithContentDescription("기록 수정").tap()
        scrollTap("12월 22일 화")
        day("12월 25일").assertIsNotEnabled()
        type("시작 시", "24")
        scrollTap("적용")
        assertTrue(shown("00:00부터 23:59까지 입력할 수 있습니다"))
        day("12월 17일").tap()
        type("시작 시", "23")
        type("시작 분", "30")
        type("종료 시", "0")
        type("종료 분", "40")
        assertTrue(shown("운동 시간 1시간 10분 · 다음 날 종료"))
        scrollTap("적용")
        assertTrue(shown("23:30–다음 날 00:40"))
        phone.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertTrue(shown("23:30–다음 날 00:40"))
        tap("저장")
        val moved = records.workouts.single { it.id == target.id }
        assertEquals("23:30" to "00:40", timeText(moved.startAt) to timeText(moved.endAt!!))
        assertEquals(LocalDate.of(2026, 12, 17), dayOf(moved.startAt))
        assertEquals(records.workouts.sortedByDescending { it.startAt }, records.workouts)
        assertEquals(before.workouts.size, records.workouts.size)
        compose.onNodeWithContentDescription("뒤로").tap()
        compose.onNode(hasContentDescription("12월 17일, 운동 1회")).assertExists()
    }
}
