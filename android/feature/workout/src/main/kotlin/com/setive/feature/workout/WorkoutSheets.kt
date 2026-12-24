package com.setive.feature.workout

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.FieldLabel
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.MenuItem
import com.setive.core.designsystem.NumberInput
import com.setive.core.designsystem.RestPresets
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.Switch
import com.setive.core.designsystem.TextInput
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.timer.parseDuration
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.anyDone
import com.setive.core.domain.workout.canBeDrop
import com.setive.core.domain.workout.doneCount
import com.setive.core.domain.workout.item
import com.setive.core.domain.workout.slots

/** 열려 있는 아래 창 하나. 화면을 옮겨도 이어지도록 앱의 맨 위에 둠 */
@Composable
fun WorkoutSheets(viewModel: WorkoutViewModel, state: RecordState.Ready, phone: PhoneActions) {
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val now = sheet ?: return
    val close = { viewModel.sheet.value = null }
    val session = viewModel.session
    val workout = state.records.active
    BackHandler(onBack = close)
    // 메뉴에서 다른 창으로 이어질 때 앞 창에서 쓰던 값이 남지 않게 함
    key(now::class) {
        when (now) {
            WorkoutSheet.AskNotification -> Confirm(
                "휴식 시간을 알림으로 표시하시겠습니까?", "다른 앱에서도 남은 시간을 보고 조작할 수 있습니다.", close,
                Choice("알림 켜기") { viewModel.answerNotification(true, phone) },
                Choice("나중에", ButtonKind.Text) { viewModel.answerNotification(false, phone) },
            )

            is WorkoutSheet.Busy -> if (workout != null) {
                Confirm(
                    "진행 중인 운동이 있습니다", "${workout.name} · 완료 ${workout.doneCount}세트", close,
                    Choice("이어서 하기", act = viewModel::resume),
                    if (workout.anyDone) {
                        Choice("완료한 세트 저장하고 새로 시작", ButtonKind.Text) { viewModel.replaceWith(now.start) }
                    } else {
                        Choice("삭제하고 새로 시작", ButtonKind.DangerText) { viewModel.replaceWith(now.start) }
                    },
                    Choice("취소", ButtonKind.Text, close),
                )
            }

            is WorkoutSheet.NewTimer -> Confirm(
                "새 타이머를 시작하시겠습니까?", "진행 중인 세트 휴식을 끝냅니다.", close,
                Choice("새 타이머 시작") { viewModel.startNewTimer(now.sec) },
                Choice("지금 휴식 유지", ButtonKind.Text, close),
            )

            is WorkoutSheet.StartRest -> Confirm(
                "세트 휴식을 시작하시겠습니까?", "세트는 저장했습니다.\n진행 중인 휴식 타이머를 끝냅니다.", close,
                Choice("세트 휴식 시작") {
                    close()
                    session.startRest(now.itemId, now.setId)
                },
                Choice("지금 타이머 유지", ButtonKind.Text, close),
            )

            WorkoutSheet.FinishEmpty -> Confirm(
                "저장하지 않고 끝내시겠습니까?", "완료한 세트가 없습니다.", close,
                Choice("저장하지 않고 끝내기", ButtonKind.Danger) { viewModel.discard(undo = false) },
                Choice("계속 운동하기", ButtonKind.Text, close),
            )

            WorkoutSheet.Discard -> Confirm(
                "이 운동을 삭제하시겠습니까?", "완료한 세트도 저장되지 않습니다.", close,
                Choice("삭제", ButtonKind.Danger) { viewModel.discard(undo = true) },
                Choice("계속 운동하기", ButtonKind.Text, close),
            )

            WorkoutSheet.WorkoutMenu -> if (workout != null) {
                BottomSheet(workout.name, close) {
                    MenuItem(SetiveIcon.Edit, if (workout.note.isEmpty()) "운동 메모 쓰기" else "운동 메모 고치기", { viewModel.sheet.value = WorkoutSheet.Note(null) })
                    MenuItem(SetiveIcon.Timer, "휴식 바로 시작", {
                        close()
                        viewModel.request(Start.Rest)
                    })
                    MenuItem(SetiveIcon.Delete, "저장하지 않고 끝내기", { viewModel.sheet.value = WorkoutSheet.Discard }, danger = true)
                }
            }

            is WorkoutSheet.ItemMenu -> ItemMenu(viewModel, state, now, close)
            is WorkoutSheet.SetMenu -> SetMenu(viewModel, state, now, close)
            is WorkoutSheet.RestTime -> workout?.item(now.itemId)?.let { item ->
                RestTimeSheet(
                    "${state.exercises[item.exerciseId].name} 휴식", item.restSec, viewModel.session.restSec(null), close,
                    onSave = {
                        session.setRest(now.itemId, it)
                        close()
                    },
                )
            }

            is WorkoutSheet.Note -> if (workout != null) {
                val item = workout.item(now.itemId)
                var note by rememberSaveable { mutableStateOf(item?.note ?: workout.note) }
                val title = if (item == null) "운동 메모" else "${state.exercises[item.exerciseId].name} 메모"
                BottomSheet(title, close) {
                    TextInput(note, { note = it }, "메모", Modifier.padding(bottom = 0.33.rem), minLines = 4, maxLength = 300)
                    SheetActions {
                        SetiveButton("저장", {
                            session.setNote(now.itemId, note.trim())
                            close()
                        }, Modifier.fillMaxWidth())
                    }
                }
            }

            is WorkoutSheet.Plates -> PlateSheet(viewModel, state, now, close)
            is WorkoutSheet.Finish -> FinishSheet(viewModel, now, close)
        }
    }
}

private class Choice(val label: String, val kind: ButtonKind = ButtonKind.Primary, val act: () -> Unit)

@Composable
private fun Confirm(title: String, body: String, onDismiss: () -> Unit, vararg choices: Choice) {
    BottomSheet(title, onDismiss, body = body) {
        SheetActions { choices.forEach { SetiveButton(it.label, it.act, Modifier.fillMaxWidth(), it.kind) } }
    }
}

@Composable
private fun ItemMenu(viewModel: WorkoutViewModel, state: RecordState.Ready, sheet: WorkoutSheet.ItemMenu, close: () -> Unit) {
    val workout = state.records.active ?: return
    val item = workout.item(sheet.itemId) ?: return
    val index = workout.items.indexOf(item)
    val session = viewModel.session
    @Composable
    fun act(icon: SetiveIcon, label: String, enabled: Boolean = true, danger: Boolean = false, block: () -> Unit) = MenuItem(icon, label, {
        close()
        block()
    }, enabled = enabled, danger = danger)
    BottomSheet(state.exercises[item.exerciseId].name, close) {
        act(SetiveIcon.Edit, if (item.note.isEmpty()) "메모 쓰기" else "메모 고치기") { viewModel.sheet.value = WorkoutSheet.Note(item.id) }
        act(SetiveIcon.Timer, "휴식 시간 바꾸기") { viewModel.sheet.value = WorkoutSheet.RestTime(item.id) }
        act(SetiveIcon.Plus, "워밍업 세트 추가") { session.addWarmup(item.id) }
        act(SetiveIcon.Up, "위로 옮기기", enabled = index > 0) { session.moveItem(item.id, -1) }
        act(SetiveIcon.Down, "아래로 옮기기", enabled = index < workout.items.lastIndex) { session.moveItem(item.id, 1) }
        act(SetiveIcon.Delete, "종목 빼기", danger = true) { session.removeItem(item.id) }
    }
}

@Composable
private fun SetMenu(viewModel: WorkoutViewModel, state: RecordState.Ready, sheet: WorkoutSheet.SetMenu, close: () -> Unit) {
    val item = state.records.active?.item(sheet.itemId) ?: return
    val index = item.sets.indexOfFirst { it.id == sheet.setId }
    val set = item.sets.getOrNull(index) ?: return
    val session = viewModel.session
    val canDrop = item.sets.canBeDrop(set.id)
    BottomSheet("${state.exercises[item.exerciseId].name} ${item.sets.slots()[index].name}", close) {
        Segments(
            SetKind.entries.map { Segment(it.label, enabled = it != SetKind.Drop || canDrop) }, set.kind.ordinal,
            {
                close()
                session.setKind(item.id, set.id, SetKind.entries[it])
            },
            "세트 종류", Modifier.padding(top = 0.125.rem), full = true,
        )
        if (!canDrop) Txt("드롭 세트는 본 세트 바로 뒤에 둘 수 있습니다.", textStyle(0.875), Modifier.padding(top = 0.5.rem), color = LocalColors.current.ink2)
        MenuItem(SetiveIcon.Copy, "같은 값으로 세트 추가", {
            close()
            session.copySet(item.id, set.id)
        })
        MenuItem(SetiveIcon.DropSet, "드롭 세트 추가", {
            close()
            session.addDrop(item.id, set.id)
        }, enabled = set.kind != SetKind.Warmup)
        MenuItem(SetiveIcon.Delete, "세트 삭제", {
            close()
            session.removeSet(item.id, set.id)
        }, danger = true)
    }
}

/** [current]가 없으면 기본값을 쓰는 중 */
@Composable
private fun RestTimeSheet(title: String, current: Int?, default: Int, close: () -> Unit, onSave: (Int?) -> Unit) {
    var min by rememberSaveable { mutableStateOf(current?.let { "${it / 60}" }.orEmpty()) }
    var sec by rememberSaveable { mutableStateOf(current?.let { "${it % 60}" }.orEmpty()) }
    var error by rememberSaveable { mutableStateOf(false) }
    val save = {
        val value = parseDuration(min, sec)
        error = value == null
        if (value != null) onSave(value)
    }
    BottomSheet(title, close) {
        RestPresets(
            {
                min = "${it / 60}"
                sec = "${it % 60}"
                error = false
            },
            Modifier.padding(top = 0.375.rem),
        )
        DurationFields(min, { min = it }, sec, { sec = it }, error, save)
        SheetActions {
            SetiveButton("저장", save, Modifier.fillMaxWidth())
            SetiveButton("기본값 쓰기 (${durationText(default)})", { onSave(null) }, Modifier.fillMaxWidth(), ButtonKind.Text)
        }
    }
}

/** 분과 초를 직접 쓰는 칸 */
@Composable
internal fun ColumnScope.DurationFields(min: String, onMin: (String) -> Unit, sec: String, onSec: (String) -> Unit, error: Boolean, onDone: () -> Unit) {
    FieldLabel("직접 입력", Modifier.padding(top = 1.rem))
    val fields = @Composable { input: Modifier ->
        NumberInput(min, onMin, "분", input, onDone)
        Txt("분", textStyle())
        NumberInput(sec, onSec, "초", input, onDone)
        Txt("초", textStyle())
    }
    if (LocalFit.current == Fit.Tiny) {
        WrapRow(Modifier.fillMaxWidth(), gap = 0.5.rem) { fields(Modifier) }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) { fields(Modifier.weight(1f, fill = false)) }
    }
    if (error) ErrorText("1초부터 60분까지 입력할 수 있습니다", Modifier.padding(top = 0.5.rem))
}

@Composable
private fun FinishSheet(viewModel: WorkoutViewModel, sheet: WorkoutSheet.Finish, close: () -> Unit) {
    val colors = LocalColors.current
    val body = "완료한 ${if (sheet.done > 0) "${sheet.done}세트를" else "워밍업을"} 저장합니다." + when {
        sheet.left > 0 -> "\n하지 않은 ${sheet.left}세트는 기록에 남지 않습니다."
        sheet.anyLeft -> "\n하지 않은 워밍업·드롭 세트는 기록에 남지 않습니다."
        else -> ""
    }
    BottomSheet("운동을 끝내시겠습니까?", close, body = body) {
        if (sheet.changes.isNotEmpty()) {
            Txt("다음 목표를 오늘 기록으로 바꾸시겠습니까?", textStyle(1.0, 700), Modifier.padding(top = 1.25.rem))
            Txt("켜지 않은 종목은 목표를 유지합니다.", textStyle(0.875), color = colors.ink2)
            Rows(sheet.changes, Modifier.padding(top = 0.5.rem)) { change ->
                val on = change.exerciseId in sheet.chosen
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 3.5.rem).padding(vertical = 0.5.rem),
                    horizontalArrangement = Arrangement.spacedBy(0.75.rem),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val note = textStyle(0.875, lineHeight = 1.35)
                    Column(Modifier.weight(1f)) {
                        Txt(change.name, textStyle(1.0, 700, 1.35))
                        Txt("목표 ${change.goal}", note, color = colors.ink2)
                        Txt("오늘 ${change.today}", note)
                    }
                    Switch(on, {
                        viewModel.sheet.value = sheet.copy(chosen = if (on) sheet.chosen - change.exerciseId else sheet.chosen + change.exerciseId)
                    }, "${change.name} 목표 바꾸기")
                }
            }
        }
        SheetActions {
            SetiveButton("운동 끝내기", { viewModel.finish(sheet.chosen) }, Modifier.fillMaxWidth())
            SetiveButton("계속하기", close, Modifier.fillMaxWidth(), ButtonKind.Text)
        }
    }
}
