package com.setive.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.LeaveSheet
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.Screen
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.SheetHost
import com.setive.core.designsystem.Snackbar
import com.setive.core.designsystem.TabBar
import com.setive.core.designsystem.TabItem
import com.setive.core.designsystem.rem
import com.setive.core.domain.Messages
import com.setive.core.domain.RecordFormat
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.Health
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.health.WatchActivity
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.health.dayWeights
import com.setive.core.domain.workout.ExerciseDraft
import com.setive.core.domain.workout.Library
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.changeSettings
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.newId
import com.setive.core.domain.workout.pastWorkout
import com.setive.core.domain.workout.ready
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.toRoutine
import com.setive.feature.exercise.ExerciseFormScreen
import com.setive.feature.exercise.ExerciseScreen
import com.setive.feature.exercise.MyExercisesScreen
import com.setive.feature.exercise.PickExercisesScreen
import com.setive.feature.exercise.draft
import com.setive.feature.exercise.newExerciseDraft
import com.setive.feature.history.AddWatchWorkoutSheet
import com.setive.feature.history.CardioScreen
import com.setive.feature.history.NewRecordSheet
import com.setive.feature.history.RecordEditScreen
import com.setive.feature.history.RecordScreen
import com.setive.feature.history.RecordsScreen
import com.setive.feature.history.RecordsView
import com.setive.feature.history.WatchView
import com.setive.feature.history.WatchWorkoutSheet
import com.setive.feature.history.WeightScreen
import com.setive.feature.history.WeightSheet
import com.setive.feature.routine.RoutineEditScreen
import com.setive.feature.routine.RoutinesScreen
import com.setive.feature.routine.StarterRows
import com.setive.feature.routine.StarterScreen
import com.setive.feature.settings.BackupEvent
import com.setive.feature.settings.BackupSheet
import com.setive.feature.settings.BackupSheets
import com.setive.feature.settings.BackupViewModel
import com.setive.feature.settings.Document
import com.setive.feature.settings.DocumentScreen
import com.setive.feature.settings.HealthActions
import com.setive.feature.settings.PlatesScreen
import com.setive.feature.settings.SettingsActions
import com.setive.feature.settings.SettingsPage
import com.setive.feature.settings.SettingsPageScreen
import com.setive.feature.settings.SettingsScreen
import com.setive.feature.workout.HomeScreen
import com.setive.feature.workout.LoadNotice
import com.setive.feature.workout.MiniDock
import com.setive.feature.workout.PhoneActions
import com.setive.feature.workout.RestDock
import com.setive.feature.workout.ResumeWorkout
import com.setive.feature.workout.SaveNotice
import com.setive.feature.workout.Start
import com.setive.feature.workout.TimerScreen
import com.setive.feature.workout.WorkoutEvent
import com.setive.feature.workout.WorkoutScreen
import com.setive.feature.workout.WorkoutSheets
import com.setive.feature.workout.WorkoutViewModel
import com.setive.feature.workout.rememberToday
import java.time.LocalDate
import kotlinx.coroutines.delay

/** 탭 위에 쌓이는 화면의 이름. 앱이 정리됐다가 돌아와도 보던 화면을 되살리도록 글자로 보관 */
private object Route {
    const val WORKOUT = "workout"
    const val TIMER = "timer"
    const val STARTER = "starter:"
    /** 방금 끝낸 운동 */
    const val SUMMARY = "summary:"
    const val RECORD = "record:"
    const val EDIT_RECORD = "record-edit:"

    /** 지난 운동 추가. 뒤에 날짜, 워치 운동이면 시작과 종료 시각, 골랐으면 루틴 */
    const val NEW_RECORD = "record-new:"

    /** 종목 고르기. 고른 종목은 바로 아래에 쌓인 화면으로 */
    const val PICK = "pick"

    /** 종목 살펴보기. 뒤에 처음 고를 부위 */
    const val BROWSE = "browse:"
    const val EXERCISE = "exercise:"
    const val MY_EXERCISES = "my-exercises"
    const val NEW_EXERCISE = "exercise-new"
    const val EDIT_EXERCISE = "exercise-edit:"
    const val NEW_ROUTINE = "routine-new"
    const val EDIT_ROUTINE = "routine-edit:"

    /** 운동 기록을 옮긴 새 루틴 */
    const val RECORD_ROUTINE = "routine-from:"

    /** 봉과 원판. 뒤에 처음 보여 줄 단위 */
    const val PLATES = "plates:"
    const val DOCUMENT = "document:"

    /** 도움말의 건강 데이터부터 */
    const val HEALTH_HELP = "health-help"

    /** 설정의 하위 화면 */
    const val SETTINGS = "settings:"
    const val WEIGHTS = "weights"

    /** 유산소 기록. 뒤에 처음 고를 종류 */
    const val CARDIO = "cardio:"
}

private object Tab {
    const val HOME = 0
    const val ROUTINES = 1
    const val RECORDS = 2
    const val SETTINGS = 3
}

private fun String?.after(prefix: String) = this?.takeIf { it.startsWith(prefix) }?.removePrefix(prefix)

private val tabs = listOf(
    TabItem(SetiveIcon.Home, "홈"),
    TabItem(SetiveIcon.List, "루틴"),
    TabItem(SetiveIcon.Calendar, "기록"),
    TabItem(SetiveIcon.Settings, "설정"),
)

/** 앱 전체 화면. 화면 이동, 아래쪽 휴식 표시와 탭, 안내, 아래 창을 묶음 */
@Composable
fun SetiveScreen(
    workouts: WorkoutViewModel,
    backups: BackupViewModel,
    store: RecordStore,
    library: Library,
    format: RecordFormat,
    phone: PhoneActions,
    /** 시스템의 파일 고르기 창을 엶 */
    onSaveBackup: () -> Unit,
    onOpenBackup: () -> Unit,
    onPickBackupFolder: () -> Unit,
    health: Health,
    phoneHealth: HealthActions,
    version: String,
    systemBars: WindowInsets = WindowInsets.safeDrawing,
    navigationBar: WindowInsets = WindowInsets.navigationBars,
    startTab: Int = Tab.HOME,
    routes: List<String> = emptyList(),
    startRecords: RecordsView = RecordsView(),
) {
    val messages = workouts.messages
    val starters = library.starters
    val editor = remember(store, messages) { RecordEditor(store, messages, workouts.clock::millis) }
    val sheets = remember { SheetHost() }
    val holder = rememberSaveableStateHolder()
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    var stack by rememberSaveable { mutableStateOf(routes) }
    val route = stack.lastOrNull()
    val state by store.state.collectAsStateWithLifecycle()

    // 화면 사이에 주고받는 값. 받은 화면이 쓰고 나면 비움
    var picked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var created by rememberSaveable { mutableStateOf<String?>(null) }
    var search by rememberSaveable { mutableStateOf(listOf("", "", "")) }

    var recordsView by rememberSaveable(stateSaver = RecordsView.Saver) { mutableStateOf(startRecords) }

    /** 종목 고르기를 열면 바로 검색 */
    var toSearch by rememberSaveable { mutableStateOf(false) }

    /** 저장하지 않은 내용이 있는 화면 */
    var unsaved by rememberSaveable { mutableStateOf(emptyList<String>()) }

    fun show(next: List<String>) {
        (stack - next.toSet()).forEach(holder::removeState)
        unsaved = unsaved.filter { it in next }
        stack = next
    }

    fun showTab(next: Int) {
        show(emptyList())
        if (next != tab) holder.removeState("tab$tab")
        tab = next
    }

    val push = { next: String -> if (route != next) show(stack + next) }
    val pop = { show(stack.dropLast(1)) }
    val home = { showTab(Tab.HOME) }
    val openTimer = { push(Route.TIMER) }
    val openExercise = { id: String -> push(Route.EXERCISE + id) }
    val openRecord = { id: String -> push(Route.RECORD + id) }
    val newExercise = { part: BodyPart?, equipment: Equipment?, name: String ->
        search = listOf(part?.name.orEmpty(), equipment?.name.orEmpty(), name)
        push(Route.NEW_EXERCISE)
    }
    val markUnsaved = { on: Boolean -> if (route != null) unsaved = if (on) unsaved + route else unsaved - route }

    // 다른 화면으로 곧장 옮길 때 적던 내용이 있으면 먼저 되물음
    fun leave(act: () -> Unit) = if (unsaved.isEmpty()) act() else sheets.show { close -> LeaveSheet(close, act) }
    val openAlerts = {
        leave {
            showTab(Tab.SETTINGS)
            show(listOf(Route.SETTINGS + SettingsPage.Alerts.name))
        }
    }
    val openPlates = { push(Route.PLATES) }

    LaunchedEffect(Unit) {
        workouts.events.collect {
            when (it) {
                WorkoutEvent.OpenWorkout -> leave { show(listOf(Route.WORKOUT)) }
                WorkoutEvent.OpenTimer -> if (stack.lastOrNull() != Route.TIMER) show(stack + Route.TIMER)
                WorkoutEvent.OpenHome -> home()
                is WorkoutEvent.Finished -> {
                    store.ready?.records?.workouts?.firstOrNull { workout -> workout.id == it.workoutId }?.let { workout -> recordsView = recordsView.ofDay(dayOf(workout.startAt)) }
                    show(listOf(Route.SUMMARY + it.workoutId))
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        backups.events.collect {
            workouts.pickedSec.value = null
            if (it == BackupEvent.Wiped) home() else show(emptyList())
        }
    }
    BackHandler(stack.isNotEmpty() || tab != Tab.HOME) { if (stack.isEmpty()) home() else pop() }

    Screen(Modifier.fillMaxSize()) {
        val ready = state as? RecordState.Ready ?: return@Screen Box(Modifier.windowInsetsPadding(systemBars)) { LoadingScreen() }
        val records = ready.records
        val active = records.active
        val today = rememberToday(workouts.clock)
        val connected by health.state.collectAsStateWithLifecycle()
        val watched = connected.shown(records.health)
        val weights = remember(records.weights, watched.weights) { dayWeights(records.weights, watched.weights) }
        val weigh = { day: LocalDate -> sheets.show { close -> WeightSheet(day, records.weights, weights, records.settings.unit, today, editor, close) } }
        // 세트를 입력할 때마다 다시 정리하지 않도록 쓰는 기록만 견줌
        val activity = remember(watched, records.workouts, records.health, records.active?.startAt, today) { WatchActivity(watched, records, workouts.clock.millis()) }
        val readable = if (connected.isOn(records.health)) connected.access!!.items else emptySet()
        // 연결한 앱의 자료를 읽기 시작한 날. 모두 읽을 수 있으면 없음
        fun readFrom(item: HealthItem) = records.health.since?.takeIf { item in readable && !connected.access!!.history }?.let { dayOf(it) }

        /** [day]에 한 운동을 추가하는 화면. 직접 고르면 종목 고르기부터 엶 */
        fun addRecord(day: LocalDate, times: String, routine: Routine?) = show(listOfNotNull("${Route.NEW_RECORD}$day$times:${routine?.id.orEmpty()}", Route.PICK.takeIf { routine == null }))
        val addWatched = { workout: WatchWorkout ->
            sheets.show { close -> AddWatchWorkoutSheet(workout, records.routines, close) { addRecord(dayOf(workout.startAt), "@${workout.startAt}-${workout.endAt}", it) } }
        }
        val openWatched = { opened: List<WatchWorkout> ->
            health.need(opened)
            opened.singleOrNull()?.let { health.needSplits(it.id) }
            sheets.show { close -> OpenedWatchWorkouts(opened, health, store, workouts.clock::millis, close, addWatched) }
        }
        val watch = WatchView(activity, readable, health::need, openWatched) { push(Route.CARDIO) }
        val saveNotice = @Composable { if (ready.saveFailed) SaveNotice(store, messages, Modifier.padding(horizontal = Gutter, vertical = 0.25.rem)) }
        val loadNotice = @Composable { problem: LoadProblem -> LoadNotice(problem, store, messages) }
        val sides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal

        @Composable
        fun Starters() = StarterRows(starters, ready.exercises) { push(Route.STARTER + it.id) }

        @Composable
        fun Home() = HomeScreen(
            workouts, ready, openTimer,
            starters = { Starters() },
            loadNotice = loadNotice,
            onHelp = { push(Route.DOCUMENT + Document.Help.name) },
            onWeek = {
                recordsView = recordsView.thisWeek()
                showTab(Tab.RECORDS)
            },
            onRoutine = { push(Route.EDIT_ROUTINE + it) },
            onRecords = { showTab(Tab.RECORDS) },
            onRecord = openRecord,
            activity = activity,
            steps = connected.stepsOrZero(today, records.health),
            onToday = {
                recordsView = recordsView.ofDay(today).copy(stats = false)
                showTab(Tab.RECORDS)
            },
            onMissed = { openWatched(listOf(it)) },
            onAddMissed = addWatched,
            onSkipMissed = { health.skip(it.startAt) },
        )

        @Composable
        fun Routines() = RoutinesScreen(
            ready, starters, editor, today,
            onNew = { push(Route.NEW_ROUTINE) },
            onEdit = { push(Route.EDIT_ROUTINE + it) },
            onStart = { workouts.request(Start.Routine(it)) },
            onStarter = { push(Route.STARTER + it.id) },
            onExercise = openExercise,
            onBrowse = { push(Route.BROWSE + it?.name.orEmpty()) },
            onMyExercises = { push(Route.MY_EXERCISES) },
        )

        @Composable
        fun Records() = RecordsScreen(ready, recordsView, { recordsView = it }, today, workouts.clock::millis, openRecord, openExercise, home,
            onAdd = { day ->
                sheets.show { close ->
                    NewRecordSheet(day, records.routines, close) { addRecord(day, "", it) }
                }
            },
            weights, weigh,
            onWeights = { push(Route.WEIGHTS) },
            watch = watch,
            loadNotice = loadNotice,
        )

        @Composable
        fun Settings() {
            val permissions by workouts.permissions.collectAsStateWithLifecycle()
            SettingsScreen(
                ready, workouts.timer, permissions, backups.auto, health, weights, version, workouts.clock::millis,
                onPage = { push(Route.SETTINGS + it.name) },
                onWipe = { backups.sheet.value = BackupSheet.Wipe },
            )
        }

        @Composable
        fun SettingsPage(page: SettingsPage) {
            val permissions by workouts.permissions.collectAsStateWithLifecycle()
            SettingsPageScreen(
                page, ready, store, workouts.timer, permissions,
                SettingsActions(workouts::askNotification, phone.openNotificationSettings, phone.openAlarmSettings, onSaveBackup, onOpenBackup, onPickBackupFolder, phoneHealth),
                backups.auto, health, weights, library.exercises.size, version, workouts.clock::millis,
                onDefaultRest = {
                    store.changeSettings { settings -> settings.copy(restSec = it) }
                    workouts.pickedSec.value = null
                },
                onPlates = openPlates,
                onWeight = { push(Route.WEIGHTS) },
                onDocument = { push(Route.DOCUMENT + it.name) },
                onHealthHelp = { push(Route.HEALTH_HELP) },
                onBack = pop,
            )
        }

        @Composable
        fun EditRecord(start: Workout, isNew: Boolean) = RecordEditScreen(
            start, isNew, ready, editor, format, workouts.clock::millis, picked,
            onPickedUsed = { picked = emptyList() },
            onPickExercises = { push(Route.PICK) },
            onUnsaved = markUnsaved,
            onDeleted = { show(stack.dropLast(2)) },
            watch = activity,
            onFilled = { messages.show(it) },
            onMoved = { recordsView = recordsView.ofDay(it) },
            onBack = pop,
        )

        @Composable
        fun Record(workout: Workout, fresh: Boolean) = RecordScreen(
            workout, fresh, ready, editor,
            onEdit = { push(Route.EDIT_RECORD + workout.id) },
            onRepeat = { workouts.request(Start.Repeat(workout.id)) },
            onSaveRoutine = { push(Route.RECORD_ROUTINE + workout.id) },
            onDeleted = pop,
            weights = if (records.settings.realWeight) weights else emptyList(),
            watch = watch,
            onBack = if (fresh) home else pop,
        )

        @Composable
        fun PickExercises(onAdd: ((List<String>) -> Unit)?, part: BodyPart? = null) = PickExercisesScreen(
            ready.exercises.visible, pop, onAdd, openExercise, newExercise, part, created, onCreatedUsed = { created = null },
            toSearch = toSearch, onSearchShown = { toSearch = false },
        )

        @Composable
        fun EditRoutine(start: Routine, isNew: Boolean, imported: Boolean = false) = RoutineEditScreen(
            start, isNew, imported, ready, editor, format, messages, picked,
            onPickedUsed = { picked = emptyList() },
            onPickExercises = { push(Route.PICK) },
            onUnsaved = markUnsaved,
            onSaved = { if (isNew) showTab(Tab.ROUTINES) else pop() },
            onBack = pop,
        )

        @Composable
        fun EditExercise(start: ExerciseDraft, id: String?) {
            val below = stack.getOrNull(stack.lastIndex - 1)
            val adds = id == null && below == Route.PICK
            ExerciseFormScreen(
                start, id, adds, ready, editor, messages, markUnsaved,
                onSaved = {
                    // 내 종목에서 만들었으면 받아 갈 화면이 없음
                    if (adds || id == null && below.after(Route.BROWSE) != null) created = it
                    pop()
                },
                onBack = pop,
            )
        }

        @Composable
        fun Body(route: String) {
            val exercise = (route.after(Route.EXERCISE) ?: route.after(Route.EDIT_EXERCISE))?.let { ready.exercises[it] }
            val routine = route.after(Route.EDIT_ROUTINE)?.let { id -> records.routines.firstOrNull { it.id == id } }
            val starter = route.after(Route.STARTER)?.let { id -> starters.firstOrNull { it.id == id } }
            val record = listOf(Route.SUMMARY, Route.RECORD, Route.EDIT_RECORD, Route.RECORD_ROUTINE).firstNotNullOfOrNull(route::after)?.let { id -> records.workouts.firstOrNull { it.id == id } }
            when {
                route == Route.TIMER -> TimerScreen(workouts, phone, openAlerts, pop)
                route == Route.WORKOUT && active != null -> WorkoutScreen(
                    workouts, ready, active, phone, openAlerts, pop,
                    onPickExercises = { push(Route.PICK) },
                    onSearch = {
                        toSearch = true
                        push(Route.PICK)
                    },
                    onExercise = openExercise,
                    saveNotice = saveNotice,
                    loadNotice = loadNotice,
                )
                route == Route.PICK -> PickExercises(
                    onAdd = {
                        if (stack.getOrNull(stack.lastIndex - 1) == Route.WORKOUT) workouts.session.add(it) else picked = it
                        pop()
                    },
                )
                route.startsWith(Route.BROWSE) -> PickExercises(onAdd = null, BodyPart.entries.firstOrNull { Route.BROWSE + it.name == route })
                route.startsWith(Route.PLATES) -> PlatesScreen(
                    records.settings, WeightUnit.entries.firstOrNull { Route.PLATES + it.name == route } ?: records.settings.unit, store::changeSettings, pop,
                )
                route.startsWith(Route.DOCUMENT) -> DocumentScreen(Document.valueOf(route.removePrefix(Route.DOCUMENT)), { push(Route.DOCUMENT + it.name) }, pop)
                route == Route.HEALTH_HELP -> DocumentScreen(Document.Help, { push(Route.DOCUMENT + it.name) }, pop, startAt = "건강 데이터")
                route.startsWith(Route.SETTINGS) -> SettingsPage(SettingsPage.valueOf(route.removePrefix(Route.SETTINGS)))
                route == Route.WEIGHTS -> WeightScreen(weights, records.settings.unit, today, readFrom(HealthItem.Weight), phoneHealth.askHistory, weigh, pop)
                route.startsWith(Route.CARDIO) -> CardioScreen(
                    watch, Activity.entries.firstOrNull { Route.CARDIO + it.name == route }, readFrom(HealthItem.Exercise), phoneHealth.askHistory, pop,
                )
                route == Route.MY_EXERCISES -> MyExercisesScreen(
                    records.customExercises, editor,
                    onNew = { newExercise(null, null, "") },
                    onExercise = openExercise,
                    onEdit = { push(Route.EDIT_EXERCISE + it) },
                    onBack = pop,
                )
                route == Route.NEW_EXERCISE -> {
                    val (part, equipment, name) = search
                    val start = newExerciseDraft(
                        ready.exercises.all, BodyPart.entries.firstOrNull { it.name == part }, Equipment.entries.firstOrNull { it.name == equipment }, name,
                    )
                    EditExercise(start, null)
                }
                route == Route.NEW_ROUTINE -> EditRoutine(remember { Routine(newId(), "", emptyList()) }, isNew = true)
                routine != null -> EditRoutine(routine, isNew = false)
                route.startsWith(Route.NEW_RECORD) -> {
                    val (whenever, id) = route.removePrefix(Route.NEW_RECORD).split(':', limit = 2)
                    val start = remember {
                        pastWorkout(
                            LocalDate.parse(whenever.substringBefore('@')), records.routines.firstOrNull { it.id == id }, records.workouts, ready.exercises, records.settings.unit, workouts.clock.millis(),
                            times = whenever.substringAfter('@', "").split('-').mapNotNull(String::toLongOrNull).zipWithNext().firstOrNull(),
                        )
                    }
                    EditRecord(start, isNew = true)
                }
                exercise != null && route.startsWith(Route.EDIT_EXERCISE) -> EditExercise(exercise.draft(), exercise.id)
                exercise != null -> ExerciseScreen(
                    exercise, ready, editor, today,
                    onEdit = { push(Route.EDIT_EXERCISE + exercise.id) },
                    onRecord = openRecord,
                    weights,
                    onWeigh = { weigh(today) },
                    onBack = pop,
                )
                starter != null -> StarterScreen(starter, ready.exercises, pop, openExercise) {
                    editor.addStarter(starter)
                    showTab(Tab.ROUTINES)
                }
                record != null && route.startsWith(Route.RECORD_ROUTINE) -> EditRoutine(remember { record.toRoutine() }, isNew = true, imported = true)
                record != null && route.startsWith(Route.EDIT_RECORD) -> EditRecord(record, isNew = false)
                record != null -> Record(record, fresh = route.startsWith(Route.SUMMARY))
                // 운동을 막 끝냈으면 요약으로 넘어가는 중. 그대로 남아 있으면 홈으로
                else -> LaunchedEffect(Unit) {
                    delay(300)
                    home()
                }
            }
        }

        CompositionLocalProvider(LocalSheets provides sheets) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(systemBars.only(sides))) {
                Box(Modifier.weight(1f)) {
                    Column(Modifier.fillMaxSize()) {
                        if (route != Route.WORKOUT) saveNotice()
                        holder.SaveableStateProvider(route ?: "tab$tab") {
                            when {
                                route != null -> Body(route)
                                tab == Tab.ROUTINES -> Routines()
                                tab == Tab.RECORDS -> Records()
                                tab == Tab.SETTINGS -> Settings()
                                else -> Home()
                            }
                        }
                    }
                    Message(messages, Modifier.align(Alignment.BottomCenter))
                }
                when {
                    route == Route.WORKOUT -> if (active != null) RestDock(workouts, active, openTimer, phone.openSmallWindow)
                    route == null || route.hasDock -> {
                        if (active != null && (route != null || tab != Tab.HOME)) ResumeWorkout(workouts, active)
                        MiniDock(workouts.timer, openTimer)
                    }
                }
                if (route == null) {
                    TabBar(tabs, tab, { if (it != tab) showTab(it) }, insets = navigationBar)
                } else {
                    Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(navigationBar.union(WindowInsets.ime)))
                }
            }
            WorkoutSheets(workouts, ready, phone, onPlateSettings = openPlates)
            BackupSheets(backups, ready, onSaveBackup, onOpenBackup)
            if (sheets.content != null) BackHandler(onBack = sheets::close)
            sheets.Content()
        }
    }
}

/** 진행 중인 운동과 휴식을 아래에 보여 주는 화면인지 */
private val String.hasDock get() = this == Route.MY_EXERCISES || this == Route.WEIGHTS || startsWith(Route.CARDIO) || startsWith(Route.SETTINGS) || startsWith(Route.EXERCISE) || startsWith(Route.SUMMARY) || startsWith(Route.RECORD)

/** 창을 연 뒤에 읽은 거리와 심박도 보이도록 그때그때의 값을 씀 */
@Composable
private fun OpenedWatchWorkouts(opened: List<WatchWorkout>, health: Health, store: RecordStore, clock: () -> Long, close: () -> Unit, onAdd: (WatchWorkout) -> Unit) {
    val connected by health.state.collectAsStateWithLifecycle()
    val now = opened.map { old -> connected.data.workouts.firstOrNull { it.id == old.id } ?: old }
    val lift = now.singleOrNull()?.takeIf { it.type == Activity.Lift }
    val missing = lift != null && remember(lift.id) { store.ready?.records?.let { records -> WatchActivity(connected.data, records, clock()).others.any { it.id == lift.id } } == true }
    WatchWorkoutSheet(now, close, onAdd = if (lift != null && missing) ({ onAdd(lift) }) else null)
}

/** 화면 아래의 짧은 안내. 시간이 지나면 사라짐 */
@Composable
private fun Message(messages: Messages, modifier: Modifier) {
    val message by messages.current.collectAsStateWithLifecycle()
    val now = message ?: return
    LaunchedEffect(now) {
        delay(now.shownMs)
        messages.dismiss(now)
    }
    Snackbar(
        now.text, modifier.padding(0.75.rem),
        icon = SetiveIcon.Trophy.takeIf { now.isBest },
        action = "되돌리기".takeIf { now.undo != null },
        onAction = messages::undo,
    )
}
