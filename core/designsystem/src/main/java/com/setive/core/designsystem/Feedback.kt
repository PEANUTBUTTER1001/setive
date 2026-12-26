package com.setive.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** 화면 안 안내. [bad]는 저장이나 불러오기에 실패했을 때. 폭이 좁으면 버튼을 아래 줄로 내림 */
@Composable
fun Notice(
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    bad: Boolean = false,
    /** 있으면 글을 눌러 관련 설정으로 이동 */
    onOpen: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    val colors = LocalColors.current
    val ink = if (bad) colors.danger else colors.ink
    val text = @Composable { m: Modifier ->
        Column(
            m
                .then(if (onOpen != null) Modifier.press(RectangleShape, onClick = onOpen) else Modifier)
                .heightIn(min = if (bad) 0.dp else 3.rem)
                .semantics(mergeDescendants = true) { if (bad) liveRegion = LiveRegionMode.Assertive },
            verticalArrangement = Arrangement.Center,
        ) {
            Txt(title, textStyle(0.875, 700, 1.35), color = ink)
            Txt(body, textStyle(0.875, 400, 1.35), color = ink)
        }
    }
    val buttons = @Composable {
        SetiveButton(action, onAction, kind = ButtonKind.Text, size = 0.875, underline = true)
        if (onClose != null) IconButton(SetiveIcon.Close, "안내 닫기", onClose, color = ink)
    }
    val box = modifier
        .fillMaxWidth()
        .background(if (bad) colors.dangerSoft else colors.selected, RoundedCornerShape(Radius.medium.fixed))
        .padding(start = 0.875.rem, end = 0.25.rem, top = 0.5.rem, bottom = 0.5.rem)
    if (LocalFit.current != Fit.Wide) {
        Column(box, verticalArrangement = Arrangement.spacedBy(0.625.rem)) {
            text(Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(0.625.rem), verticalAlignment = Alignment.CenterVertically) { buttons() }
        }
    } else {
        Row(box, horizontalArrangement = Arrangement.spacedBy(0.625.rem), verticalAlignment = Alignment.CenterVertically) {
            text(Modifier.weight(1f))
            buttons()
        }
    }
}

/** 내용이 없을 때의 설명과 다음 행동 */
@Composable
fun EmptyState(
    title: String,
    body: String,
    action: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    icon: SetiveIcon? = null,
    more: @Composable () -> Unit = {},
) {
    Column(modifier.fillMaxWidth().padding(vertical = 1.5.rem)) {
        Txt(title, textStyle(1.125, 700), Modifier.padding(bottom = 0.25.rem))
        Txt(body, textStyle(), color = LocalColors.current.ink2)
        // 버튼이 한 줄에 안 들어가면 아래로 내림
        WrapRow(gap = 0.rem) {
            if (action != null) SetiveButton(action, onAction, Modifier.padding(top = 1.rem), icon = icon)
            more()
        }
    }
}

/** 잠깐 나오는 결과 안내. 위치와 사라지는 시점은 화면이 정함 */
@Composable
fun Snackbar(text: String, modifier: Modifier = Modifier, icon: SetiveIcon? = null, action: String? = null, onAction: () -> Unit = {}) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(Radius.medium.fixed)
    // 프로토타입의 번짐 30px과 같은 넓이로 보이는 값
    val shadow = if (colors == DarkColors) Color(0xA0000000) else Color(0x2E14181D)
    Row(
        modifier
            .fillMaxWidth()
            .dropShadow(shape, Shadow(25.fixed, shadow, offset = DpOffset(0.dp, 10.fixed)))
            .background(colors.ink, shape)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .heightIn(min = 3.rem)
            .padding(start = 1.rem, end = 0.375.rem, top = 0.375.rem, bottom = 0.375.rem),
        horizontalArrangement = Arrangement.spacedBy(0.5.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, colors.snackIcon)
        // 여백을 점 단위로 맞추며 생긴 자투리 때문에 줄바꿈이 프로토타입과 달라지지 않게 함
        Txt(text, textStyle(0.9375), Modifier.weight(1f).padding(end = 0.25.fixed), color = colors.background)
        if (action != null) {
            Box(Modifier.press(shape, onClick = onAction).heightIn(min = maxOf(3.rem, 48.fixed)).padding(0.625.rem, 0.5.rem), contentAlignment = Alignment.Center) {
                Txt(action, textStyle(0.9375, 700, 1.25), color = colors.background, underline = true)
            }
        }
    }
}

private val Rise = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/** 아래에서 올라오는 창. 바깥을 누르면 닫힘. [body]가 없으면 제목 바로 아래에 [content]가 옴 */
@Composable
fun BottomSheet(
    title: String,
    onDismiss: () -> Unit,
    body: String? = null,
    insets: WindowInsets = WindowInsets.navigationBars.union(WindowInsets.ime),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalColors.current
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(200, easing = Rise)) }
    Box(
        Modifier.fillMaxSize().background(colors.scrim).semantics { paneTitle = title },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            Modifier.fillMaxSize()
                .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss)
                .semantics { contentDescription = "창 닫기" },
        )
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .graphicsLayer { translationY = (1 - shown.value) * 2.rem.toPx(); alpha = shown.value },
            verticalArrangement = Arrangement.Bottom,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 1.5.rem, topEnd = 1.5.rem))
                    .background(colors.surface)
                    // 창 안의 빈 곳을 눌러도 닫히지 않게 함. 화면 낭독이 버튼으로 읽지 않도록 누르기 동작은 두지 않음
                    .pointerInput(Unit) { detectTapGestures { } }
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(insets)
                    .padding(start = Gutter, end = Gutter, top = 1.25.rem, bottom = 0.75.rem),
            ) {
                Txt(title, textStyle(1.25, 700, 1.3), Modifier.padding(bottom = 0.375.rem).semantics { heading() })
                if (body != null) Txt(body, textStyle(), color = colors.ink2)
                content()
            }
        }
    }
}

/** [BottomSheet] 아래쪽의 버튼 묶음 */
@Composable
fun SheetActions(gap: Dp = 1.25.rem, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = gap), verticalArrangement = Arrangement.spacedBy(0.5.rem), content = content)
}

/** [BottomSheet] 안의 메뉴 한 줄 */
@Composable
fun MenuItem(icon: SetiveIcon, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false, enabled: Boolean = true) {
    val color = if (danger) LocalColors.current.danger else LocalColors.current.ink
    Row(
        modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.4f).press(RectangleShape, enabled, onClick = onClick).heightIn(min = 3.25.rem),
        horizontalArrangement = Arrangement.spacedBy(0.875.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, color)
        Txt(label, textStyle(weight = 600), color = color)
    }
}

/** 불러오는 동안 내용 자리를 채우는 칸. 크기는 [modifier]로 정함 */
@Composable
fun Skeleton(modifier: Modifier = Modifier) {
    val alpha by rememberInfiniteTransition(label = "skeleton").animateFloat(
        1f, 0.45f, infiniteRepeatable(tween(1100, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)), RepeatMode.Reverse), label = "alpha",
    )
    Spacer(modifier.graphicsLayer { this.alpha = alpha }.background(LocalColors.current.line, RoundedCornerShape(Radius.small.fixed)))
}

/** 사용자가 적은 메모. [onClick]이 있으면 눌러서 고침 */
@Composable
fun NoteText(text: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val line = LocalColors.current.control
    val width = 3.fixed
    Box(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.press(RectangleShape, onClick = onClick) else Modifier)
            .heightIn(min = 3.rem)
            .drawBehind { drawRect(line, size = Size(width.toPx(), size.height)) }
            .padding(start = 0.75.rem + width, end = 0.75.rem, top = 0.5.rem, bottom = 0.5.rem),
        contentAlignment = if (onClick != null) Alignment.CenterStart else Alignment.TopStart,
    ) { Txt(text, textStyle(0.9375)) }
}
