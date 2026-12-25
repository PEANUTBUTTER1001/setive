package com.setive.feature.workout

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.SetNumberButton
import com.setive.core.designsystem.SetValueInput
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.bleed
import com.setive.core.designsystem.border
import com.setive.core.designsystem.color
import com.setive.core.designsystem.fields
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.designsystem.unitLabel
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.workout.CheckResult
import com.setive.core.domain.workout.SetError
import com.setive.core.domain.workout.SetField
import com.setive.core.domain.workout.Slot
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.bySlot
import com.setive.core.domain.workout.changeText
import com.setive.core.domain.workout.errors
import com.setive.core.domain.workout.slots
import com.setive.core.domain.workout.text
import com.setive.core.domain.workout.trimmed

private val Between = 0.375.rem
private val CheckWidth = 3.25.rem

/** 넓은 화면에서 입력칸의 폭. 값이 하나인 종목은 두 칸을 합침 */
private fun fieldWidth(index: Int, count: Int): Dp = if (count == 1) 8.75.rem else if (index == 0) 4.5.rem else 3.875.rem

/** 폭이 [min]보다 좁으면 오른쪽 여백으로 넘침 */
private fun Modifier.atLeast(min: Dp) = layout { measurable, constraints ->
    val width = maxOf(min.roundToPx(), constraints.maxWidth)
    val item = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, item.height) { item.placeRelative(0, 0) }
}

private val WideMin = (3 + 4.5 + 4.5 + 3.875 + 3.25 + 0.375 * 4).rem

/** 세트 번호, 지난 기록, 값, 완료 버튼의 표 */
@Composable
internal fun SetTable(
    viewModel: WorkoutViewModel,
    item: WorkoutItem,
    exercise: Exercise,
    unit: WeightUnit,
    last: List<WorkoutSet>?,
    lastDay: String?,
    /** 지금 할 세트 */
    turn: String?,
) {
    val errors by viewModel.session.errors.collectAsState()
    val slots = item.sets.slots()
    val before = remember(last) { last?.bySlot().orEmpty() }
    var popped by remember { mutableStateOf<String?>(null) }
    val timer by viewModel.timer.timer.collectAsState()
    val timed = timer?.takeIf { it.timed }?.rest?.setId
    val focus = LocalFocusManager.current
    Column(Modifier.padding(top = 0.25.rem)) {
        Header(exercise.type, unit, lastDay ?: "지난 기록")
        item.sets.forEachIndexed { i, set ->
            key(set.id) {
                SetRow(
                    SetRowState(item.id, set, slots[i], exercise.type, unit, before[slots[i].key], set.id == turn, errors[set.id], popped == set.id, timed == set.id),
                    viewModel,
                    lastRow = i == item.sets.lastIndex,
                    onCheck = {
                        if (viewModel.check(item.id, set.id) in setOf(CheckResult.Done, CheckResult.AskRest)) {
                            popped = set.id
                            focus.clearFocus()
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun Header(type: RecordType, unit: WeightUnit, lastDay: String) {
    val colors = LocalColors.current
    val style = textStyle(0.8125, 600)
    val modifier = Modifier.clearAndSetSemantics { }.padding(vertical = 0.25.rem)
    if (LocalFit.current != Fit.Wide) return Box(modifier.padding(start = 3.rem)) { Txt(lastDay, style, color = colors.ink2) }
    Row(modifier.atLeast(WideMin), horizontalArrangement = Arrangement.spacedBy(Between), verticalAlignment = Alignment.CenterVertically) {
        Txt("세트", style, Modifier.width(3.rem), color = colors.ink2)
        Txt(lastDay, style, Modifier.weight(1f), color = colors.ink2)
        type.fields.forEachIndexed { i, field ->
            val label = when (field) {
                SetField.Weight -> (if (type == RecordType.AssistedWeight) "보조 " else if (type == RecordType.AddedWeight) "추가 " else "") + unit.label
                SetField.Reps -> "횟수"
                SetField.Seconds -> "초"
            }
            Txt(label, style, Modifier.width(fieldWidth(i, type.fields.size)), color = field.color, align = TextAlign.Center)
        }
        Txt("완료", style, Modifier.width(CheckWidth), color = colors.ink2, align = TextAlign.Center)
    }
}

private class SetRowState(
    val itemId: String,
    val set: WorkoutSet,
    val slot: Slot,
    val type: RecordType,
    val unit: WeightUnit,
    val before: WorkoutSet?,
    val now: Boolean,
    val error: SetError?,
    val popped: Boolean,
    /** 운동 시간을 재는 중. 값을 고칠 수 없음 */
    val timed: Boolean,
)

@Composable
private fun SetRow(state: SetRowState, viewModel: WorkoutViewModel, lastRow: Boolean, onCheck: () -> Unit) {
    val colors = LocalColors.current
    val fit = LocalFit.current
    val shape = RoundedCornerShape(Radius.medium.fixed)
    val box = if (state.now) {
        Modifier.padding(top = 0.125.rem, bottom = if (lastRow) 0.rem else 0.125.rem).bleed(0.5.rem).fillMaxWidth().background(colors.now, shape).padding(0.5.rem)
    } else {
        Modifier.fillMaxWidth().padding(vertical = 0.25.rem).heightIn(min = 3.rem)
    }
    val fields = state.type.fields
    val open = { viewModel.sheet.value = WorkoutSheet.SetMenu(state.itemId, state.set.id) }
    Column(if (fit == Fit.Wide) box.atLeast(WideMin) else box, verticalArrangement = Arrangement.spacedBy(Between, Alignment.CenterVertically)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Between), verticalAlignment = Alignment.CenterVertically) {
            SetNumberButton(
                state.slot, state.set.isMain,
                when {
                    state.now -> colors.cta
                    state.set.done -> colors.done
                    state.set.isMain -> colors.ink
                    else -> colors.ink2
                },
                if (fit == Fit.Tiny) 2.5.rem else 3.rem, "${state.slot.name} 메뉴", open,
            )
            Previous(state, Modifier.weight(1f))
            if (fit == Fit.Wide) {
                fields.forEachIndexed { i, field -> ValueField(state, field, viewModel, onCheck, Modifier.width(fieldWidth(i, fields.size))) }
            }
            CheckButton(state, onCheck)
        }
        when {
            fit == Fit.Wide -> Unit
            fit == Fit.Tiny || fields.size == 1 -> {
                fields.forEach { ValueField(state, it, viewModel, onCheck, Modifier.fillMaxWidth()) }
                // 값이 하나여도 두 줄 자리의 간격을 둠. 아래에 다른 줄이 오면 그 자리를 씀
                if (fit == Fit.Tiny && fields.size == 1 && !state.now && state.error == null) Spacer(Modifier)
            }
            // 번호와 완료 버튼의 폭이 달라 가운데가 조금 왼쪽으로 치우침
            else -> Row(horizontalArrangement = Arrangement.spacedBy(0.125.rem)) {
                ValueField(state, fields[0], viewModel, onCheck, Modifier.weight(1f).padding(end = 0.25.rem))
                ValueField(state, fields[1], viewModel, onCheck, Modifier.weight(1f))
            }
        }
        if (state.now && state.type.hasTime) {
            TimedSteps(state, viewModel)
        } else if (state.now) {
            Steps(state, viewModel, fields, if (fit == Fit.Wide && fields.size > 1) 4 else 2)
        }
        if (state.error != null) ErrorText(state.error.message)
    }
}

/** 지난 기록의 같은 세트와, 완료했으면 그때보다 달라진 만큼 */
@Composable
private fun Previous(state: SetRowState, modifier: Modifier) {
    val colors = LocalColors.current
    Column(modifier) {
        val style = textStyle(0.9375, lineHeight = 1.25, number = true)
        if (state.before == null) return@Column Txt("–", style, Modifier.semantics { contentDescription = "지난 기록 없음" }, color = colors.ink2)
        Txt(state.before.text(state.type, state.unit), style, color = colors.ink2)
        if (state.set.done) {
            val change = changeText(state.type, state.set, state.before, state.unit)
            if (change.isNotEmpty()) Txt(change, textStyle(0.8125, 700, 1.25, number = true), color = if (change.startsWith("▲")) colors.done else colors.ink2)
        }
    }
}

@Composable
private fun ValueField(state: SetRowState, field: SetField, viewModel: WorkoutViewModel, onCheck: () -> Unit, modifier: Modifier) {
    val fit = LocalFit.current
    val focus = LocalFocusManager.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(0.375.rem), verticalAlignment = Alignment.CenterVertically) {
        SetValueInput(
            state.set, field, state.type, state.unit, state.slot.name, { viewModel.session.type(state.itemId, state.set.id, field, it) },
            Modifier.weight(1f), state.error, highlighted = state.now, right = fit != Fit.Wide && !state.now,
            enabled = !state.timed,
            onDone = { if (state.now) onCheck() else focus.clearFocus() },
        )
        if (fit != Fit.Wide) Txt(field.unitLabel(state.unit), textStyle(0.875), Modifier.clearAndSetSemantics { }, maxLines = 1)
    }
}

/** 지금 할 세트만 채운 버튼. 끝난 세트는 초록 체크, 남은 세트는 빈 원 */
@Composable
private fun CheckButton(state: SetRowState, onCheck: () -> Unit) {
    val colors = LocalColors.current
    val done = state.set.done
    val scale = remember { Animatable(1f) }
    LaunchedEffect(done, state.popped) {
        if (done && state.popped) {
            scale.animateTo(1f, keyframes {
                durationMillis = 280
                1f at 0 using EaseOut
                1.16f at 112 using EaseOut
            })
        }
    }
    Box(
        Modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .size(CheckWidth, if (state.now) 3.25.rem else 3.rem)
            .press(RoundedCornerShape(Radius.medium.fixed), onClick = onCheck)
            .then(if (state.now) Modifier.background(colors.cta) else Modifier)
            .semantics {
                contentDescription = "${state.slot.name} ${if (done) "완료 취소" else "완료"}"
                stateDescription = if (done) "완료함" else if (state.now) "할 차례" else "대기"
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            done -> Icon(SetiveIcon.Check, colors.done, size = 1.625.rem, thickness = 3f)
            state.now -> Icon(SetiveIcon.Check, colors.onCta)
            else -> Icon(SetiveIcon.Circle, colors.control)
        }
    }
}

/** 값을 한 칸씩 바꾸는 버튼 */
@Composable
private fun Steps(state: SetRowState, viewModel: WorkoutViewModel, fields: List<SetField>, columns: Int) {
    val buttons = fields.flatMap { field -> listOf(field to false, field to true) }
    Column(verticalArrangement = Arrangement.spacedBy(Between)) {
        buttons.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Between)) {
                row.forEach { (field, up) -> StepButton(state, field, up, viewModel) }
            }
        }
    }
}

/** 시간을 바꾸는 버튼과 재기 시작하는 버튼 */
@Composable
private fun TimedSteps(state: SetRowState, viewModel: WorkoutViewModel) {
    val steps = @Composable { row: RowScope -> listOf(false, true).forEach { row.StepButton(state, SetField.Seconds, it, viewModel) } }
    if (LocalFit.current == Fit.Tiny) {
        Column(verticalArrangement = Arrangement.spacedBy(Between)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Between)) { steps(this) }
            TimeButton(state, viewModel, Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Between)) {
            steps(this)
            TimeButton(state, viewModel, Modifier.weight(1.75f))
        }
    }
}

@Composable
private fun TimeButton(state: SetRowState, viewModel: WorkoutViewModel, modifier: Modifier) {
    val colors = LocalColors.current
    val focus = LocalFocusManager.current
    val shape = RoundedCornerShape(Radius.medium.fixed)
    Row(
        modifier
            .press(shape) {
                focus.clearFocus()
                if (state.timed) viewModel.session.stopByButton() else viewModel.request(Start.Timed(state.itemId, state.set.id))
            }
            .background(colors.surface)
            .border(1.border, colors.cta, shape)
            .then(if (state.timed) Modifier else Modifier.semantics { contentDescription = "${state.slot.name} 시간 재기" })
            .heightIn(min = 3.rem)
            .padding(1.border)
            .padding(0.25.rem),
        horizontalArrangement = Arrangement.spacedBy(0.375.rem, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!state.timed) Icon(SetiveIcon.Play, colors.cta, size = 1.125.rem, filled = true)
        Txt(if (state.timed) "그만하기" else "시작", textStyle(1.0, 700, 1.2), color = colors.cta, align = TextAlign.Center)
    }
}

@Composable
private fun RowScope.StepButton(state: SetRowState, field: SetField, up: Boolean, viewModel: WorkoutViewModel) {
    val label = (if (up) "+" else "−") + when (field) {
        SetField.Weight -> trimmed(state.unit.step) + state.unit.label
        SetField.Reps -> "1회"
        SetField.Seconds -> "5초"
    }
    Box(
        Modifier
            .weight(1f)
            .alpha(if (state.timed) 0.4f else 1f)
            .press(RoundedCornerShape(Radius.medium.fixed), enabled = !state.timed) { viewModel.session.step(state.itemId, state.set.id, field, up) }
            .heightIn(min = 3.rem)
            .padding(0.25.rem),
        contentAlignment = Alignment.Center,
    ) { Txt(label, textStyle(1.0, 700, 1.1, number = true, tabular = false), color = field.color, align = TextAlign.Center) }
}
