package com.setive.app

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.data.builtInLibrary
import com.setive.core.data.prototype.FixedSettings
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.data.prototype.PrototypeData
import com.setive.core.data.prototype.PrototypeData.objects
import com.setive.core.data.prototype.PrototypeData.text
import com.setive.core.designsystem.Screen
import com.setive.core.domain.Messages
import com.setive.core.domain.timer.RestLabel
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.workout.RecordState
import com.setive.feature.workout.PhoneActions
import com.setive.feature.workout.TimerPermissions
import com.setive.feature.workout.WorkoutSheets
import com.setive.feature.workout.WorkoutViewModel
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.update
import org.json.JSONObject

/** 프로토타입에서 실제 조작으로 만든 상태를 그대로 넣은 앱 */
class PrototypeScene(name: String) {
    private val state = JSONObject(File(System.getProperty("setive.reference")!!, "$name.json").readText())
    private val records = state.getJSONObject("records")
    private val clock = Clock.fixed(Instant.ofEpochMilli(state.getLong("now")), ZoneId.systemDefault())
    private val library = builtInLibrary()
    val store = MemoryRecords(PrototypeData.records(records), library)
    val timer = MemoryTimer(clock::millis)
    val viewModel = WorkoutViewModel(store, timer, FixedSettings(), Messages(), clock, SavedStateHandle())
    val openItem = state.text("open").ifEmpty { null }
    private val routes = state.getJSONArray("stack").objects().map {
        when (val n = it.getString("n")) {
            "picker" -> "pick"
            "starter" -> "starter:" + it.getString("id")
            "record" -> "summary:" + it.getString("id")
            else -> n
        }
    }

    init {
        records.optJSONObject("timer")?.let { t ->
            val rest = if (t.getString("kind") == "solo") null else RestLabel(t.text("itemId").ifEmpty { null }, t.text("setId").ifEmpty { null }, "", "")
            timer.start(t.getInt("init"), rest)
            val status = mapOf("run" to TimerStatus.Running, "pause" to TimerStatus.Paused, "over" to TimerStatus.Over).getValue(t.getString("st"))
            val left = if (status == TimerStatus.Over) 0 else state.getLong("left")
            timer.timer.update { it!!.copy(status = status, spanSec = t.getInt("span"), endAt = clock.millis() + left, leftMs = left) }
        }
        timer.updateOptions { it.copy(windowHintSeen = !state.getBoolean("windowHint")) }
        openItem?.let(viewModel.session::open)
        viewModel.permissions.value = TimerPermissions(notification = state.getBoolean("notification"), exactAlarm = state.getBoolean("alarm"))
        if (state.getBoolean("saveFailed")) {
            store.failing = true
            store.change { it }
        }
    }

    val firstSet get() = store.state.value.let { it as RecordState.Ready }.records.active!!.items.first().let { it.id to it.sets.first().id }

    /** 커서와 굵은 테두리 없이 견주려고 입력을 마침 */
    var clearFocus: () -> Unit = {}
        private set

    @Composable
    fun App() {
        val focus = LocalFocusManager.current
        clearFocus = { focus.clearFocus() }
        SetiveScreen(viewModel, store, library.starters, PhoneActions(), WindowInsets(0), WindowInsets(0), routes)
    }

    /** 아래에서 올라온 창만 */
    @Composable
    fun Sheet() = Screen(Modifier.fillMaxSize()) {
        val ready by store.state.collectAsStateWithLifecycle()
        WorkoutSheets(viewModel, ready as RecordState.Ready, PhoneActions())
    }
}
