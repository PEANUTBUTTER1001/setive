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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Screen
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Snackbar
import com.setive.core.designsystem.TabBar
import com.setive.core.designsystem.TabItem
import com.setive.core.designsystem.rem
import com.setive.core.domain.Messages
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.Starter
import com.setive.core.domain.workout.plus
import com.setive.feature.exercise.PickExercisesScreen
import com.setive.feature.history.SummaryScreen
import com.setive.feature.routine.StarterRows
import com.setive.feature.routine.StarterScreen
import com.setive.feature.workout.HomeScreen
import com.setive.feature.workout.LoadNotice
import com.setive.feature.workout.MiniDock
import com.setive.feature.workout.PhoneActions
import com.setive.feature.workout.RestDock
import com.setive.feature.workout.ResumeWorkout
import com.setive.feature.workout.SaveNotice
import com.setive.feature.workout.TimerScreen
import com.setive.feature.workout.WorkoutEvent
import com.setive.feature.workout.WorkoutScreen
import com.setive.feature.workout.WorkoutSheets
import com.setive.feature.workout.WorkoutViewModel
import kotlinx.coroutines.delay

/** 홈 위에 쌓이는 화면의 이름. 앱이 정리됐다가 돌아와도 보던 화면을 되살리도록 글자로 보관 */
private object Route {
    const val WORKOUT = "workout"
    const val TIMER = "timer"
    const val PICK = "pick"
    const val STARTER = "starter:"
    const val SUMMARY = "summary:"
}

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
    store: RecordStore,
    starters: List<Starter>,
    phone: PhoneActions,
    systemBars: WindowInsets = WindowInsets.safeDrawing,
    navigationBar: WindowInsets = WindowInsets.navigationBars,
    routes: List<String> = emptyList(),
) {
    val messages = workouts.messages
    val holder = rememberSaveableStateHolder()
    var stack by rememberSaveable { mutableStateOf(routes) }
    val route = stack.lastOrNull()
    val state by store.state.collectAsStateWithLifecycle()

    fun show(next: List<String>) {
        (stack - next.toSet()).forEach(holder::removeState)
        stack = next
    }

    val home = { show(emptyList()) }
    val pop = { show(stack.dropLast(1)) }
    val openTimer = { if (route != Route.TIMER) show(stack + Route.TIMER) }
    LaunchedEffect(Unit) {
        workouts.events.collect {
            when (it) {
                WorkoutEvent.OpenWorkout -> show(listOf(Route.WORKOUT))
                WorkoutEvent.OpenTimer -> if (stack.lastOrNull() != Route.TIMER) show(stack + Route.TIMER)
                WorkoutEvent.OpenHome -> home()
                is WorkoutEvent.Finished -> show(listOf(Route.SUMMARY + it.workoutId))
            }
        }
    }
    BackHandler(stack.isNotEmpty(), pop)

    Screen(Modifier.fillMaxSize()) {
        val ready = state as? RecordState.Ready ?: return@Screen
        val active = ready.records.active
        val saveNotice = @Composable { if (ready.saveFailed) SaveNotice(store, messages, Modifier.padding(horizontal = Gutter, vertical = 0.25.rem)) }
        val loadNotice = @Composable { problem: LoadProblem -> LoadNotice(problem, store, messages) }
        val sides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        Column(Modifier.fillMaxSize().windowInsetsPadding(systemBars.only(sides))) {
            Box(Modifier.weight(1f)) {
                Column(Modifier.fillMaxSize()) {
                    if (route != Route.WORKOUT) saveNotice()
                    holder.SaveableStateProvider(route ?: "home") {
                        when {
                            route == null -> HomeScreen(
                                workouts, ready, openTimer,
                                starters = { StarterRows(starters, ready.exercises) { show(stack + (Route.STARTER + it.id)) } },
                                loadNotice = loadNotice,
                            )
                            route == Route.TIMER -> TimerScreen(workouts, phone, pop)
                            route == Route.PICK && active != null -> PickExercisesScreen(
                                ready.exercises.visible, pop,
                                onAdd = {
                                    workouts.session.add(it)
                                    pop()
                                },
                                onExercise = messages::notReady,
                                onNew = messages::notReady,
                            )
                            route == Route.WORKOUT && active != null -> WorkoutScreen(
                                workouts, ready, active, phone, pop,
                                onPickExercises = { show(stack + Route.PICK) },
                                saveNotice = saveNotice,
                                loadNotice = loadNotice,
                            )
                            route.startsWith(Route.STARTER) -> starters.firstOrNull { Route.STARTER + it.id == route }?.let { starter ->
                                StarterScreen(starter, ready.exercises, pop, messages::notReady) {
                                    addStarter(starter, store, workouts, messages)
                                    home()
                                }
                            }
                            route.startsWith(Route.SUMMARY) -> ready.records.workouts.firstOrNull { Route.SUMMARY + it.id == route }?.let {
                                SummaryScreen(it, ready.records.workouts, ready.exercises, workouts.settings.value.unit, home, messages::notReady)
                            } ?: LaunchedEffect(Unit) { home() }
                            // 운동을 막 끝냈으면 요약으로 넘어가는 중. 그대로 남아 있으면 홈으로
                            else -> LaunchedEffect(Unit) {
                                delay(300)
                                home()
                            }
                        }
                    }
                }
                Message(messages, Modifier.align(Alignment.BottomCenter))
            }
            when {
                route == Route.WORKOUT -> if (active != null) RestDock(workouts, active, openTimer, phone.openSmallWindow)
                route == null || route.startsWith(Route.SUMMARY) -> {
                    if (active != null && route != null) ResumeWorkout(workouts, active)
                    MiniDock(workouts.timer, openTimer)
                }
            }
            if (route == null) {
                TabBar(tabs, 0, { if (it != 0) messages.notReady() }, insets = navigationBar)
            } else {
                Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(navigationBar.union(WindowInsets.ime)))
            }
        }
        WorkoutSheets(workouts, ready, phone)
    }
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

private fun addStarter(starter: Starter, store: RecordStore, workouts: WorkoutViewModel, messages: Messages) {
    val ready = store.state.value as? RecordState.Ready ?: return
    val all = ready.records.routines.plus(starter, ready.exercises, workouts.settings.value.unit)
    val added = all.take(all.size - ready.records.routines.size)
    store.change { it.copy(routines = added + it.routines) }
    messages.show(if (added.size > 1) "루틴 ${added.size}개를 추가했습니다" else "루틴을 추가했습니다") {
        store.change { records -> records.copy(routines = records.routines - added.toSet()) }
    }
}
