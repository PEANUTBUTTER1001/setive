package com.setive.core.designsystem

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import kotlinx.coroutines.delay

/** 입력칸 위의 이름. [note]는 옆에 작게 붙는 설명 */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, note: String = "") {
    val color = LocalColors.current.ink2
    val label = buildAnnotatedString {
        append(text)
        if (note.isNotEmpty()) withStyle(SpanStyle(color = color, fontSize = 0.7292.remText)) { append(" $note") }
    }
    Txt(label, textStyle(0.875, 600), modifier.padding(bottom = 0.375.rem))
}

/** 입력칸 테두리와 바탕 */
@Composable
private fun Modifier.fieldBox(focused: Boolean, error: Boolean): Modifier {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(Radius.medium.fixed)
    val line = if (error) colors.danger else if (focused) colors.cta else colors.control
    return heightIn(min = maxOf(3.rem, 48.fixed))
        .clip(shape)
        .background(colors.surface)
        .border(if (focused) 2.border else 1.border, line, shape)
        .padding(1.border)
}

/** 글자 입력칸. [label]은 화면 낭독에 쓰는 이름 */
@Composable
fun TextInput(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    minLines: Int = 1,
    maxLength: Int = Int.MAX_VALUE,
    imeAction: ImeAction = ImeAction.Default,
    onDone: () -> Unit = {},
) {
    val colors = LocalColors.current
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = { if (it.length <= maxLength) onChange(it) },
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.semantics {
            contentDescription = label
            if (errorText != null) error(errorText)
        },
        textStyle = textStyle().copy(color = colors.ink),
        singleLine = minLines == 1,
        minLines = minLines,
        cursorBrush = SolidColor(colors.cta),
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions = KeyboardActions { onDone() },
        decorationBox = { inner ->
            Box(
                Modifier.fieldBox(focused, errorText != null).padding(horizontal = 0.75.rem, vertical = 0.5.rem),
                contentAlignment = if (minLines == 1) Alignment.CenterStart else Alignment.TopStart,
            ) {
                if (value.isEmpty()) Txt(placeholder, textStyle(), Modifier.clipToBounds(), color = colors.ink3, maxLines = if (minLines == 1) 1 else Int.MAX_VALUE)
                inner()
            }
        },
    )
}

/** 검색칸. 글자가 있으면 지우기 버튼이 나옴 */
@Composable
fun SearchInput(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, focus: FocusRequester = remember { FocusRequester() }) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(0.25.rem), verticalAlignment = Alignment.CenterVertically) {
        TextInput(value, onChange, "검색", Modifier.weight(1f).focusRequester(focus), placeholder, imeAction = ImeAction.Search)
        if (value.isNotEmpty()) IconButton(SetiveIcon.Close, "검색어 지우기", { onChange("") }, Modifier.outdent(0.6875.rem))
    }
}

/**
 * 숫자를 쓰는 칸. 누르면 전체를 선택해 바로 새 숫자를 입력하고, [allowed]가 아닌 글자는 뺌.
 * 테두리와 바탕은 [box]가 그림
 */
@Composable
fun DigitField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    style: TextStyle,
    maxLength: Int,
    modifier: Modifier = Modifier,
    allowed: (Char) -> Boolean = { it in '0'..'9' },
    decimal: Boolean = false,
    errorText: String? = null,
    /** 고칠 수 있는 값임을 알리는 점선. 입력하는 동안은 숨김 */
    dots: Color? = null,
    enabled: Boolean = true,
    onDone: () -> Unit = {},
    box: @Composable (focused: Boolean, inner: @Composable () -> Unit) -> Unit,
) {
    val colors = LocalColors.current
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    var focused by remember { mutableStateOf(false) }
    var lines by remember { mutableStateOf<TextLayoutResult?>(null) }
    if (!focused && field.text != value) field = TextFieldValue(value, TextRange(value.length))
    // 쓰는 동안에는 저장한 값이 한 박자 늦게 돌아오므로, 잠시 뒤에도 다를 때만 밖에서 바뀐 값으로 맞춤
    LaunchedEffect(value, field.text) {
        if (field.text != value) {
            delay(150)
            field = TextFieldValue(value, TextRange(value.length))
        }
    }
    LaunchedEffect(focused) { if (focused) field = field.copy(selection = TextRange(0, field.text.length)) }
    BasicTextField(
        value = field,
        onValueChange = { next ->
            val text = next.text.replace(',', '.').filter(allowed).take(maxLength)
            val changed = text != field.text
            field = if (text == next.text) next else TextFieldValue(text, TextRange(minOf(next.selection.end, text.length)))
            if (changed) onChange(text)
        },
        modifier = modifier.onFocusChanged { focused = it.isFocused }.semantics {
            contentDescription = label
            if (errorText != null) error(errorText)
        },
        enabled = enabled,
        textStyle = style,
        singleLine = true,
        cursorBrush = SolidColor(colors.cta),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        onTextLayout = { lines = it },
        decorationBox = { inner ->
            box(focused) {
                if (dots != null && !focused && field.text.isNotEmpty()) Box(Modifier.dotted(dots, 5.fixed) { lines }) { inner() } else inner()
            }
        },
    )
}

/** 숫자 입력칸. 두 자리가 아니면 [maxLength]와 [width]를 정함 */
@Composable
fun NumberInput(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    maxLength: Int = 2,
    width: Dp = if (LocalFit.current == Fit.Tiny) 3.25.rem else 5.rem,
    onDone: () -> Unit = {},
) {
    val style = textStyle(number = true).merge(TextStyle(color = LocalColors.current.ink, textAlign = TextAlign.Center))
    DigitField(value, onChange, label, style, maxLength, modifier.width(width), onDone = onDone) { focused, inner ->
        Box(Modifier.fieldBox(focused, false).padding(horizontal = 0.25.rem, vertical = 0.5.rem), contentAlignment = Alignment.Center) { inner() }
    }
}

/** 단위가 뒤에 붙는 중량 입력칸 */
@Composable
fun WeightInput(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    unit: String,
    maxLength: Int,
    modifier: Modifier = Modifier,
    color: Color = LocalColors.current.ink,
    error: Boolean = false,
    placeholder: String = "–",
    width: Dp = 6.5.rem,
    errorText: String? = null,
    onDone: () -> Unit = {},
) {
    val style = textStyle(1.25, 700, number = true).merge(TextStyle(color = color, textAlign = TextAlign.Center))
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
        DigitField(value, onChange, label, style, maxLength, Modifier.width(width), { it in '0'..'9' || it == '.' }, decimal = true, errorText = errorText, onDone = onDone) { focused, inner ->
            Box(Modifier.fieldBox(focused, error).padding(horizontal = 0.75.rem, vertical = 0.5.rem), contentAlignment = Alignment.Center) {
                if (value.isEmpty()) Txt(placeholder, style, color = LocalColors.current.ink3)
                inner()
            }
        }
        Txt(unit, textStyle(1.0, 600), maxLines = 1)
    }
}

/** 입력이 잘못된 이유. 나타나면 바로 낭독 */
@Composable
fun ErrorText(text: String, modifier: Modifier = Modifier) {
    val color = LocalColors.current.danger
    Row(
        modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Assertive },
        horizontalArrangement = Arrangement.spacedBy(0.375.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SetiveIcon.Alert, color, size = 1.125.rem)
        Txt(text, textStyle(0.875, 600), color = color)
    }
}

/** 화면 여백 밖으로 [side]만큼 넓힘 */
fun Modifier.bleed(side: Dp = Gutter): Modifier = layout { measurable, constraints ->
    val item = measurable.measure(constraints.offset(horizontal = side.roundToPx() * 2))
    layout(item.width - side.roundToPx() * 2, item.height) { item.placeRelative(-side.roundToPx(), 0) }
}

/** 한 줄로 넘겨 보는 필터. 화면 좌우 끝까지 이어짐 */
@Composable
fun FilterChips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalColors.current
    Row(
        modifier
            .bleed()
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = Gutter, vertical = 0.4375.rem),
        horizontalArrangement = Arrangement.spacedBy(0.125.rem),
    ) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .pick(RoundedCornerShape(1.25.rem), on) { onSelect(i) }
                    .then(if (on) Modifier.background(colors.soft) else Modifier)
                    .widthIn(min = 3.rem)
                    .heightIn(min = 2.25.rem)
                    .padding(1.border)
                    .padding(horizontal = 0.75.rem, vertical = 0.25.rem),
                contentAlignment = Alignment.Center,
            ) { Txt(label, textStyle(0.875, 600, 1.2), color = if (on) colors.cta else colors.ink2, align = TextAlign.Center) }
        }
    }
}

/** 여러 개를 함께 고르는 단추들 */
@Composable
fun ChoiceChips(labels: List<String>, selected: Set<Int>, onToggle: (Int) -> Unit, label: String, modifier: Modifier = Modifier) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(1.25.rem)
    WrapRow(modifier.fillMaxWidth().semantics { contentDescription = label }.padding(vertical = 0.25.rem), gap = 0.375.rem, lineGap = 0.875.rem) {
        labels.forEachIndexed { i, text ->
            val on = i in selected
            Box(
                Modifier
                    .pick(shape, on, role = Role.Checkbox) { onToggle(i) }
                    .then(if (on) Modifier.background(colors.soft) else Modifier)
                    .border(1.border, if (on) colors.cta else colors.control, shape)
                    .widthIn(min = 3.rem)
                    .heightIn(min = 2.25.rem)
                    .padding(1.border)
                    .padding(horizontal = 0.75.rem, vertical = 0.25.rem),
                contentAlignment = Alignment.Center,
            ) { Txt(text, textStyle(0.875, 600, 1.2), color = if (on) colors.cta else colors.ink, align = TextAlign.Center) }
        }
    }
}

class Segment(val label: String, val icon: SetiveIcon? = null, val iconColor: Color? = null, val enabled: Boolean = true)

/**
 * 옅은 홈 안에 선택지를 두고 고른 칸만 떠오르게 표시. [full]이면 폭을 채우고, [small]이면 제목 옆에 놓는 크기.
 * [tight]면 폭이 거의 꽉 찰 때 다음 줄로 내림
 */
@Composable
fun Segments(items: List<Segment>, selected: Int, onSelect: (Int) -> Unit, label: String, modifier: Modifier = Modifier, full: Boolean = false, small: Boolean = false, tight: Boolean = false) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape((Radius.medium - 3).fixed)
    val tiny = LocalFit.current == Fit.Tiny
    WrapRow(
        modifier
            .then(if (full) Modifier.fillMaxWidth() else Modifier)
            .padding(top = if (tiny && small) 0.25.rem else 0.rem)
            .background(colors.sunken, RoundedCornerShape(Radius.medium.fixed))
            .selectableGroup()
            .semantics { contentDescription = label }
            .padding(0.1875.rem),
        gap = 0.125.rem,
        tight = tight,
    ) {
        items.forEachIndexed { i, item ->
            val on = i == selected
            Row(
                Modifier
                    .grow()
                    .alpha(if (item.enabled) 1f else 0.45f)
                    .pick(shape, on, item.enabled) { onSelect(i) }
                    .then(if (on) Modifier.background(colors.surface).border(1.border, colors.control, shape) else Modifier)
                    // 폭을 다 쓰면 글의 길이에 남는 폭을 똑같이 더함
                    .widthIn(min = if (tiny || small || full) 0.rem else 3.rem)
                    .heightIn(min = 2.25.rem)
                    .padding(1.fixed)
                    .padding(horizontal = if (small) 0.625.rem else if (tiny) 0.25.rem else 0.75.rem, vertical = 0.25.rem),
                horizontalArrangement = Arrangement.spacedBy(0.25.rem, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (item.icon != null) Icon(item.icon, item.iconColor ?: if (on) colors.cta else colors.ink2, size = 1.125.rem)
                Txt(item.label, textStyle(if (small) 0.875 else 1.0, if (on) 800 else 600), color = if (on) colors.cta else colors.ink2, maxLines = 1)
            }
        }
    }
}

/** 켜고 끄는 스위치 */
@Composable
fun Switch(on: Boolean, onChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = LocalColors.current
    val shift by animateDpAsState(if (on) 1.125.rem else 0.rem, tween(150), label = "switch")
    Box(
        modifier
            .toggleable(on, remember { MutableInteractionSource() }, null, enabled, Role.Switch, onChange)
            .semantics { contentDescription = label }
            .alpha(if (enabled) 1f else 0.4f)
            .size(3.25.rem, 2.rem)
            .background(if (on) colors.cta else colors.sunken, RoundedCornerShape(1.rem))
            .border(2.border, if (on) colors.cta else colors.control, RoundedCornerShape(1.rem))
            .padding(horizontal = 2.fixed),
        contentAlignment = Alignment.CenterStart,
    ) {
        Spacer(Modifier.offset(x = 0.25.rem + shift).size(1.125.rem).background(if (on) colors.surface else colors.control, CircleShape))
    }
}

/** 하나만 고르는 목록의 표시. 누르는 동작은 행이 맡음 */
@Composable
fun RadioMark(on: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalColors.current
    Spacer(modifier.size(1.375.rem).border(if (on) 0.4375.rem else 2.border, if (on) colors.cta else colors.control, CircleShape))
}
