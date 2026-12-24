package com.setive.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.setive.core.designsystem.ScreenTest
import com.setive.core.domain.workout.item
import com.setive.core.domain.workout.ready
import com.setive.feature.workout.Start
import com.setive.feature.workout.WorkoutSheet
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters

/** 앱 전체 화면을 같은 상태의 프로토타입과 비교 */
abstract class AppScreenTest private constructor(private val scene: String, case: Case, private val app: PrototypeScene) :
    ScreenTest(scene, case, { if (scene.startsWith("sheet")) app.Sheet() else app.App() }) {
    constructor(scene: String, case: Case) : this(scene, case, PrototypeScene(scene))

    override fun ComposeTestRule.prepare() {
        val viewModel = app.viewModel
        val (item, set) = if (scene.startsWith("sheet")) app.firstSet else ("" to "")
        when (scene) {
            "workout-error" -> {
                val sets = app.store.ready!!.records.active!!.item(app.openItem)!!.sets
                viewModel.check(app.openItem!!, sets.first { !it.done }.id)
            }
            "timer-error" -> {
                onAllNodes(hasSetTextAction())[0].performTextReplacement("0")
                onAllNodes(hasSetTextAction())[1].performTextReplacement("0")
                onNodeWithText("시작").performClick()
            }
            "picker" -> {
                pickPart("이두")
                pickChip("맨몸", "전체 기구")
                waitForIdle()
                onNodeWithText("풀업").performClick()
            }
            "picker-none" -> {
                onNode(hasSetTextAction()).performTextInput("벤치")
                pickPart("유산소")
            }
            "sheet-busy" -> viewModel.sheet.value = WorkoutSheet.Busy(Start.Free)
            "sheet-item" -> viewModel.sheet.value = WorkoutSheet.ItemMenu(item)
            "sheet-set" -> viewModel.sheet.value = WorkoutSheet.SetMenu(item, set)
            "sheet-rest" -> viewModel.sheet.value = WorkoutSheet.RestTime(item)
            "sheet-note" -> viewModel.sheet.value = WorkoutSheet.Note(item)
            "sheet-finish" -> viewModel.requestFinish()
            "sheet-plates", "sheet-smith" -> viewModel.openPlates(item)
        }
        settle()
    }

    /** 오류가 난 칸으로 옮겨 간 커서를 거둠. 배치가 바뀌면 커서가 다시 옮겨 감 */
    override fun ComposeTestRule.settle() {
        waitForIdle()
        runOnIdle { app.clearFocus() }
        waitForIdle()
    }

    // 한 줄보다 긴 낱말을 나눌 때 프로토타입은 물음표만 다음 줄에 남기고, 앱은 앞 글자와 함께 내림
    override fun known(case: Case) = if (scene == "sheet-finish" && case.width == 320 && case.font == 200) {
        setOf("글자 없음: \"끝내시겠습니까\"", "글자 없음: \"?\"", "남는 글자: \"끝내시겠습니\"", "남는 글자: \"까?\"")
    } else {
        emptySet()
    }

    // 접힌 종목의 이름이 한 글자씩 놓이는 폭. 띄어쓰기 자리에 앱만 빈 줄이 생겨 그 아래가 모두 밀림
    override fun skipped(case: Case) = scene == "workout-over" && case.width == 320 && case.font == 200

    private fun ComposeTestRule.pickPart(name: String) = pickChip(name, "전체 부위")

    private fun ComposeTestRule.pickChip(name: String, first: String) {
        onNodeWithText(name).performScrollTo().performClick()
        // 고른 뒤 줄을 처음으로 되돌림
        onNode(hasScrollAction() and hasAnyDescendant(hasText(first))).performSemanticsAction(SemanticsActions.ScrollBy) { it(-9999f, 0f) }
    }

    companion object {
        fun cases(vararg scenes: String) = scenes.flatMap { scene -> ScreenTest.cases().map { arrayOf(scene, it.single()) } }
    }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class HomeScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("home", "home-empty", "home-active", "home-save-failed") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class WorkoutScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("workout-rest", "workout-paused", "workout-over", "workout-kinds", "workout-error") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class WorkoutTypesTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("workout-free", "workout-bodyweight", "workout-added", "workout-assisted", "workout-time", "workout-no-notice") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class TimerScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("timer-idle", "timer-error", "timer-running", "timer-paused", "timer-over", "timer-rest") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class SheetScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("sheet-busy", "sheet-item", "sheet-set", "sheet-rest", "sheet-note", "sheet-finish", "sheet-plates", "sheet-smith") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ListScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("starter", "picker", "picker-none", "summary", "summary-free") }
}
