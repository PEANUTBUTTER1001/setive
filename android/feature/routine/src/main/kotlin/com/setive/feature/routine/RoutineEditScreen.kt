package com.setive.feature.routine

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.setive.core.designsystem.ActionBar
import com.setive.core.designsystem.AddButton
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.FieldLabel
import com.setive.core.designsystem.FigureFrame
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LeaveSheet
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.RestTimeSheet
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.SetEditRow
import com.setive.core.designsystem.SetKindSheet
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.TextInput
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.Messages
import com.setive.core.domain.RecordFormat
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.RoutineItem
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.blankSet
import com.setive.core.domain.workout.change
import com.setive.core.domain.workout.lastTime
import com.setive.core.domain.workout.newId
import com.setive.core.domain.workout.plusNext
import com.setive.core.domain.workout.prefill
import com.setive.core.domain.workout.problem
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.slots
import com.setive.core.domain.workout.typed
import com.setive.core.domain.workout.without
import kotlinx.coroutines.launch

/** 루틴을 만들거나 고치는 화면. 저장을 눌러야 바뀌고, 앱이 정리됐다가 돌아와도 적던 내용이 남음 */
@Composable
fun RoutineEditScreen(
    /** 처음 보여 줄 내용 */
    start: Routine,
    isNew: Boolean,
    /** 운동 기록에서 가져온 내용. 고치지 않았어도 나갈 때 되물음 */
    imported: Boolean,
    state: RecordState.Ready,
    editor: RecordEditor,
    format: RecordFormat,
    messages: Messages,
    /** 종목 고르기에서 방금 고른 종목 */
    picked: List<String>,
    onPickedUsed: () -> Unit,
    onPickExercises: () -> Unit,
    onUnsaved: (Boolean) -> Unit,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalColors.current
    val sheets = LocalSheets.current
    val scope = rememberCoroutineScope()
    val records = state.records
    val unit = records.settings.unit
    val saver = remember(format) { Saver<Routine, String>({ format.writeRoutine(it) }, format::readRoutine) }
    val original by rememberSaveable(stateSaver = saver) { mutableStateOf(start) }
    var draft by rememberSaveable(stateSaver = saver) { mutableStateOf(start) }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val name = remember { FocusRequester() }

    fun edit(change: (Routine) -> Routine) {
        messages.dropUndo()
        draft = change(draft)
    }

    fun editItem(id: String, change: (RoutineItem) -> RoutineItem) = edit { it.copy(items = it.items.map { item -> if (item.id == id) change(item) else item }) }
    fun move(id: String, by: Int) = edit {
        val from = it.items.indexOfFirst { item -> item.id == id }
        it.copy(items = it.items.toMutableList().apply { add(from + by, removeAt(from)) })
    }

    LaunchedEffect(picked) {
        if (picked.isEmpty()) return@LaunchedEffect
        edit {
            it.copy(items = it.items + picked.map { id -> RoutineItem(newId(), id, prefill(newId(), state.exercises[id], lastTime(id, records.workouts), unit).sets) })
        }
        onPickedUsed()
    }
    val unsaved = imported || draft != original
    LaunchedEffect(unsaved) { onUnsaved(unsaved) }
    val back = { if (unsaved) sheets.show { close -> LeaveSheet(close, onBack) } else onBack() }
    BackHandler(unsaved, back)
    // 되돌리기는 이 화면의 초안에만 듣음
    DisposableEffect(Unit) { onDispose(messages::dropUndo) }

    val save: () -> Unit = {
        problem = draft.copy(name = draft.name.trim()).problem()
        if (problem != null) {
            if (draft.name.isBlank()) name.requestFocus()
        } else if (!saving) {
            saving = true
            scope.launch {
                val saved = editor.saveRoutine(draft, original)
                saving = false
                if (saved) onSaved()
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (isNew) "새 루틴" else "루틴 편집", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            FieldLabel("루틴 이름", Modifier.padding(top = 0.25.rem))
            TextInput(
                draft.name, { text -> edit { it.copy(name = text) } }, "루틴 이름", Modifier.focusRequester(name),
                placeholder = "예: 가슴·삼두", errorText = problem, maxLength = 40, imeAction = ImeAction.Done,
            )
            problem?.let { ErrorText(it, Modifier.padding(top = 0.375.rem)) }
            SectionTitle("종목 ${draft.items.size.takeIf { it > 0 } ?: ""}".trim())
            if (draft.items.isEmpty()) {
                Txt("종목을 추가하고 목표 세트를 정합니다.", textStyle(), color = colors.ink2)
            } else {
                Rows(draft.items) { item ->
                    key(item.id) {
                        val exercise = state.exercises[item.exerciseId]
                        val index = draft.items.indexOf(item)
                        EditItem(
                            item, exercise, unit, defaultRest = records.defaultRest(exercise.id),
                            onUp = { move(item.id, -1) }.takeIf { index > 0 },
                            onDown = { move(item.id, 1) }.takeIf { index < draft.items.lastIndex },
                            onRemove = {
                                val before = draft.items
                                edit { it.copy(items = it.items - item) }
                                messages.show("종목을 뺐습니다") { draft = draft.copy(items = before) }
                            },
                            onSets = { change -> editItem(item.id) { it.copy(sets = change(it.sets)) } },
                            onRest = {
                                sheets.show { close ->
                                    RestTimeSheet("${exercise.name} 휴식", item.restSec, close, "기본값 쓰기 (${durationText(records.defaultRest(exercise.id))})") { sec ->
                                        close()
                                        editItem(item.id) { it.copy(restSec = sec) }
                                    }
                                }
                            },
                        )
                    }
                }
            }
            AddButton("종목 추가", onPickExercises)
        }
        ActionBar { SetiveButton("저장", save, Modifier.weight(1f)) }
    }
}

/** 자리가 모자라도 간격을 줄이지 않고 바깥 여백으로 내보냄. spacedBy는 끝 버튼을 앞 버튼 쪽으로 당김 */
private class Spaced(override val spacing: Dp) : Arrangement.Horizontal {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray) {
        var at = 0
        sizes.forEachIndexed { i, size ->
            outPositions[i] = at
            at += size + spacing.roundToPx()
        }
    }
}

@Composable
private fun EditItem(
    item: RoutineItem,
    exercise: Exercise,
    unit: WeightUnit,
    defaultRest: Int,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    onRemove: () -> Unit,
    onSets: ((List<WorkoutSet>) -> List<WorkoutSet>) -> Unit,
    onRest: () -> Unit,
) {
    val sheets = LocalSheets.current
    Column(Modifier.fillMaxWidth().padding(vertical = 0.625.rem)) {
        val name = @Composable { modifier: Modifier -> Txt(exercise.name, textStyle(1.0, 700, 1.3), modifier) }
        val picture = @Composable { FigureFrame { MotionFigure(exercise.figure()) } }
        val buttons = @Composable {
            IconButton(SetiveIcon.Up, "${exercise.name} 위로", { onUp?.invoke() }, enabled = onUp != null)
            IconButton(SetiveIcon.Down, "${exercise.name} 아래로", { onDown?.invoke() }, enabled = onDown != null)
            IconButton(SetiveIcon.Delete, "${exercise.name} 빼기", onRemove, Modifier.outdent(0.6875.rem))
        }
        if (LocalFit.current == Fit.Tiny) {
            WrapRow(Modifier.fillMaxWidth(), gap = 0.5.rem, lineGap = 0.25.rem) {
                name(Modifier.grow(fraction = 1f))
                picture()
                buttons()
            }
        } else {
            Row(horizontalArrangement = Spaced(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
                picture()
                name(Modifier.weight(1f))
                buttons()
            }
        }
        val slots = item.sets.slots()
        item.sets.forEachIndexed { i, set ->
            key(set.id) {
                SetEditRow(
                    set, slots[i], exercise.type, unit,
                    onChange = { field, text -> onSets { sets -> sets.map { if (it.id == set.id) it.typed(field, text, unit) else it } } },
                    onKind = { sheets.show { close -> SetKindSheet(exercise.name, item.sets, set.id, close) { changed -> onSets { changed } } } },
                    onRemove = { onSets { it.without(set.id) } },
                    removeIcon = SetiveIcon.Close,
                    removeLabel = "빼기",
                    canRemove = item.sets.size > 1,
                )
            }
        }
        WrapRow(Modifier.padding(top = 0.25.rem).outdent(end = 0.rem, start = 0.25.rem), gap = 0.25.rem) {
            SetiveButton(
                "세트", { onSets { it.plusNext(blankSet(exercise, unit)) } }, kind = ButtonKind.Text,
                icon = SetiveIcon.Plus, padding = PaddingValues(start = 0.25.rem, end = 0.625.rem, top = 0.5.rem, bottom = 0.5.rem),
            )
            SetiveButton("휴식 ${item.restSec?.let(::durationText) ?: "기본 ${durationText(defaultRest)}"}", onRest, kind = ButtonKind.Text, icon = SetiveIcon.Timer)
        }
    }
}
