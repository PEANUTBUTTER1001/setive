package com.setive.feature.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.setive.core.designsystem.ActionBar
import com.setive.core.designsystem.AddButton
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.ConfirmSheet
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.FieldLabel
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LeaveSheet
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.MenuItem
import com.setive.core.designsystem.OptionRow
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SetEditRow
import com.setive.core.designsystem.SetKindSheet
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.SheetChoice
import com.setive.core.designsystem.TextInput
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.RecordFormat
import com.setive.core.domain.health.WatchActivity
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.SetError
import com.setive.core.domain.workout.SetField
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.blankSet
import com.setive.core.domain.workout.change
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.errors
import com.setive.core.domain.workout.pastItem
import com.setive.core.domain.workout.plusNext
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.slots
import com.setive.core.domain.workout.totals
import com.setive.core.domain.workout.typed
import com.setive.core.domain.workout.without
import java.time.LocalDate
import kotlinx.coroutines.launch

/** 끝낸 운동의 날짜, 시간, 세트, 종류, 종목, 메모를 고치거나 지난 운동을 새로 적는 화면. 타이머는 실행하지 않음 */
@Composable
fun RecordEditScreen(
    /** 처음 보여 줄 내용 */
    start: Workout,
    /** 아직 저장하지 않은 지난 운동 */
    isNew: Boolean,
    state: RecordState.Ready,
    editor: RecordEditor,
    format: RecordFormat,
    clock: () -> Long,
    /** 종목 고르기에서 방금 고른 종목 */
    picked: List<String>,
    onPickedUsed: () -> Unit,
    onPickExercises: () -> Unit,
    onUnsaved: (Boolean) -> Unit,
    onDeleted: () -> Unit,
    watch: WatchActivity,
    /** 워치에서 잰 시간을 세트에 넣은 뒤 */
    onFilled: (String) -> Unit,
    /** 새로 저장했거나 옮긴 날 */
    onMoved: (LocalDate) -> Unit,
    /** 저장했거나 고치지 않고 나감 */
    onBack: () -> Unit,
) {
    val colors = LocalColors.current
    val sheets = LocalSheets.current
    val scope = rememberCoroutineScope()
    val records = state.records
    val unit = records.settings.unit
    val saver = remember(format) { Saver<Workout, String>({ format.writeWorkout(it) }, format::readWorkout) }
    val original by rememberSaveable(stateSaver = saver) { mutableStateOf(start) }
    var draft by rememberSaveable(stateSaver = saver) { mutableStateOf(start) }
    var errors by remember { mutableStateOf(emptyMap<String, SetError>()) }
    // 저장을 누를 때마다 달라져, 같은 오류여도 커서가 다시 옮겨 감
    var attempt by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var empty by rememberSaveable { mutableStateOf(false) }

    /** 지난 기록에 남는 세트는 모두 완료한 세트 */
    fun editSets(itemId: String, change: (List<WorkoutSet>) -> List<WorkoutSet>) {
        val items = draft.items.map { if (it.id == itemId) it.copy(sets = change(it.sets).map { set -> set.copy(done = true) }) else it }
        draft = draft.copy(items = items.filter { it.sets.isNotEmpty() })
    }

    LaunchedEffect(picked) {
        if (picked.isEmpty()) return@LaunchedEffect
        // 새로 적는 운동은 그보다 먼저 한 기록에서, 고치는 기록은 가장 최근 기록에서 값을 가져옴
        val before = if (isNew) draft.startAt else Long.MAX_VALUE
        draft = draft.copy(items = draft.items + picked.map { pastItem(it, before, records.workouts, state.exercises, unit) })
        onPickedUsed()
    }
    val unsaved = if (isNew) draft.items.isNotEmpty() || draft.note.isNotEmpty() else draft != original
    LaunchedEffect(unsaved) { onUnsaved(unsaved) }
    BackHandler(unsaved) { sheets.show { close -> LeaveSheet(close, onBack) } }

    val save: () -> Unit = {
        errors = draft.errors(state.exercises)
        attempt++
        if (errors.isEmpty()) {
            if (draft.items.isEmpty() && isNew) {
                empty = true
            } else if (draft.items.isEmpty()) {
                sheets.show { close -> RecordDeleteSheet(original, state, editor, close, onDeleted, watch.during(original)) }
            } else if (!saving) {
                saving = true
                scope.launch {
                    val saved = editor.saveWorkout(draft)
                    saving = false
                    if (saved) {
                        if (isNew || draft.startAt != original.startAt) onMoved(dayOf(draft.startAt))
                        onBack()
                    }
                }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (isNew) "운동 추가" else "기록 수정", { if (unsaved) sheets.show { close -> LeaveSheet(close, onBack) } else onBack() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            OptionRow(
                dateText(dayOf(draft.startAt)), note = timesText(draft), framed = true,
                leading = { Icon(SetiveIcon.Calendar, colors.ink) },
                onClick = { sheets.show { close -> WorkoutTimeSheet(draft, clock, close) { startAt, endAt -> draft = draft.copy(startAt = startAt, endAt = endAt) } } },
            )
            RecordNumbers(draft, state.exercises, unit)
            FieldLabel("메모", Modifier.padding(top = 1.rem))
            TextInput(draft.note, { draft = draft.copy(note = it) }, "메모", Modifier.padding(bottom = 0.36.rem), minLines = 2, maxLength = NOTE_LENGTH)
            val firstBad = draft.items.flatMap { it.sets }.firstOrNull { it.id in errors }?.id
            if (draft.items.isNotEmpty()) Rows(draft.items, Modifier.padding(top = 0.5.rem)) { item ->
                key(item.id) {
                    val exercise = state.exercises[item.exerciseId]
                    val slots = item.sets.slots()
                    Column(Modifier.padding(vertical = 1.rem)) {
                        Txt(exercise.name, textStyle(1.0625, 700, 1.3), Modifier.padding(bottom = 0.5.rem).semantics { heading() })
                        item.sets.forEachIndexed { i, set ->
                            key(set.id) {
                                SetEditRow(
                                    set, slots[i], exercise.type, unit,
                                    onChange = { field, text ->
                                        errors = errors - set.id
                                        editSets(item.id) { sets -> sets.map { if (it.id == set.id) it.typed(field, text, unit) else it } }
                                    },
                                    onKind = { sheets.show { close -> SetKindSheet(exercise.name, item.sets, set.id, close) { changed -> editSets(item.id) { changed } } } },
                                    onRemove = { editSets(item.id) { it.without(set.id) } },
                                    removeIcon = SetiveIcon.Delete,
                                    removeLabel = "삭제",
                                    error = errors[set.id],
                                    focusError = attempt.takeIf { set.id == firstBad },
                                )
                            }
                        }
                        val watched = watch.fillSeconds(draft, item, exercise)
                        WrapRow(gap = 0.rem) {
                            if (watched != null) {
                                val length = durationText(watched)
                                AddButton("워치 기록 $length 넣기", {
                                    errors = errors - item.sets.first().id
                                    editSets(item.id) { sets -> sets.map { it.typed(SetField.Seconds, "$watched", unit) } }
                                    onFilled("$length 넣음")
                                }, icon = SetiveIcon.Timer)
                            }
                            AddButton("세트", { editSets(item.id) { it.plusNext(blankSet(exercise, unit)) } })
                        }
                        FieldLabel("${exercise.name} 메모", Modifier.padding(top = 0.25.rem))
                        TextInput(
                            item.note, { text -> draft = draft.copy(items = draft.items.map { if (it.id == item.id) it.copy(note = text) else it }) },
                            "${exercise.name} 메모", Modifier.padding(bottom = 0.4.rem), maxLength = NOTE_LENGTH,
                        )
                    }
                }
            }
            if (draft.items.isEmpty()) {
                Txt("종목을 추가하고 세트를 기록합니다.", textStyle(), Modifier.padding(top = 1.rem), color = colors.ink2)
                if (empty) ErrorText("종목이 하나 이상 필요합니다", Modifier.padding(top = 0.375.rem))
            }
            AddButton("종목 추가", onPickExercises)
        }
        ActionBar {
            // 버튼의 안쪽 여백을 뺀 나머지를 똑같이 나눔
            WrapRow(Modifier.fillMaxWidth(), gap = 0.5.rem) {
                SetiveButton("취소", { if (unsaved) sheets.show { close -> if (isNew) LeaveSheet(close, onBack) else RecordDiscardSheet(close, onBack) } else onBack() }, Modifier.grow(basis = 1.25.rem), ButtonKind.Text)
                SetiveButton("저장", save, Modifier.grow(basis = 2.25.rem))
            }
        }
    }
}

private const val NOTE_LENGTH = 300

/** 고치던 내용을 버릴지 되묻는 창 */
@Composable
fun RecordDiscardSheet(close: () -> Unit, onDiscard: () -> Unit) = ConfirmSheet(
    "수정한 내용을 버리시겠습니까?", null, close,
    SheetChoice("버리기", ButtonKind.Danger) {
        close()
        onDiscard()
    },
    SheetChoice("계속 수정", ButtonKind.Text, close),
)

/** 기록을 지울지 되묻는 창. 지운 뒤에도 잠시 되돌릴 수 있음. 같은 때에 워치로 잰 운동([watched])은 빠뜨린 운동으로 알리지 않음 */
@Composable
fun RecordDeleteSheet(workout: Workout, state: RecordState.Ready, editor: RecordEditor, close: () -> Unit, onDeleted: () -> Unit, watched: List<WatchWorkout> = emptyList()) = ConfirmSheet(
    "이 기록을 삭제하시겠습니까?",
    "${dateText(dayOf(workout.startAt))} ${workout.name} · ${workout.totals(state.exercises, state.records.settings.unit).sets}세트", close,
    SheetChoice("삭제", ButtonKind.Danger) {
        close()
        editor.deleteWorkout(workout.id, watched.map { it.startAt }.toSet())
        onDeleted()
    },
    SheetChoice("취소", ButtonKind.Text, close),
)

/** 끝낸 운동 하나로 할 수 있는 일 */
@Composable
fun RecordMenuSheet(workout: Workout, close: () -> Unit, onRepeat: () -> Unit, onSaveRoutine: () -> Unit, onDelete: () -> Unit) = BottomSheet(workout.name, close) {
    listOf(
        Triple(SetiveIcon.Play, "이 운동 다시 하기", onRepeat),
        Triple(SetiveIcon.List, "루틴으로 저장", onSaveRoutine),
        Triple(SetiveIcon.Delete, "기록 삭제", onDelete),
    ).forEach { (icon, label, act) ->
        MenuItem(icon, label, {
            close()
            act()
        }, danger = icon == SetiveIcon.Delete)
    }
}
