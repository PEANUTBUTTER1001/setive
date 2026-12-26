package com.setive.core.designsystem

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp

/** 보이는 크기가 작아도 누르는 영역은 48dp를 유지하는 버튼 동작. 모양대로 자르는 일은 누름 영역 안쪽에서 함 */
@Composable
fun Modifier.press(shape: Shape, enabled: Boolean = true, role: Role = Role.Button, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return clickable(source, null, enabled, role = role, onClick = onClick).clip(shape).indication(source, LocalIndication.current)
}

/** 여러 개 중 하나를 고르는 [press] */
@Composable
fun Modifier.pick(shape: Shape, selected: Boolean, enabled: Boolean = true, role: Role = Role.RadioButton, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return selectable(selected, source, null, enabled, role, onClick).clip(shape).indication(source, LocalIndication.current)
}

enum class ButtonKind { Primary, Secondary, Danger, DangerOutline, Text, DangerText }

@Composable
fun SetiveButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: SetiveIcon? = null,
    filledIcon: Boolean = false,
    iconColor: Color? = null,
    /** 설정 행처럼 옆에 놓는 작은 버튼 */
    small: Boolean = false,
    enabled: Boolean = true,
    size: Double = if (small) 0.9375 else 1.0,
    minHeight: Dp = if (small) 2.25.rem else 3.rem,
    padding: PaddingValues = when {
        small -> PaddingValues(0.875.rem, 0.25.rem)
        kind == ButtonKind.Text || kind == ButtonKind.DangerText -> PaddingValues(0.625.rem, 0.5.rem)
        else -> PaddingValues(1.125.rem, 0.5.rem)
    },
    description: String? = null,
    underline: Boolean = false,
) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(Radius.medium.fixed)
    val content = when (kind) {
        ButtonKind.Primary -> colors.onCta
        ButtonKind.Danger -> colors.onDanger
        ButtonKind.Secondary, ButtonKind.Text -> colors.ink
        ButtonKind.DangerOutline, ButtonKind.DangerText -> colors.danger
    }
    val look = when (kind) {
        ButtonKind.Primary -> Modifier.background(colors.cta)
        ButtonKind.Danger -> Modifier.background(colors.danger)
        ButtonKind.Secondary -> Modifier.border(1.border, colors.control, shape)
        ButtonKind.DangerOutline -> Modifier.border(1.border, colors.danger, shape)
        ButtonKind.Text, ButtonKind.DangerText -> Modifier
    }
    val outlined = kind == ButtonKind.Secondary || kind == ButtonKind.DangerOutline
    Row(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .press(shape, enabled, onClick = onClick)
            .then(look)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .heightIn(min = if (small) minHeight else maxOf(minHeight, 48.fixed))
            .then(if (outlined) Modifier.padding(1.border) else Modifier)
            .padding(padding),
        horizontalArrangement = Arrangement.spacedBy(0.5.rem, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, iconColor ?: content, filled = filledIcon)
        Txt(label, textStyle(size, 700, 1.25), color = content, align = TextAlign.Center, underline = underline)
    }
}

/** 목록 끝에 하나를 더하는 버튼 */
@Composable
fun AddButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: SetiveIcon? = SetiveIcon.Plus) {
    SetiveButton(
        label, onClick, modifier.padding(top = 0.25.rem).outdent(end = 0.rem, start = 0.25.rem), ButtonKind.Text,
        icon = icon, padding = PaddingValues(start = 0.25.rem, end = 0.625.rem, top = 0.5.rem, bottom = 0.5.rem),
    )
}

@Composable
private fun iconButtonSize() = if (LocalFit.current == Fit.Tiny) 48.fixed else maxOf(3.rem, 48.fixed)

@Composable
fun IconButton(icon: SetiveIcon, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = LocalColors.current.ink) {
    Box(
        modifier
            .size(iconButtonSize())
            .alpha(if (enabled) 1f else 0.35f)
            .press(CircleShape, enabled, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, color) }
}

/** 목록에서 바로 시작하는 둥근 버튼 */
@Composable
fun StartButton(description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalColors.current
    Box(
        modifier
            .size(maxOf(3.rem, 48.fixed))
            .press(CircleShape, onClick = onClick)
            .background(colors.soft)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Icon(SetiveIcon.Play, colors.cta, filled = true) }
}
