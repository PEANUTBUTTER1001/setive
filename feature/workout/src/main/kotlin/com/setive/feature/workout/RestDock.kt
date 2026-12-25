package com.setive.feature.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.TimerBlocks
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.clockText
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.timer.timerBlocks
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.error
import com.setive.core.domain.workout.item
import com.setive.core.domain.workout.next
import kotlin.math.roundToInt

/** 타이머의 이름. 세트 휴식이나 운동 시간이면 어느 세트인지 */
val RestTimer.name get() = rest?.title ?: "휴식 타이머"

val RestTimer.endedText get() = if (timed) "운동 시간 끝" else "휴식 끝"

private fun RestTimer.phase(now: Long) = if (status == TimerStatus.Paused) "멈춤" else if (isPreparing(now)) "준비" else null

/** 멈춤 · 플랭크 1세트 */
fun RestTimer.phaseName(now: Long) = listOfNotNull(phase(now), name).joinToString(" · ")

/** 운동 화면 아래의 휴식과 운동 시간 조작. 휴식 중이 아니면 바로 시작하는 줄 */
@Composable
fun RestDock(viewModel: WorkoutViewModel, workout: Workout, onOpenTimer: () -> Unit, onSmallWindow: () -> Unit) {
    val open by viewModel.session.openItem.collectAsStateWithLifecycle()
    val next = workout.next(open)
    val restSec = viewModel.session.restSec(workout.item(open) ?: next?.item)
    val timer by viewModel.timer.timer.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val controller = viewModel.timer
    val now = timer
    when {
        now == null -> IdleDock {
            Txt(if (next?.isDropNow == true) "쉬지 않고 드롭 세트" else "휴식 ${durationText(restSec)}", textStyle(), color = LocalColors.current.ink2)
            SetiveButton(
                "휴식 시작", { viewModel.request(Start.Rest) }, Modifier.outdent(0.625.rem), ButtonKind.Text,
                icon = SetiveIcon.Timer, iconColor = LocalColors.current.sun,
            )
        }
        now.status == TimerStatus.Ready -> IdleDock {
            Txt(clockText(now.initialSec), textStyle(1.5, 700, number = true))
            SetiveButton("시작", controller::restart, Modifier.outdent(0.625.rem), ButtonKind.Text, icon = SetiveIcon.Play)
        }
        now.status == TimerStatus.Over && !now.timed -> OverDock(now, controller)
        else -> LiveDock(now, viewModel, onOpenTimer, onSmallWindow.takeIf { permissions.window })
    }
}

/** 다른 화면에서 보이는 작은 휴식 표시 */
@Composable
fun MiniDock(controller: TimerController, onOpenTimer: () -> Unit) {
    val timer by controller.timer.collectAsStateWithLifecycle()
    val now = timer ?: return
    if (now.status == TimerStatus.Ready) return
    if (now.status == TimerStatus.Over && !now.timed) return OverDock(now, controller)
    val paused = now.status == TimerStatus.Paused
    val clock = rememberNow(now, controller::now)
    DockFrame(paused, now.timed, now.isPreparing(clock)) {
        val look = LocalDock.current
        val tiny = LocalFit.current == Fit.Tiny
        val time = @Composable { m: Modifier -> DockTime(clockText(now.shownSec(clock)), 1.625, onOpenTimer, m) }
        val label = @Composable { m: Modifier ->
            Column(m) {
                Txt(now.phaseName(clock), textStyle(if (tiny) 0.75 else 0.875, 600, 1.3), color = look.ink)
                TimerBlocks(
                    timerBlocks(now.spanSec, now.leftMs(clock)), look.on, look.off,
                    Modifier.padding(top = 0.25.rem).fillMaxWidth().height(0.375.rem),
                )
            }
        }
        val toggle = @Composable {
            IconButton(
                if (paused) SetiveIcon.Play else SetiveIcon.Pause, if (paused) "재개" else "일시정지",
                { if (paused) controller.resume() else controller.pause() }, color = look.ink,
            )
        }
        val box = Modifier.fillMaxWidth().padding(start = Gutter, end = 0.5.rem, top = 0.5.rem, bottom = 0.5.rem)
        if (tiny) {
            Column(box, verticalArrangement = Arrangement.spacedBy(0.625.rem)) {
                Row(horizontalArrangement = Arrangement.spacedBy(0.625.rem), verticalAlignment = Alignment.CenterVertically) {
                    time(Modifier.weight(1f))
                    toggle()
                }
                label(Modifier.fillMaxWidth())
            }
        } else {
            Row(box, horizontalArrangement = Arrangement.spacedBy(0.625.rem), verticalAlignment = Alignment.CenterVertically) {
                time(Modifier)
                label(Modifier.weight(1f))
                toggle()
            }
        }
    }
}

@Composable
private fun LiveDock(timer: RestTimer, viewModel: WorkoutViewModel, onOpenTimer: () -> Unit, onSmallWindow: (() -> Unit)?) {
    val controller = viewModel.timer
    val session = viewModel.session
    val paused = timer.status == TimerStatus.Paused
    val clock = rememberNow(timer, controller::now)
    val fit = LocalFit.current
    val tiny = fit == Fit.Tiny
    val preparing = timer.isPreparing(clock)
    DockFrame(paused, timer.timed, preparing) {
        val look = LocalDock.current
        val text = textStyle(if (tiny) 0.75 else 0.875, 600, 1.3)
        val time = @Composable { m: Modifier -> DockTime(clockText(timer.shownSec(clock)), if (tiny) 2.25 else 3.0, onOpenTimer, m) }
        val label = @Composable { m: Modifier ->
            Column(m) {
                // 처음 쓰는 사람도 아직 재기 전임을 알도록 준비는 크게 씀
                timer.phase(clock)?.let { Txt(it, if (preparing && !paused) textStyle(1.25, 800, 1.3) else text.merge(textStyle(if (tiny) 0.75 else 0.875, 700, 1.3)), color = look.ink) }
                Txt(timer.name, text, color = look.ink)
            }
        }
        val window = @Composable { if (onSmallWindow != null) IconButton(SetiveIcon.Pip, "작은 창으로 보기", onSmallWindow, color = look.ink) }
        Column(Modifier.padding(horizontal = Gutter, vertical = if (tiny) 0.375.rem else 0.75.rem)) {
            if (fit == Fit.Wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(0.75.rem), verticalAlignment = Alignment.CenterVertically) {
                    time(Modifier)
                    label(Modifier.weight(1f))
                    window()
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(if (tiny) 0.375.rem else 0.75.rem), verticalAlignment = Alignment.CenterVertically) {
                    time(Modifier.weight(1f))
                    window()
                }
                label(Modifier.fillMaxWidth())
            }
            TimerBlocks(
                timerBlocks(timer.spanSec, timer.leftMs(clock)), look.on, look.off,
                Modifier.padding(top = if (tiny) 0.25.rem else 0.5.rem, bottom = if (tiny) 0.25.rem else 0.625.rem).fillMaxWidth().height(0.625.rem),
            )
            val buttons = listOf<@Composable (Modifier) -> Unit>(
                { DockButton("−15초", { session.adjustTimer(-RestTimer.STEP_SEC) }, it, "15초 줄이기") },
                { m -> DockButton(if (paused) "재개" else "일시정지", { if (paused) controller.resume() else controller.pause() }, m, main = true) },
                { DockButton("+15초", { session.adjustTimer(RestTimer.STEP_SEC) }, it, "15초 늘리기") },
                { if (timer.timed) DockButton("그만하기", session::stopByButton, it) else DockButton(if (timer.rest == null) "종료" else "건너뛰기", controller::end, it) },
            )
            if (fit == Fit.Wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(0.375.rem)) {
                    buttons.forEachIndexed { i, button -> button(Modifier.weight(if (i % 2 == 0) 1f else 1.5f)) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(0.375.rem)) {
                    buttons.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(0.375.rem)) { row.forEach { it(Modifier.weight(1f)) } } }
                }
            }
        }
    }
}

@Composable
private fun OverDock(timer: RestTimer, controller: TimerController) {
    val colors = LocalColors.current
    val tiny = LocalFit.current == Fit.Tiny
    Row(
        Modifier.fillMaxWidth().background(colors.cta).padding(horizontal = Gutter, vertical = if (tiny) 0.375.rem else 0.75.rem),
        horizontalArrangement = Arrangement.spacedBy(0.75.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Txt("휴식 끝", textStyle(1.125, 700, 1.3), color = colors.onCta)
            Txt(timer.rest?.next ?: "휴식 타이머", textStyle(lineHeight = 1.3), color = colors.onCta)
        }
        if (timer.rest == null) IconButton(SetiveIcon.Reset, "다시 시작", controller::restart, color = colors.onCta)
        IconButton(SetiveIcon.Close, "닫기", controller::end, color = colors.onCta)
    }
}

@Composable
private fun IdleDock(content: @Composable () -> Unit) {
    val colors = LocalColors.current
    Column(Modifier.fillMaxWidth().background(colors.surface)) {
        Spacer(Modifier.fillMaxWidth().height(1.fixed).background(colors.line))
        Ends(Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 0.25.rem), content)
    }
}

/** 양 끝에 놓는 두 요소. 자리가 모자라면 글자 폭에 비례해 함께 좁아짐 */
@Composable
private fun Ends(modifier: Modifier, content: @Composable () -> Unit) = Layout(content, modifier) { items, constraints ->
    val wants = items.map { it.maxIntrinsicWidth(Constraints.Infinity) }
    val over = (wants.sum() + 0.5.rem.roundToPx() - constraints.maxWidth).coerceAtLeast(0)
    // 버튼의 안쪽 여백은 좁아지지 않음
    val first = wants[0].toFloat()
    val share = first / (first + wants[1] - 0.625.rem.toPx())
    val start = items[0].measure(Constraints(maxWidth = (first - over * share).roundToInt()))
    val end = items[1].measure(Constraints(maxWidth = (wants[1] - over * (1 - share)).roundToInt()))
    val height = maxOf(start.height, end.height)
    layout(constraints.maxWidth, height) {
        start.placeRelative(0, (height - start.height) / 2)
        end.placeRelative(constraints.maxWidth - end.width, (height - end.height) / 2)
    }
}

private class DockLook(val ink: Color, val on: Color, val off: Color, val button: Color, val onButton: Color)

private val LocalDock = compositionLocalOf<DockLook> { error("휴식 조작 안에서만 씀") }

@Composable
private fun DockFrame(paused: Boolean, timed: Boolean, preparing: Boolean, content: @Composable () -> Unit) {
    val colors = LocalColors.current
    val look = when {
        paused -> DockLook(colors.ink, colors.control, colors.line, colors.cta, colors.onCta)
        preparing -> DockLook(colors.onPrepare, colors.onPrepare, colors.prepareOff, colors.onPrepare, colors.prepare)
        timed -> DockLook(colors.onCta, colors.onCta, colors.ctaOff, colors.onCta, colors.cta)
        else -> DockLook(colors.onRest, colors.onRest, colors.restOff, colors.onRest, colors.rest)
    }
    Column(Modifier.fillMaxWidth().background(if (paused) colors.surface else if (preparing) colors.prepare else if (timed) colors.cta else colors.rest)) {
        if (paused) Spacer(Modifier.fillMaxWidth().height(3.fixed).background(if (preparing) colors.prepare else if (timed) colors.cta else colors.restDim))
        CompositionLocalProvider(LocalDock provides look, content = content)
    }
}

@Composable
private fun DockTime(text: String, size: Double, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier.press(RectangleShape, onClick = onClick).semantics { contentDescription = "타이머 크게 보기" }.heightIn(min = 48.fixed),
        contentAlignment = Alignment.CenterStart,
    ) { Txt(text, textStyle(size, 700, 1.0, number = true, spacing = -0.01), color = LocalDock.current.ink, maxLines = 1) }
}

@Composable
private fun DockButton(label: String, onClick: () -> Unit, modifier: Modifier, description: String = label, main: Boolean = false) {
    val look = LocalDock.current
    val tiny = LocalFit.current == Fit.Tiny
    Box(
        modifier
            .press(RoundedCornerShape(Radius.medium.fixed), onClick = onClick)
            .then(if (main) Modifier.background(look.button) else Modifier)
            .semantics { contentDescription = description }
            .heightIn(min = if (tiny) 48.fixed else 3.rem)
            .padding(PaddingValues(0.25.rem)),
        contentAlignment = Alignment.Center,
    ) { Txt(label, textStyle(if (tiny) 0.75 else 1.0, 700, 1.2), color = if (main) look.onButton else look.ink, align = TextAlign.Center) }
}
