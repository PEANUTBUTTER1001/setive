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
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.HealthAccess
import com.setive.core.domain.health.HealthApp
import com.setive.core.domain.health.HealthData
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.workout.ready
import com.setive.feature.settings.HealthActions
import com.setive.feature.workout.Start
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    private val missed get() = app.source.data!!.workouts.last { it.type == Activity.Lift && LocalDate.ofInstant(Instant.ofEpochMilli(it.startAt), ZoneId.systemDefault()) == LocalDate.of(2026, 12, 21) }
    private val missedNotice = "12월 21일 월 근력 운동 48분"

    private fun described(text: String) = compose.onAllNodes(SemanticsMatcher("설명 '$text'") { node -> node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { text in it } })
    private fun hasButton(text: String) = described(text).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun missedWorkoutBecomesARecordAtTheWatchTimeOnlyWhenSaved() {
        open("home-health")
        val before = records.workouts
        assertTrue(shown(missedNotice))
        tap("기록 추가")
        assertTrue(shown("12월 21일 월 18:20–19:08 운동 추가"))
        tap("가슴·삼두")
        assertTrue(shown("18:20–19:08"))
        assertEquals(before, records.workouts)
        tap("저장")
        val added = (records.workouts - before.toSet()).single()
        assertEquals(missed.startAt to missed.endAt, added.startAt to added.endAt)
        assertEquals("가슴·삼두", added.name)
        assertFalse(shown(missedNotice))

        // 그 기록을 지워도 다시 알리지 않고, 되돌리면 표시도 되돌림
        assertEquals(emptySet<Long>(), records.health.skipped)
        described("오늘 기록 보기").onLast().tap()
        described("12월 21일").onLast().performScrollTo().tap()
        scrollTap("가슴·삼두")
        button("기록 메뉴").tap()
        tap("기록 삭제")
        tap("삭제")
        assertEquals(before, records.workouts)
        assertEquals(setOf(missed.startAt), records.health.skipped)
        tap("되돌리기")
        assertEquals(emptySet<Long>() to before.size + 1, records.health.skipped to records.workouts.size)
    }

    @Test
    fun missedWorkoutCanStartFromChosenExercises() {
        open("home-health")
        tap("기록 추가")
        tap("종목 직접 고르기")
        assertTrue(shown("전체 부위"))
        button("뒤로").tap()
        assertTrue(shown("18:20–19:08"))
        button("뒤로").tap()
        assertTrue(shown(missedNotice))
    }

    @Test
    fun closedNoticeStaysClosed() {
        open("home-health")
        button("안내 닫기").tap()
        assertFalse(shown(missedNotice))
        assertEquals(setOf(missed.startAt), records.health.skipped)
        app.health.refresh()
        compose.waitForIdle()
        assertFalse(shown(missedNotice))
    }

    @Test
    fun noticeOpensTheWatchWorkout() {
        open("home-health")
        tap(missedNotice)
        assertTrue(shown("18:20–19:08"))
        assertTrue(shown("닫기"))
        // 창에서도 기록으로 추가할 수 있음
        tap("기록 추가")
        assertTrue(shown("12월 21일 월 18:20–19:08 운동 추가"))
    }

    @Test
    fun onlyAllowedValuesAreShown() {
        open("home-health")
        val all = app.source.data!!
        app.source.access = HealthAccess(HealthApp.Ready, setOf(HealthItem.Steps))
        app.source.data = HealthData(steps = all.steps)
        app.health.refresh()
        compose.waitForIdle()
        assertTrue(hasButton("오늘 7,564걸음"))
        assertFalse(shown(missedNotice))
        described("오늘 기록 보기").onLast().tap()
        tap("통계")
        assertTrue(shown("하루 평균 걸음"))
        assertFalse(shown("유산소에 걷기는"))
        assertFalse(shown("유산소 기록"))

        // 걸음수를 거두고 운동만 허용
        app.source.access = HealthAccess(HealthApp.Ready, setOf(HealthItem.Exercise))
        app.source.data = HealthData(workouts = all.workouts)
        app.health.refresh()
        compose.waitForIdle()
        assertFalse(shown("하루 평균"))
        assertTrue(shown("유산소에 걷기는"))
    }

    @Test
    fun nothingIsShownWithoutDataAndEarlierDataSurvivesAFailedRead() {
        open("home-health")
        app.source.data = null
        app.health.refresh()
        compose.waitForIdle()
        assertTrue(hasButton("오늘 7,564걸음"))
        assertTrue(shown(missedNotice))

        app.source.data = HealthData()
        app.health.refresh()
        compose.waitForIdle()
        assertTrue(hasButton("오늘 0걸음"))
        assertFalse(shown(missedNotice))
        assertTrue(shown("다음 루틴"))

        // 걸음수를 허용하지 않으면 0으로도 표시하지 않음
        app.source.access = HealthAccess(HealthApp.Ready, setOf(HealthItem.Exercise))
        app.health.refresh()
        compose.waitForIdle()
        assertFalse(hasButton("오늘 기록 보기"))
    }

    @Test
    fun timeIsShownWhenOnlyTheDetailsCannotBeRead() {
        app = PrototypeScene("home-health")
        app.source.detailsFail = true
        app.source.data = app.source.data!!.let { all -> all.copy(workouts = all.workouts.map { it.copy(id = "new-${it.id}") }) }
        app.health.refresh()
        compose.setContent { SetiveTheme { app.App() } }
        described("오늘 기록 보기").onLast().tap()
        described("12월 23일").onLast().performScrollTo().tap()
        assertTrue(shown("다른 운동"))
        assertTrue(shown("35분"))
        assertFalse(shown("5.3km"))

        // 다시 돌아왔을 때 읽히면 채움
        app.source.detailsFail = false
        app.health.refresh()
        compose.waitForIdle()
        assertTrue(shown("35분 · 5.3km · 평균 심박 148"))
        scrollTap("달리기")
        assertTrue(shown("1km마다 걸린 시간"))
        scrollTap("닫기")
        assertFalse(shown("1km마다 걸린 시간"))
    }

    @Test
    fun watchTimeIsPutIntoTheSet() {
        open("record-watch")
        val start = records.workouts.first { workout -> workout.items.any { it.sets.size == 1 } && shown("워치에서 잰 러닝머신") && workout.name == "아침 유산소" }
        button("기록 수정").tap()
        scrollTap("워치 기록 27분 넣기")
        assertTrue(shown("27분 넣음"))
        assertFalse(shown("워치 기록 27분 넣기"))
        assertEquals(start, records.workouts.first { it.id == start.id })
        tap("저장")
        val seconds = records.workouts.first { it.id == start.id }.items.first().sets.single().secondsCount!!
        assertEquals(27.0, seconds / 60, 0.5)
        assertNotEquals(start.items.first().sets.single().secondsCount!!, seconds, 0.0)
    }
}
