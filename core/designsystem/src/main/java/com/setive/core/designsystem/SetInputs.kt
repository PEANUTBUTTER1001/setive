package com.setive.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.workout.SetError
import com.setive.core.domain.workout.SetField
import com.setive.core.domain.workout.Slot
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.bySlot
import com.setive.core.domain.workout.label
import com.setive.core.domain.workout.magnitude
import com.setive.core.domain.workout.parts
import com.setive.core.domain.workout.slots
import com.setive.core.domain.workout.weightInput

/** 기록 방식에 따라 적는 값 */
val RecordType.fields
    get() = listOfNotNull(
        SetField.Weight.takeIf { hasWeight },
        SetField.Reps.takeIf { hasReps },
        SetField.Seconds.takeIf { hasTime },
    )

val SetField.color: Color
    @Composable get() = when (this) {
        SetField.Weight -> LocalColors.current.weight
        SetField.Reps -> LocalColors.current.reps
        SetField.Seconds -> LocalColors.current.time
    }

fun SetField.unitLabel(unit: WeightUnit) = when (this) {
    SetField.Weight -> unit.label
    SetField.Reps -> "회"
    SetField.Seconds -> "초"
}

private fun SetField.label(type: RecordType, unit: WeightUnit) = when (this) {
    SetField.Weight -> (if (type == RecordType.AssistedWeight) "보조 중량 " else if (type == RecordType.AddedWeight) "추가 중량 " else "중량 ") + unit.label
    SetField.Reps -> "횟수"
    SetField.Seconds -> "시간 초"
}

/** 세트 번호. 눌러서 종류를 바꾸거나 메뉴를 엶 */
@Composable
fun SetNumberButton(slot: Slot, main: Boolean, color: Color, width: Dp, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .width(width)
            .press(RoundedCornerShape(Radius.small.fixed), onClick = onClick)
            .semantics { contentDescription = description }
            .heightIn(min = 3.rem),
        contentAlignment = Alignment.Center,
    ) {
        Txt(slot.short, textStyle(if (main) 1.0625 else 0.8125, 700, 1.0, number = main, tabular = false), color = color, maxLines = 1, dots = if (main) 4.fixed else 5.fixed)
    }
}

/** 세트의 값 하나를 고치는 칸. [error]가 이 칸의 것이면 커서를 옮겨 옴 */
@Composable
fun SetValueInput(
    set: WorkoutSet,
    field: SetField,
    type: RecordType,
    unit: WeightUnit,
    slotName: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: SetError? = null,
    /** 값이 바뀔 때마다 오류가 난 칸으로 커서를 옮김. 없으면 옮기지 않음 */
    focusError: Any? = error,
    /** 지금 할 세트 */
    highlighted: Boolean = false,
    /** 쓰지 않는 동안 글자를 오른쪽에 붙임 */
    right: Boolean = false,
    rightPadding: Dp = 0.rem,
    enabled: Boolean = true,
    onDone: () -> Unit,
) {
    val colors = LocalColors.current
    val requester = remember { FocusRequester() }
    val bad = error?.field == field
    LaunchedEffect(focusError) { if (bad && focusError != null) requester.requestFocus() }
    val value = when (field) {
        SetField.Weight -> set.weightInput(unit)
        SetField.Reps -> set.reps
        SetField.Seconds -> set.seconds
    }
    var typing by remember { mutableStateOf(false) }
    val atRight = right && !typing
    val shape = RoundedCornerShape(Radius.medium.fixed)
    val style = textStyle(1.25, 700, 1.0, number = true).merge(TextStyle(color = field.color, textAlign = if (atRight) TextAlign.End else TextAlign.Center))
    DigitField(
        value, onChange, "$slotName ${field.label(type, unit)}", style, 7,
        modifier.focusRequester(requester),
        allowed = { it in '0'..'9' || it == '-' || it == '.' && field == SetField.Weight },
        decimal = field == SetField.Weight,
        errorText = error?.message,
        dots = colors.control.takeIf { !highlighted || bad },
        enabled = enabled,
        onDone = onDone,
    ) { focused, inner ->
        LaunchedEffect(focused) { typing = focused }
        val line = when {
            bad -> colors.danger
            highlighted -> field.color
            focused -> colors.control
            else -> null
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.rem)
                .then(if (focused || highlighted && !bad) Modifier.background(colors.surface, shape) else Modifier)
                .then(if (line != null) Modifier.border(if (focused) 2.border else 1.border, line, shape) else Modifier)
                .padding(1.border)
                .padding(start = 0.125.rem, end = if (atRight) rightPadding else 0.125.rem),
            contentAlignment = if (atRight) Alignment.CenterEnd else Alignment.Center,
        ) {
            if (value.isEmpty()) Txt("–", style, color = colors.ink2, dots = 5.fixed.takeUnless { focused || highlighted && !bad }, dotColor = colors.control)
            inner()
        }
    }
}

/** 루틴의 목표나 지난 기록에서 세트 하나를 고치는 줄 */
@Composable
fun SetEditRow(
    set: WorkoutSet,
    slot: Slot,
    type: RecordType,
    unit: WeightUnit,
    onChange: (SetField, String) -> Unit,
    onKind: () -> Unit,
    onRemove: () -> Unit,
    removeIcon: SetiveIcon,
    removeLabel: String,
    canRemove: Boolean = true,
    error: SetError? = null,
    focusError: Any? = error,
) {
    val colors = LocalColors.current
    val focus = LocalFocusManager.current
    WrapRow(Modifier.fillMaxWidth().rowPadding(0.25.rem), gap = 0.5.rem, tight = true) {
        SetNumberButton(slot, set.isMain, if (set.isMain) colors.ink else colors.ink2, 2.75.rem, "${slot.name} 종류 바꾸기", onKind)
        type.fields.forEach { field ->
            SetValueInput(
                set, field, type, unit, slot.name, { onChange(field, it) }, Modifier.grow(basis = 4.75.rem), error, focusError,
                right = true, rightPadding = 0.25.rem, onDone = focus::clearFocus,
            )
            Txt(field.unitLabel(unit), textStyle(), Modifier.semantics { hideFromAccessibility() }, maxLines = 1)
        }
        IconButton(removeIcon, "${slot.name} $removeLabel", onRemove, Modifier.outdent(0.6875.rem), enabled = canRemove)
    }
    if (error != null) ErrorText(error.message)
}

/** 종목 하나의 세트별 막대. [previous]는 점선으로 함께 표시할 이전 기록 */
@Composable
fun SetRecordBars(sets: List<WorkoutSet>, type: RecordType, unit: WeightUnit, previous: List<WorkoutSet>? = null) {
    val slots = sets.slots()
    val before = previous?.bySlot().orEmpty()
    val max = (sets + previous.orEmpty()).maxOfOrNull { it.magnitude(type) }?.coerceAtLeast(1.0) ?: return
    SetBars(
        sets.mapIndexed { i, set ->
            SetBar(
                set.parts(type, unit).styled(), (set.magnitude(type) / max).toFloat(),
                before[slots[i].key]?.let { (it.magnitude(type) / max).toFloat() }, slots[i].short.takeUnless { set.isMain },
            )
        },
    )
}
