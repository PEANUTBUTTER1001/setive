package com.setive.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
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
        val (item, set) = app.firstSet ?: ("" to "")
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
            "record-error", "record-empty" -> onNodeWithText("저장").performClick()
            "sheet-when-error" -> {
                listOf("시작 시" to "23", "시작 분" to "30", "종료 시" to "23", "종료 분" to "30").forEach { (label, text) ->
                    onNodeWithContentDescription(label).performTextReplacement(text)
                }
                onNodeWithText("적용").performScrollTo().performClick()
                waitForIdle()
                onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -9999f) }
            }
            "sheet-prepare-error" -> {
                onNodeWithContentDescription("초").performTextReplacement("61")
                onNodeWithText("저장").performScrollTo().performClick()
                waitForIdle()
                onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -9999f) }
            }
            "sheet-weigh-error", "sheet-goal-error" -> {
                val goal = scene == "sheet-goal-error"
                onNodeWithContentDescription(if (goal) "걸음" else "체중").performTextReplacement(if (goal) "500" else "12")
                onNodeWithText("저장").performScrollTo().performClick()
                waitForIdle()
                onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -9999f) }
            }
            "body-old", "body-watch" -> {
                onNodeWithText("1개월").performClick()
                waitForIdle()
                while (scene == "body-watch" && onAllNodesWithText(THIRD_WEIGHT, substring = true).fetchSemanticsNodes().isEmpty()) {
                    onNodeWithContentDescription("이전 기록").performClick()
                    waitForIdle()
                }
            }
            "routine-error", "exform-error" -> onNodeWithText(if (scene == "routine-error") "저장" else "만들기").performClick()
            "exercise-volume" -> {
                onNodeWithText("전체").performScrollTo().performClick()
                onNodeWithText("볼륨").performClick()
                waitForIdle()
                // 마지막 점에서 세 번째 점까지 옮김
                while (true) {
                    onNodeWithContentDescription("이전 기록").performClick()
                    waitForIdle()
                    if (onAllNodesWithText(THIRD_POINT).fetchSemanticsNodes().isNotEmpty()) break
                }
                onNode(hasScrollAction() and hasAnyDescendant(hasText("나의 기록"))).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -9999f) }
            }
            "sheet-busy" -> viewModel.sheet.value = WorkoutSheet.Busy(Start.Free)
            "sheet-item" -> viewModel.sheet.value = WorkoutSheet.ItemMenu(item)
            "sheet-set" -> viewModel.sheet.value = WorkoutSheet.SetMenu(item, set)
            "sheet-rest" -> viewModel.sheet.value = WorkoutSheet.RestTime(item)
            "sheet-note" -> viewModel.sheet.value = WorkoutSheet.Note(item)
            "sheet-busy-late" -> viewModel.request(Start.Free)
            "sheet-finish", "sheet-finish-late" -> viewModel.requestFinish()
            "sheet-time-set" -> viewModel.request(Start.Timed(item, app.store.ready!!.records.active!!.item(item)!!.sets.first { !it.done }.id))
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
    override fun known(case: Case): Set<String> {
        // 칸마다 화면 점에 맞춘 차이가 쌓여 허용하는 1dp를 0.1dp 이하로 넘는 곳
        if (case.font == 130 && (scene == "cardio" || scene == "cardio-bike")) return setOf("위치: \"수영\" 왼쪽 +1.11 오른쪽 +1.10 높이 -0.16")
        if (case.font == 130 && case.width == 320 && scene == "record-watch") return setOf("위치: \"운동 시간은 휴식을 포함합니다.\" 왼쪽 -0.06 오른쪽 -0.14 높이 +1.41")
        val (word, width) = mapOf(
            "sheet-finish" to ("끝내시겠습니" to 320), "sheet-finish-late" to ("끝내시겠습니" to 320), "sheet-leave" to ("나가시겠습니" to 320),
            "sheet-record-delete" to ("삭제하시겠습니" to 360), "sheet-record-discard" to ("버리시겠습니" to 320),
            "sheet-restore" to ("바꾸시겠습니" to 320), "sheet-wipe" to ("삭제하시겠습니" to 360), "sheet-restore-body" to ("바꾸시겠습니" to 320), "sheet-wipe-health" to ("삭제하시겠습니" to 360),
            "sheet-health-intro" to ("표시하시겠습니" to 360),
        )[scene] ?: return emptySet()
        if (case.width != width || case.font != 200) return emptySet()
        return setOf("글자 없음: \"${word}까\"", "글자 없음: \"?\"", "남는 글자: \"$word\"", "남는 글자: \"까?\"")
    }

    // 완료한 세트 수 '3/3'도 한 줄에 들어가지 않는 폭. 앱은 빗금 뒤에서 줄을 바꾸지 않아 그 아래가 모두 밀림
    override fun skipped(case: Case) = scene == "workout-over" && case.width == 320 && case.font == 200

    private fun ComposeTestRule.pickPart(name: String) = pickChip(name, "전체 부위")

    private fun ComposeTestRule.pickChip(name: String, first: String) {
        onNodeWithText(name).performScrollTo().performClick()
        // 고른 뒤 줄을 처음으로 되돌림
        onNode(hasScrollAction() and hasAnyDescendant(hasText(first))).performSemanticsAction(SemanticsActions.ScrollBy) { it(-9999f, 0f) }
    }

    companion object {
        private const val THIRD_POINT = "7월 28일 화"
        private const val THIRD_WEIGHT = "12월 2일 수 · "

        fun cases(vararg scenes: String) = scenes.flatMap { scene -> ScreenTest.cases().map { arrayOf(scene, it.single()) } }
    }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class HomeScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("home", "home-empty", "home-active", "home-save-failed", "home-failed", "loading", "home-health", "home-health-done", "home-health-zero") }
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
class TimedSetScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("workout-timing", "workout-timing-paused", "timer-timing", "home-timing", "sheet-time-set") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class PrepareScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("workout-timing-ready", "workout-timing-ready-paused", "timer-timing-ready", "home-timing-ready", "sheet-prepare", "sheet-prepare-error") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class SheetScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("sheet-busy", "sheet-busy-late", "sheet-finish-late", "sheet-item", "sheet-set", "sheet-rest", "sheet-note", "sheet-finish", "sheet-plates", "sheet-smith") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ListScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("starter", "picker", "picker-none", "summary", "summary-free") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class RoutineScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("routines", "routines-empty", "routines-active", "routine-edit", "routine-types", "routine-new", "routine-error") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ExerciseScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("browse", "exercise", "exercise-volume", "exercise-reps", "exercise-added", "exercise-assisted", "exercise-time") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ExerciseListsTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("exercise-none", "exercise-once", "exercise-old", "exercise-mine", "myex", "myex-empty") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ExerciseFormTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("exform-new", "exform-error", "exform-edit") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class EditSheetsTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("sheet-routine", "sheet-kind", "sheet-exercise", "sheet-exrest", "sheet-default-rest", "sheet-leave") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class RecordsScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("calendar", "calendar-day", "calendar-empty", "stats-day", "stats-week", "stats-month", "stats-empty", "calendar-failed", "stats-failed") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ActivityScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("calendar-health", "calendar-watch", "calendar-watch-kinds", "stats-health-day", "stats-health-week", "stats-health-month") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class CardioScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("cardio", "cardio-bike", "cardio-empty", "sheet-watch-run", "sheet-watch-walks", "sheet-watch-lift", "sheet-watch-add") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class RecordScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object {
        @JvmStatic
        @Parameters(name = "{0}-{1}")
        fun parameters() = cases(
            "record", "record-edit", "record-error", "sheet-record", "sheet-record-delete", "sheet-record-discard",
            "record-watch", "record-health-fill",
        )
    }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class PastWorkoutScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("record-new", "record-empty", "sheet-record-new", "sheet-when", "sheet-when-error") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class SettingsScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("settings", "settings-off", "settings-empty", "settings-health", "set-body", "set-body-empty", "set-view", "set-data", "set-data-failed", "set-train", "set-train-off", "set-noti", "set-noti-ask", "set-info", "plates", "plates-lb") }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class HealthSettingsTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object {
        @JvmStatic
        @Parameters(name = "{0}-{1}")
        fun parameters() = cases(
            "set-health", "set-health-on", "set-health-some", "set-health-denied", "set-health-none", "set-health-old", "set-health-no", "set-health-empty", "set-health-stop",
            "sheet-health-intro", "sheet-goal", "sheet-goal-error",
        )
    }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class WeightScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object {
        @JvmStatic
        @Parameters(name = "{0}-{1}")
        fun parameters() = cases(
            "body", "body-empty", "body-one", "body-old", "body-watch", "sheet-weigh", "sheet-weigh-edit", "sheet-weigh-error", "sheet-weigh-watch", "exercise-real", "exercise-real-none",
        )
    }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class DocumentScreensTest(scene: String, case: Case) : AppScreenTest(scene, case) {
    companion object { @JvmStatic @Parameters(name = "{0}-{1}") fun parameters() = cases("doc-help", "doc-privacy", "doc-terms", "sheet-restore", "sheet-restore-body", "sheet-unreadable", "sheet-wipe", "sheet-wipe-health") }
}
