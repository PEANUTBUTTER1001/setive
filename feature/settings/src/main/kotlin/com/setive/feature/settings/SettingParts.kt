package com.setive.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Switch
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.border
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.remText
import com.setive.core.designsystem.textStyle

/** 행의 최소 높이. 둘째 행부터는 위의 선까지 더해 3.5rem */
private val LocalRowHeight = compositionLocalOf<Dp> { error("Group 안에서만 씀") }

/** 제목과 행을 담은 카드 하나 */
@Composable
internal fun Group(title: String, vararg rows: @Composable () -> Unit, modifier: Modifier = Modifier, first: Boolean = false) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(Radius.large.fixed)
    Column(modifier.padding(top = if (first) 0.5.rem else 1.75.rem)) {
        Txt(title, textStyle(0.875, 700, 1.3), Modifier.padding(start = 1.125.rem, end = 1.125.rem, bottom = 0.5.rem).semantics { heading() }, color = colors.ink2)
        Column(Modifier.fillMaxWidth().dropShadow(shape, Shadow(2.fixed, Color(0x0A14181D), offset = DpOffset(0.fixed, 1.fixed))).background(colors.surface, shape).border(1.border, colors.line, shape).padding(1.fixed)) {
            rows.forEachIndexed { i, row ->
                if (i > 0) Spacer(Modifier.fillMaxWidth().height(1.fixed).background(colors.line))
                CompositionLocalProvider(LocalRowHeight provides if (i > 0) 3.5.rem - 1.fixed else 3.5.rem) { row() }
            }
        }
    }
}

/** 왼쪽 글, 오른쪽 조작. 한 줄에 안 들어가면 조작이 아래 줄로 */
@Composable
internal fun Setting(title: String, note: String? = null, modifier: Modifier = Modifier, height: Dp = LocalRowHeight.current, control: @Composable () -> Unit = {}) {
    WrapRow(modifier.fillMaxWidth().heightIn(min = height).padding(horizontal = 1.rem, vertical = 0.625.rem), gap = 0.75.rem, lineGap = 0.5.rem) {
        Column(Modifier.grow()) {
            Txt(title, textStyle(1.0625, 600, 1.3))
            if (note != null) Txt(note, textStyle(0.875, lineHeight = 1.3), Modifier.padding(top = 0.0625.rem), color = LocalColors.current.ink3)
        }
        control()
    }
}

@Composable
internal fun LinkSetting(title: String, value: String? = null, onClick: () -> Unit) {
    val colors = LocalColors.current
    Setting(title, modifier = Modifier.press(RectangleShape, onClick = onClick), height = 3.5.rem) {
        if (value != null) Txt(value, textStyle(), color = colors.ink2)
        Icon(SetiveIcon.Right, colors.ink, Modifier.outdent())
    }
}

@Composable
internal fun SwitchSetting(title: String, note: String?, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) =
    Setting(title, note) { Switch(on, onChange, title, enabled = enabled) }

/** 휴대폰에서 허용한 기능. [missing]은 허용하지 않아 생기는 일 */
@Composable
internal fun Permission(title: String, missing: String?, action: String, onAllow: () -> Unit) {
    val colors = LocalColors.current
    Setting(title, missing) {
        if (missing == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(0.25.rem), verticalAlignment = Alignment.CenterVertically) {
                Icon(SetiveIcon.Check, colors.done, size = 1.125.rem)
                Txt("허용됨", textStyle(0.9375, 600), color = colors.done)
            }
        } else {
            SetiveButton(action, onAllow, Modifier.grow(fraction = 1f), ButtonKind.Secondary)
        }
    }
}

@Composable
internal fun SmallButton(label: String, onClick: () -> Unit, kind: ButtonKind = ButtonKind.Secondary, enabled: Boolean = true) =
    SetiveButton(label, onClick, kind = kind, small = true, enabled = enabled)

/** 하위 화면으로 가는 행. 지금 값을 아래에 적고, [warn]이면 확인이 필요한 일로 표시 */
@Composable
internal fun SummarySetting(title: String, note: String, warn: Boolean = false, onClick: () -> Unit) {
    val colors = LocalColors.current
    Row(
        Modifier.press(RectangleShape, onClick = onClick).fillMaxWidth().heightIn(min = 3.5.rem).padding(horizontal = 1.rem, vertical = 0.625.rem),
        horizontalArrangement = Arrangement.spacedBy(0.75.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Txt(title, textStyle(1.0625, 600, 1.3))
            Box(Modifier.padding(top = 0.0625.rem)) {
                // 표시는 첫 줄의 글 앞에 놓이고 둘째 줄은 처음부터 시작
                if (warn) Icon(SetiveIcon.Alert, colors.danger, size = 1.rem)
                val style = textStyle(0.875, if (warn) 600 else 400, 1.3)
                Txt(note, if (warn) style.merge(TextStyle(textIndent = TextIndent(firstLine = 1.25.remText))) else style, color = if (warn) colors.ink else colors.ink3)
            }
        }
        Icon(SetiveIcon.Right, colors.ink, Modifier.outdent())
    }
}
