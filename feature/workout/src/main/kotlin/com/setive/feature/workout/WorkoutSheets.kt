package com.setive.feature.workout

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.ConfirmSheet
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.MenuItem
import com.setive.core.designsystem.RestTimeSheet
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SetKindPicker
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.SheetChoice
import com.setive.core.designsystem.Switch
import com.setive.core.designsystem.TextInput
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.anyDone
import com.setive.core.domain.workout.doneCount
import com.setive.core.domain.workout.item
import com.setive.core.domain.workout.lateFinishText
import com.setive.core.domain.workout.slots

/** 열려 있는 아래 창 하나. 화면을 옮겨도 이어지도록 앱의 맨 위에 둠 */
@Composable
fun WorkoutSheets(viewModel: WorkoutViewModel, state: RecordState.Ready, phone: PhoneActions, onPlateSettings: () -> Unit = {}) {
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val now = sheet ?: return
    val close = { viewModel.sheet.value = null }
    val session = viewModel.session
    val workout = state.records.active
    BackHandler(onBack = close)
    // 메뉴에서 다른 창으로 이어질 때 앞 창에서 쓰던 값이 남지 않게 함
    key(now::class) {
        when (now) {
            WorkoutSheet.AskNotification -> ConfirmSheet(
                "휴식 시간을 알림으로 표시하시겠습니까?", "다른 앱에서도 남은 시간을 보고 조작할 수 있습니다.", close,
                SheetChoice("알림 켜기") { viewModel.answerNotification(true, phone) },
                SheetChoice("나중에", ButtonKind.Text) { viewModel.answerNotification(false, phone) },
            )

            is WorkoutSheet.Busy -> if (workout != null) {
                val late = now.lateAt
                val replace = when {
                    late != null -> listOf(
                        SheetChoice("마지막 세트 시각으로 저장하고 새로 시작", ButtonKind.Text) { viewModel.replaceWith(now.start, late) },
                        SheetChoice("지금 시각으로 저장하고 새로 시작", ButtonKind.Text) { viewModel.replaceWith(now.start) },
                    )
                    workout.anyDone -> listOf(SheetChoice("완료한 세트 저장하고 새로 시작", ButtonKind.Text) { viewModel.replaceWith(now.start) })
                    else -> listOf(SheetChoice("삭제하고 새로 시작", ButtonKind.DangerText) { viewModel.replaceWith(now.start) })
                }
                ConfirmSheet(
                    "진행 중인 운동이 있습니다",
                    "${workout.name} · 완료 ${workout.doneCount}세트" + late?.let { "\n" + lateFinishText(it, viewModel.clock.millis()) }.orEmpty(), close,
                    SheetChoice("이어서 하기", act = viewModel::resume),
                    *replace.toTypedArray(),
                    SheetChoice("취소", ButtonKind.Text, close),
                )
            }

            is WorkoutSheet.NewTimer -> ConfirmSheet(
                "새 타이머를 시작하시겠습니까?", if (now.timed) "지금 재고 있는 세트는 기록되지 않습니다." else "진행 중인 세트 휴식을 끝냅니다.", close,
                SheetChoice("새 타이머 시작") { viewModel.startNewTimer(now.sec) },
                SheetChoice(if (now.timed) "계속 재기" else "지금 휴식 유지", ButtonKind.Text, close),
            )

            is WorkoutSheet.StartTimed -> ConfirmSheet(
                "운동 시간을 재시겠습니까?", if (now.timed) "지금 재고 있는 세트는 기록되지 않습니다." else "진행 중인 휴식 타이머를 끝냅니다.", close,
                SheetChoice("시간 재기") { viewModel.replaceTimer(now.start) },
                SheetChoice("지금 타이머 유지", ButtonKind.Text, close),
            )

            is WorkoutSheet.StartRest -> ConfirmSheet(
                "세트 휴식을 시작하시겠습니까?", "세트는 저장했습니다.\n진행 중인 휴식 타이머를 끝냅니다.", close,
                SheetChoice("세트 휴식 시작") {
                    close()
                    session.startRest(now.itemId, now.setId)
                },
                SheetChoice("지금 타이머 유지", ButtonKind.Text, close),
            )

            WorkoutSheet.FinishEmpty -> ConfirmSheet(
                "저장하지 않고 끝내시겠습니까?", "완료한 세트가 없습니다.", close,
                SheetChoice("저장하지 않고 끝내기", ButtonKind.Danger) { viewModel.discard(undo = false) },
                SheetChoice("계속 운동하기", ButtonKind.Text, close),
            )

            WorkoutSheet.Discard -> ConfirmSheet(
                "이 운동을 삭제하시겠습니까?", "완료한 세트도 저장되지 않습니다.", close,
                SheetChoice("삭제", ButtonKind.Danger) { viewModel.discard(undo = true) },
                SheetChoice("계속 운동하기", ButtonKind.Text, close),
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
                    "${state.exercises[item.exerciseId].name} 휴식", item.restSec, close,
                    "기본값 쓰기 (${durationText(viewModel.session.restSec(item.copy(restSec = null)))})",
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

            is WorkoutSheet.Plates -> PlateSheet(viewModel, state, now, close, onPlateSettings)
            is WorkoutSheet.Finish -> FinishSheet(viewModel, now, close)
        }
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
    BottomSheet("${state.exercises[item.exerciseId].name} ${item.sets.slots()[index].name}", close) {
        SetKindPicker(item.sets, set.id) {
            close()
            session.setKind(item.id, set.id, it)
        }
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

@Composable
private fun FinishSheet(viewModel: WorkoutViewModel, sheet: WorkoutSheet.Finish, close: () -> Unit) {
    val colors = LocalColors.current
    val late = sheet.lateAt
    val body = late?.let { lateFinishText(it, viewModel.clock.millis()) + "\n" }.orEmpty() + "완료한 ${if (sheet.done > 0) "${sheet.done}세트를" else "워밍업을"} 저장합니다." + when {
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
            if (late == null) {
                SetiveButton("운동 끝내기", { viewModel.finish(sheet.chosen) }, Modifier.fillMaxWidth())
            } else {
                SetiveButton("마지막 세트 시각으로 끝내기", { viewModel.finish(sheet.chosen, late) }, Modifier.fillMaxWidth())
                SetiveButton("지금 시각으로 끝내기", { viewModel.finish(sheet.chosen) }, Modifier.fillMaxWidth(), ButtonKind.Text)
            }
            SetiveButton("계속하기", close, Modifier.fillMaxWidth(), ButtonKind.Text)
        }
    }
}
