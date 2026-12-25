package com.setive.app

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.setive.core.designsystem.SetiveTheme
import com.setive.core.domain.workout.ready
import com.setive.feature.workout.Start
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 종료를 잊은 운동을 끝낼 때 고른 버튼대로 종료 시각이 남는지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class LateFinishTest {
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

    private fun PrototypeScene.records() = store.ready!!.records

    /** 창을 열고 [button]을 누름. 마지막 세트를 완료한 시각과 저장한 종료 시각을 돌려줌 */
    private fun finish(app: PrototypeScene, button: String, open: PrototypeScene.() -> Unit): Pair<Long, Long> {
        val last = app.records().active!!.items.flatMap { it.sets }.mapNotNull { it.doneAt }.max()
        // 예시 운동은 방금 시작한 것으로 되어 있어 마지막 세트보다 앞으로 옮김
        app.store.change { it.copy(active = it.active!!.copy(startAt = last - 3_600_000)) }
        val before = app.records().workouts
        app.open()
        compose.setContent { SetiveTheme { app.Sheet() } }
        compose.onNodeWithText(button).performClick()
        compose.waitForIdle()
        return last to app.records().workouts.single { it !in before }.endAt!!
    }

    @Test
    fun finishAtTheLastSet() {
        val app = PrototypeScene("sheet-finish-late")
        val (last, end) = finish(app, "마지막 세트 시각으로 끝내기") { viewModel.requestFinish() }
        assertEquals(last, end)
        assertNull(app.records().active)
    }

    @Test
    fun finishNow() {
        val app = PrototypeScene("sheet-finish-late")
        val (last, end) = finish(app, "지금 시각으로 끝내기") { viewModel.requestFinish() }
        assertEquals(130 * 60_000L, end - last)
    }

    @Test
    fun startAnotherAfterSavingAtTheLastSet() {
        val app = PrototypeScene("sheet-busy-late")
        val (last, end) = finish(app, "마지막 세트 시각으로 저장하고 새로 시작") { viewModel.request(Start.Free) }
        assertEquals(last, end)
        assertEquals("자유 운동", app.records().active!!.name)
    }

    @Test
    fun startAnotherAfterSavingNow() {
        val app = PrototypeScene("sheet-busy-late")
        val (last, end) = finish(app, "지금 시각으로 저장하고 새로 시작") { viewModel.request(Start.Free) }
        assertEquals(26 * 3_600_000L, end - last)
        assertEquals("자유 운동", app.records().active!!.name)
    }
}
