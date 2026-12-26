package com.setive.app

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.data.BackupJson
import com.setive.core.data.builtInLibrary
import com.setive.core.data.prototype.MemoryAutoBackup
import com.setive.core.data.prototype.MemoryRecords
import com.setive.core.data.prototype.MemoryTimer
import com.setive.core.data.prototype.PrototypeData
import com.setive.core.data.prototype.PrototypeData.objects
import com.setive.core.data.prototype.PrototypeData.strings
import com.setive.core.data.prototype.PrototypeData.text
import com.setive.core.designsystem.LeaveSheet
import com.setive.core.designsystem.RestTimeSheet
import com.setive.core.designsystem.Screen
import com.setive.core.designsystem.SetKindSheet
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.of
import com.setive.core.domain.AutoBackupState
import com.setive.core.domain.Backup
import com.setive.core.domain.Messages
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.Health
import com.setive.core.domain.health.WatchActivity
import com.setive.core.domain.health.dayWeights
import com.setive.core.domain.timer.RestLabel
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.timer.TimerPermissions
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.workout.ExerciseDraft
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.Period
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.StatMetric
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.WorkoutSession
import com.setive.core.domain.workout.change
import com.setive.core.domain.workout.ready
import com.setive.core.domain.workout.settings
import com.setive.feature.exercise.ExerciseFormScreen
import com.setive.feature.exercise.ExerciseMenuSheet
import com.setive.feature.history.AddWatchWorkoutSheet
import com.setive.feature.history.NewRecordSheet
import com.setive.feature.history.RecordDeleteSheet
import com.setive.feature.history.RecordDiscardSheet
import com.setive.feature.history.RecordEditScreen
import com.setive.feature.history.RecordMenuSheet
import com.setive.feature.history.RecordsView
import com.setive.feature.history.WatchWorkoutSheet
import com.setive.feature.history.WeightSheet
import com.setive.feature.history.WorkoutTimeSheet
import com.setive.feature.routine.RoutineEditScreen
import com.setive.feature.routine.RoutineMenuSheet
import com.setive.feature.settings.BackupSheet
import com.setive.feature.settings.BackupSheets
import com.setive.feature.settings.BackupViewModel
import com.setive.feature.settings.Document
import com.setive.feature.settings.HealthActions
import com.setive.feature.settings.HealthIntroSheet
import com.setive.feature.settings.PrepareTimeSheet
import com.setive.feature.settings.SettingsPage
import com.setive.feature.settings.StepGoalSheet
import com.setive.feature.workout.PhoneActions
import com.setive.feature.workout.WorkoutSheets
import com.setive.feature.workout.WorkoutViewModel
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import org.robolectric.RuntimeEnvironment

/** 프로토타입에서 실제 조작으로 만든 상태를 그대로 넣은 앱 */
class PrototypeScene(private val name: String) {
    private val state = JSONObject(File(System.getProperty("setive.reference")!!, "$name.json").readText())
    private val records = state.getJSONObject("records")
    private val clock = Clock.fixed(Instant.ofEpochMilli(state.getLong("now")), ZoneId.systemDefault())
    private val library = builtInLibrary()
    val store = MemoryRecords(PrototypeData.records(records), library, LoadProblem.Unavailable.takeIf { state.optBoolean("failed") })
    val timer = MemoryTimer(clock::millis)
    private val messages = Messages()
    val viewModel = WorkoutViewModel(store, timer, messages, WorkoutSession(store, timer, messages, clock::millis), clock, SavedStateHandle())
    val source = PrototypeData.source(state.getJSONObject("health"))
    val health = Health(source, store, messages, clock::millis, CoroutineScope(Dispatchers.Unconfined)).apply { refresh() }
    val openItem = state.text("open").ifEmpty { null }
    private val format = BackupJson(library.exercises)
    private val backups = BackupViewModel(RuntimeEnvironment.getApplication(), store, timer, format, viewModel.messages, clock, MemoryAutoBackup(autoBackup()))
    private val pages = mapOf(
        "body" to SettingsPage.Weight, "health" to SettingsPage.Health, "view" to SettingsPage.View, "data" to SettingsPage.Backup,
        "train" to SettingsPage.Training, "noti" to SettingsPage.Alerts, "info" to SettingsPage.Info,
    )
    private val stack = state.getJSONArray("stack").objects()
    private val tab = listOf("home", "routines", "records", "settings").indexOf(state.optString("tab", "home"))
    private val routes = stack.map {
        when (val n = it.getString("n")) {
            "picker" -> if (it.text("mode") == "browse") "browse:" + BodyPart.Back.name else "pick"
            "exercise" -> "exercise:" + it.getString("id")
            "myex" -> "my-exercises"
            "starter" -> "starter:" + it.getString("id")
            "record" -> (if (it.optBoolean("fresh")) "summary:" else "record:") + it.optString("id")
            "plates" -> "plates:" + if (it.text("u") == "lb") WeightUnit.Lb.name else ""
            "doc" -> "document:" + mapOf("help" to Document.Help, "privacy" to Document.Privacy, "terms" to Document.Terms).getValue(it.getString("k")).name
            "set" -> "settings:" + pages.getValue(it.getString("k")).name
            "body" -> "weights"
            "cardio" -> "cardio:" + if (it.text("t") == "bike") Activity.Bike.name else ""
            else -> n
        }
    }

    init {
        records.optJSONObject("timer")?.let { t ->
            val rest = if (t.getString("kind") == "solo") null else RestLabel(t.text("itemId").ifEmpty { null }, t.text("setId").ifEmpty { null }, "", "")
            if (t.getString("kind") == "set") timer.startTimed(t.getInt("init"), rest!!) else timer.start(t.getInt("init"), rest)
            val status = mapOf("run" to TimerStatus.Running, "pause" to TimerStatus.Paused, "over" to TimerStatus.Over).getValue(t.getString("st"))
            val left = if (status == TimerStatus.Over) 0 else state.getLong("left")
            timer.timer.update { it!!.copy(status = status, spanSec = t.getInt("span"), endAt = clock.millis() + left, leftMs = left) }
        }
        timer.updateOptions { it.copy(windowHintSeen = !state.getBoolean("windowHint")) }
        openItem?.let(viewModel.session::open)
        viewModel.permissions.value = TimerPermissions(
            state.getBoolean("notification"), canAskNotification = state.has("asked") && !state.getBoolean("asked"),
            exactAlarm = state.getBoolean("alarm"), window = state.optBoolean("window", true),
        )
        if (state.getBoolean("saveFailed")) {
            store.failing = true
            store.change { it }
        }
        if (state.optBoolean("loading")) store.state.value = RecordState.Loading
    }

    val firstSet get() = store.ready?.records?.active?.items?.firstOrNull()?.let { it.id to it.sets.first().id }

    /** 기록 탭에서 보던 자리. 프로토타입의 달은 0부터 셈 */
    private val recordsView = state.optJSONObject("calendar")?.let { c ->
        RecordsView(
            stats = c.getString("view") == "stat",
            month = c.optJSONArray("month")?.let { YearMonth.of(it.getInt(0), it.getInt(1) + 1) },
            day = c.text("day").ifEmpty { null }?.split("-")?.map(String::toInt)?.let { (year, month, day) -> LocalDate.of(year, month, day) },
            period = mapOf("day" to Period.Day, "week" to Period.Week, "month" to Period.Month).getValue(c.getString("period")),
            back = c.getInt("back"),
            metric = mapOf("sets" to StatMetric.Sets, "vol" to StatMetric.Volume, "min" to StatMetric.Time).getValue(c.getString("metric")),
            part = c.text("part").ifEmpty { null }?.let(PrototypeData::part),
        )
    } ?: RecordsView()

    private fun autoBackup() = records.optJSONObject("auto")?.let { AutoBackupState(it.getString("dir"), it.getBoolean("failed")) } ?: AutoBackupState()

    /** 백업에 든 내용만 있으면 되는 창 */
    private fun backupSheet() = when (name) {
        "sheet-restore" -> ready.records.let {
            BackupSheet.Restore(Backup(clock.millis() - 20 * 86_400_000L, Records(routines = it.routines.take(2), workouts = it.workouts.drop(20)), TimerOptions(), hasWeights = false))
        }
        "sheet-restore-body" -> ready.records.let {
            BackupSheet.Restore(Backup(clock.millis() - 20 * 86_400_000L, Records(routines = it.routines.take(2), workouts = it.workouts.drop(20), weights = it.weights.drop(4)), TimerOptions()))
        }
        "sheet-unreadable" -> BackupSheet.Unreadable
        "sheet-wipe", "sheet-wipe-health" -> BackupSheet.Wipe
        else -> null
    }

    init {
        val chosen = PrototypeData.options(records.getJSONObject("settings"))
        timer.updateOptions { chosen.copy(windowHintSeen = it.windowHintSeen) }
        backups.sheet.value = backupSheet()
    }

    private val prepareSec = timer.options.value.prepareSec

    /** 휴대폰의 권한 창과 설정을 여는 자리 */
    var phone = HealthActions()

    /** 커서와 굵은 테두리 없이 견주려고 입력을 마침 */
    var clearFocus: () -> Unit = {}
        private set

    @Composable
    fun App() {
        val focus = LocalFocusManager.current
        clearFocus = { focus.clearFocus() }
        if (draft == null) SetiveScreen(viewModel, backups, store, library, format, PhoneActions(), {}, {}, {}, health, phone, "1.0.0", WindowInsets(0), WindowInsets(0), tab, routes, recordsView) else Edit(draft)
    }

    /** 고치던 내용. 저장하지 않은 값이므로 그 화면만 직접 엶 */
    private val draft = stack.lastOrNull()?.takeIf { it.has("draft") && !name.startsWith("sheet") }
    private val editor = RecordEditor(store, viewModel.messages, clock::millis)
    private val ready get() = store.state.value as RecordState.Ready

    @Composable
    private fun Edit(top: JSONObject) = Screen(Modifier.fillMaxSize()) {
        val o = top.getJSONObject("draft")
        val connected by health.state.collectAsStateWithLifecycle()
        when (top.getString("n")) {
            "routine" -> RoutineEditScreen(
                PrototypeData.routine(o), top.optBoolean("isNew"), imported = false, ready, editor, format, viewModel.messages,
                emptyList(), {}, {}, {}, {}, {},
            )
            "record" -> RecordEditScreen(
                PrototypeData.workout(o, recorded = true), top.optBoolean("isNew"), ready, editor, format, clock::millis, emptyList(), {}, {}, {}, {},
                WatchActivity(connected.shown(ready.records.health), ready.records, clock.millis()), {}, {}, {},
            )
            "exform" -> {
                val start = ExerciseDraft(
                    o.getString("name"), PrototypeData.part(o.getString("part")), Equipment.entries.first { it.label == o.getString("eq") },
                    PrototypeData.types.getValue(o.getString("type")), o.getJSONArray("sub").strings().map(PrototypeData::part), o.getString("alias"), o.getString("fig"),
                )
                ExerciseFormScreen(start, top.text("id").ifEmpty { null }, top.optBoolean("pick"), ready, editor, viewModel.messages, {}, {}, {})
            }
        }
    }

    /** 아래에서 올라온 창만 */
    @Composable
    fun Sheet() = Screen(Modifier.fillMaxSize()) {
        val focus = LocalFocusManager.current
        clearFocus = { focus.clearFocus() }
        val ready by store.state.collectAsStateWithLifecycle()
        WorkoutSheets(viewModel, ready as RecordState.Ready, PhoneActions())
        BackupSheets(backups, ready as RecordState.Ready, {}, {})
        OtherSheets(ready as RecordState.Ready)
    }

    private fun record(ready: RecordState.Ready) = ready.records.workouts.first()

    @Composable
    private fun OtherSheets(ready: RecordState.Ready) {
        val routine = ready.records.routines.firstOrNull()
        val rest = ready.records.settings.restSec
        when (name) {
            "sheet-routine" -> RoutineMenuSheet(routine!!, editor, {}, {})
            "sheet-kind" -> routine!!.items.first().let { SetKindSheet(ready.exercises[it.exerciseId].name, it.sets, it.sets[1].id, {}, {}) }
            "sheet-exercise" -> ExerciseMenuSheet(ready.exercises["cmine1"], editor, {}, {})
            "sheet-exrest" -> {
                val (id, sec) = ready.records.restByExercise.entries.single()
                RestTimeSheet("${ready.exercises[id].name} 기본 휴식", sec, {}, "공통 기본값 쓰기 (${durationText(rest)})") {}
            }
            "sheet-default-rest" -> RestTimeSheet("기본 휴식", rest, {}, null) {}
            "sheet-prepare", "sheet-prepare-error" -> PrepareTimeSheet(prepareSec, {}) {}
            "sheet-leave" -> LeaveSheet({}, {})
            "sheet-record" -> RecordMenuSheet(record(ready), {}, {}, {}, {})
            "sheet-record-delete" -> RecordDeleteSheet(record(ready), ready, editor, {}, {})
            "sheet-record-new" -> NewRecordSheet(LocalDate.of(2026, 12, 20), ready.records.routines, {}, {})
            "sheet-when", "sheet-when-error" -> WorkoutTimeSheet(record(ready), clock::millis, {}) { _, _ -> }
            "sheet-weigh", "sheet-weigh-edit", "sheet-weigh-error", "sheet-weigh-watch" -> {
                val connected by health.state.collectAsStateWithLifecycle()
                val weights = dayWeights(ready.records.weights, connected.shown(ready.records.health).weights)
                val today = LocalDate.now(clock)
                val day = PrototypeData.day(state.getJSONObject("sheet").getString("day"))
                WeightSheet(day, ready.records.weights, weights, ready.records.settings.unit, today, editor) {}
            }
            "sheet-watch-run", "sheet-watch-walks", "sheet-watch-lift", "sheet-watch-add" -> {
                val ids = state.getJSONObject("sheet").optJSONArray("ids")?.strings()
                val connected by health.state.collectAsStateWithLifecycle()
                val activity = WatchActivity(connected.data, ready.records, clock.millis())
                val opened = if (ids == null) listOf(activity.missed!!) else activity.workouts.filter { it.id in ids }
                health.need(opened)
                opened.singleOrNull()?.let { health.needSplits(it.id) }
                val read = connected.data.workouts.filter { workout -> opened.any { it.id == workout.id } }
                if (name == "sheet-watch-add") AddWatchWorkoutSheet(read.single(), ready.records.routines, {}, {})
                else WatchWorkoutSheet(read, {}, onAdd = if (name == "sheet-watch-lift") ({}) else null)
            }
            "sheet-health-intro" -> HealthIntroSheet({}, {})
            "sheet-goal", "sheet-goal-error" -> StepGoalSheet(ready.records.health.stepGoal, {}) {}
            "sheet-record-discard" -> RecordDiscardSheet({}, {})
        }
    }
}
