package com.setive.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** 뒤로 가기가 있는 화면의 제목 줄 */
@Composable
fun TopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable () -> Unit = {}) {
    val tiny = LocalFit.current == Fit.Tiny
    Row(
        modifier.fillMaxWidth().heightIn(min = 3.25.rem).padding(start = 0.375.rem, end = 0.5.rem, top = 0.125.rem, bottom = 0.125.rem),
        horizontalArrangement = Arrangement.spacedBy(0.25.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(SetiveIcon.Back, "뒤로", onBack)
        Txt(
            title,
            textStyle(if (tiny) 0.9375 else 1.125, 700, 1.25),
            Modifier.weight(1f).padding(horizontal = if (tiny) 0.dp else 0.25.rem, vertical = 0.25.rem).semantics { heading() },
        )
        actions()
    }
}

/** 하단 탭의 첫 화면과 문서 화면의 큰 제목 줄 */
@Composable
fun MainTopBar(title: String, modifier: Modifier = Modifier, actions: @Composable () -> Unit = {}) {
    val tiny = LocalFit.current == Fit.Tiny
    val bar = modifier.fillMaxWidth().heightIn(min = 3.25.rem).padding(start = Gutter, end = 0.5.rem, top = 0.125.rem, bottom = 0.125.rem)
    val text = @Composable { m: Modifier ->
        Txt(title, textStyle(if (tiny) 1.125 else 1.5, 800, 1.25, spacing = -0.02), m.padding(top = 0.25.rem, bottom = 0.25.rem, end = if (tiny) 0.dp else 0.25.rem).semantics { heading() })
    }
    if (tiny) {
        WrapRow(bar, gap = 0.25.rem) {
            text(Modifier.grow())
            actions()
        }
    } else {
        Row(bar, horizontalArrangement = Arrangement.spacedBy(0.25.rem), verticalAlignment = Alignment.CenterVertically) {
            text(Modifier.weight(1f))
            actions()
        }
    }
}

class TabItem(val icon: SetiveIcon, val label: String)

/** 하단 탭 */
@Composable
fun TabBar(tabs: List<TabItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, insets: WindowInsets = WindowInsets.navigationBars) {
    val colors = LocalColors.current
    val tiny = LocalFit.current == Fit.Tiny
    Column(modifier.fillMaxWidth().background(colors.surface).windowInsetsPadding(insets)) {
        Spacer(Modifier.fillMaxWidth().height(1.fixed).background(colors.line))
        Row(Modifier.selectableGroup()) {
            tabs.forEachIndexed { i, tab ->
                val on = i == selected
                Column(
                    Modifier
                        .weight(1f)
                        .pick(RoundedCornerShape(Radius.medium.fixed), on, role = Role.Tab) { onSelect(i) }
                        .padding(start = 0.125.rem, end = 0.125.rem, top = 0.5.rem, bottom = 0.375.rem),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.125.rem),
                ) {
                    Box(
                        Modifier
                            .size(if (tiny) 2.25.rem else 3.25.rem, 1.75.rem)
                            .then(if (on) Modifier.background(colors.soft, RoundedCornerShape(0.875.rem)) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) { Icon(tab.icon, if (on) colors.cta else colors.ink2) }
                    Txt(tab.label, textStyle(if (tiny) 0.625 else 0.75, if (on) 800 else 600, 1.2), color = if (on) colors.ink else colors.ink2)
                }
            }
        }
    }
}

/** 화면 맨 아래에 붙은 버튼 자리. 버튼은 [RowScope.weight]로 폭을 나눔 */
@Composable
fun ActionBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val colors = LocalColors.current
    Column(modifier.fillMaxWidth().background(colors.surface)) {
        Spacer(Modifier.fillMaxWidth().height(1.fixed).background(colors.line))
        Row(Modifier.padding(horizontal = Gutter, vertical = 0.625.rem), horizontalArrangement = Arrangement.spacedBy(0.5.rem), content = content)
    }
}

/** 다른 화면에서 진행 중인 일로 돌아가는 줄. 라이트와 다크에서 같은 색 */
@Composable
fun ResumeBar(title: String, clock: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ink = Color(0xFFF3F6FB)
    val tiny = LocalFit.current == Fit.Tiny
    val size = if (tiny) 0.75 else 0.9375
    val name = @Composable { m: Modifier ->
        Column(m) {
            Txt(title, textStyle(size, 600), color = ink)
            Txt(clock, textStyle(size, 600, number = true), color = ink, beside = textStyle(size, 600))
        }
    }
    val action = @Composable {
        Txt("이어하기", textStyle(size, 600), color = ink)
        Icon(SetiveIcon.Right, ink)
    }
    val box = modifier
        .fillMaxWidth()
        .press(RectangleShape, onClick = onClick)
        .background(Color(0xFF121826))
        .heightIn(min = 3.rem)
        .padding(horizontal = Gutter, vertical = 0.5.rem)
    if (tiny) {
        Column(box, verticalArrangement = Arrangement.Center) {
            name(Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) { action() }
        }
    } else {
        Row(box, horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
            name(Modifier.weight(1f))
            action()
        }
    }
}
