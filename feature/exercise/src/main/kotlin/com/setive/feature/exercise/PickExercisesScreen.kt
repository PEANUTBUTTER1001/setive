package com.setive.feature.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.getOrNull
import com.setive.core.designsystem.ActionBar
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.EmptyState
import com.setive.core.designsystem.FigureFrame
import com.setive.core.designsystem.FilterChips
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.PictureRow
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.SearchInput
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.border
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.matches
import com.setive.core.domain.workout.item
import kotlinx.coroutines.flow.drop

/** 종목을 찾는 화면. 고른 순서대로 추가하고, [onAdd]가 없으면 하나씩 살펴보기만 함 */
@Composable
fun PickExercisesScreen(
    exercises: List<Exercise>,
    onBack: () -> Unit,
    onAdd: ((List<String>) -> Unit)?,
    onExercise: (String) -> Unit,
    onNew: (BodyPart?, Equipment?, String) -> Unit,
    /** 처음에 골라 둘 부위 */
    startPart: BodyPart? = null,
    /** 여기서 새 종목 만들기로 가서 방금 만든 종목 */
    created: String? = null,
    onCreatedUsed: () -> Unit = {},
    /** 검색 버튼으로 열었으면 바로 입력하게 함 */
    toSearch: Boolean = false,
    onSearchShown: () -> Unit = {},
) {
    val search = remember { FocusRequester() }
    LaunchedEffect(toSearch) {
        if (!toSearch) return@LaunchedEffect
        search.requestFocus()
        onSearchShown()
    }
    var query by rememberSaveable { mutableStateOf("") }
    var part by rememberSaveable { mutableStateOf(startPart) }
    var equipment by rememberSaveable { mutableStateOf<Equipment?>(null) }
    var picked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val list = rememberLazyListState()
    val found = remember(exercises, query, part, equipment) {
        exercises.filter { (part == null || it.part == part || part in it.helpers) && (equipment == null || it.equipment == equipment) && it.matches(query) }
    }
    // 조건을 바꾸면 처음부터 보여 줌
    LaunchedEffect(Unit) { snapshotFlow { Triple(query, part, equipment) }.drop(1).collect { list.scrollToItem(0) } }
    LaunchedEffect(created) {
        if (created == null) return@LaunchedEffect
        onCreatedUsed()
        if (onAdd != null) onAdd(picked + created) else query = ""
    }
    val new = { onNew(part, equipment, query) }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (onAdd == null) "종목" else "종목 추가", onBack) { IconButton(SetiveIcon.Plus, "새 종목 만들기", new) }
        Column(Modifier.padding(horizontal = Gutter)) {
            SearchInput(query, { query = it }, "종목 이름, 영문, 줄임말", focus = search)
            FilterChips(listOf("전체 부위") + BodyPart.entries.map { it.label }, part?.let { it.ordinal + 1 } ?: 0, { part = BodyPart.entries.getOrNull(it - 1) })
            FilterChips(listOf("전체 기구") + Equipment.entries.map { it.label }, equipment?.let { it.ordinal + 1 } ?: 0, { equipment = Equipment.entries.getOrNull(it - 1) })
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, PaddingValues(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            if (found.isEmpty()) {
                item { NothingFound(query, new, onClear = { part = null; equipment = null }.takeIf { part != null || equipment != null }) }
            } else {
                item { Txt("${found.size}개", textStyle(0.875), Modifier.padding(top = 0.5.rem), color = LocalColors.current.ink2) }
                itemsIndexed(found, key = { _, it -> it.id }) { i, exercise ->
                    Column {
                        Line(edge = i == 0)
                        val open = { onExercise(exercise.id) }
                        if (onAdd == null) {
                            ExerciseRow(exercise, open) { Icon(SetiveIcon.Right, LocalColors.current.ink, Modifier.outdent()) }
                        } else {
                            val on = exercise.id in picked
                            PickRow(exercise, on, { picked = if (on) picked - exercise.id else picked + exercise.id }, open)
                        }
                        if (i == found.lastIndex) Line(edge = true)
                    }
                }
            }
        }
        if (onAdd != null) ActionBar {
            SetiveButton(if (picked.isEmpty()) "추가" else "${picked.size}개 추가", { onAdd(picked) }, Modifier.weight(1f), enabled = picked.isNotEmpty())
        }
    }
}

@Composable
private fun Line(edge: Boolean) {
    val colors = LocalColors.current
    Spacer(Modifier.fillMaxWidth().height(1.fixed).background(if (edge) colors.edge else colors.line))
}

@Composable
private fun ExerciseRow(exercise: Exercise, onClick: () -> Unit, selected: Boolean? = null, trailing: @Composable () -> Unit) {
    val note = listOfNotNull(
        exercise.part.label,
        exercise.helpers.takeIf { it.isNotEmpty() }?.joinToString { it.label },
        exercise.equipment.label,
        "내 종목".takeIf { exercise.custom },
    ).joinToString(" · ")
    PictureRow(exercise.name, note, onClick, picture = { FigureFrame { MotionFigure(exercise.figure()) } }, below = true, selected = selected, trailing = trailing)
}

@Composable
private fun PickRow(exercise: Exercise, on: Boolean, onPick: () -> Unit, onInfo: () -> Unit) {
    val colors = LocalColors.current
    ExerciseRow(
        exercise, onPick, on,
        trailing = {
            IconButton(SetiveIcon.Info, "${exercise.name} 자세히", onInfo)
            val shape = RoundedCornerShape(Radius.small.fixed)
            // 행을 이미 낭독하므로 체크 칸은 누르기만 받음
            Box(
                Modifier
                    .clearAndSetSemantics {}
                    .press(shape, onClick = onPick)
                    .size(1.75.rem)
                    .then(if (on) Modifier.background(colors.done, shape) else Modifier)
                    .border(2.border, if (on) colors.done else colors.control, shape),
                contentAlignment = Alignment.Center,
            ) { if (on) Icon(SetiveIcon.Check, colors.surface) }
        },
    )
}

@Composable
private fun NothingFound(query: String, onNew: () -> Unit, onClear: (() -> Unit)?) {
    EmptyState(if (query.isEmpty()) "조건에 맞는 종목이 없습니다" else "‘$query’ 종목이 없습니다", "직접 만들면 바로 기록할 수 있습니다.", "새 종목 만들기", onNew, icon = SetiveIcon.Plus) {
        if (onClear != null) SetiveButton("조건 지우기", onClear, Modifier.padding(top = 1.rem), ButtonKind.Text)
    }
}
