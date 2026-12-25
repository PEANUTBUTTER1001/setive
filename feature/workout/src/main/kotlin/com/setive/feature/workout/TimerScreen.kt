package com.setive.feature.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.DurationFields
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.RestPresets
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.TimerBlocks
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerPermissions
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.clockText
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.timer.parseDuration
import com.setive.core.domain.timer.timerBlocks
import com.setive.core.domain.workout.settings
import kotlinx.coroutines.delay

/** 크게 보는 타이머. 따로 켠 타이머, 세트 휴식, 운동 시간이 함께 씀 */
@Composable
fun TimerScreen(viewModel: WorkoutViewModel, phone: PhoneActions, onSettings: () -> Unit, onBack: () -> Unit) {
    val controller = viewModel.timer
    val timer by controller.timer.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val picked by viewModel.pickedSec.collectAsStateWithLifecycle()
    val now = timer
    Column(Modifier.fillMaxSize()) {
        TopBar(if (now == null || now.status == TimerStatus.Ready || now.rest == null) "휴식 타이머" else if (now.timed) "운동 시간" else "휴식", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = Gutter, end = Gutter, top = 0.5.rem, bottom = 1.5.rem),
        ) {
            if (now == null || now.status == TimerStatus.Ready) {
                IdleTimer(
                    picked ?: now?.initialSec ?: settings.restSec,
                    onPick = { viewModel.pickedSec.value = it },
                    onStart = { viewModel.request(Start.Timer(it)) },
                )
            } else {
                ActiveTimer(
                    now, permissions, controller, viewModel.session::adjustTimer,
                    onReset = {
                        viewModel.pickedSec.value = now.initialSec
                        controller.reset()
                    },
                    onEnd = {
                        if (now.timed) viewModel.session.stopByButton() else controller.end()
                        if (now.rest != null) onBack()
                    },
                    onSmallWindow = phone.openSmallWindow,
                )
                PhoneNotice(viewModel, phone, onSettings, Modifier.padding(top = 0.75.rem))
            }
        }
    }
}

@Composable
private fun ColumnScope.IdleTimer(sec: Int, onPick: (Int) -> Unit, onStart: (Int) -> Unit) {
    val colors = LocalColors.current
    val focus = LocalFocusManager.current
    var min by rememberSaveable(sec) { mutableStateOf("${sec / 60}") }
    var second by rememberSaveable(sec) { mutableStateOf("${sec % 60}") }
    var error by rememberSaveable { mutableStateOf(false) }
    val submit = {
        val value = parseDuration(min, second)
        error = value == null
        if (value != null) {
            focus.clearFocus()
            onStart(value)
        }
    }

    Face("대기 중", clockText(sec), colors.restSoft, colors.ink)
    Spacer(Modifier.height(1.rem))
    RestPresets(
        {
            error = false
            min = "${it / 60}"
            second = "${it % 60}"
            onPick(it)
        },
        selected = sec,
    )
    DurationFields(min, { min = it }, second, { second = it }, error, submit)
    Spacer(Modifier.height(1.25.rem))
    SetiveButton(
        "시작", submit, Modifier.fillMaxWidth(),
        icon = SetiveIcon.Play, filledIcon = true, size = 1.125, minHeight = 3.75.rem,
    )
}

@Composable
private fun ActiveTimer(
    timer: RestTimer,
    permissions: TimerPermissions,
    controller: TimerController,
    onAdjust: (Int) -> Unit,
    onReset: () -> Unit,
    onEnd: () -> Unit,
    onSmallWindow: () -> Unit,
) {
    val colors = LocalColors.current
    val now = rememberNow(timer, controller::now)
    val paused = timer.status == TimerStatus.Paused
    val over = timer.status == TimerStatus.Over
    val preparing = timer.isPreparing(now)
    val tiny = LocalFit.current == Fit.Tiny

    Face(
        label = if (over) timer.endedText else if (paused) "멈춤" else if (timer.timed) timer.phaseName(now) else timer.rest?.title ?: "휴식 중",
        time = clockText(timer.shownSec(now)),
        background = if (paused || over) colors.surface else if (preparing) colors.prepare else if (timer.timed) colors.cta else colors.rest,
        content = if (paused || over) colors.ink else if (preparing) colors.onPrepare else if (timer.timed) colors.onCta else colors.onRest,
        icon = if (over) SetiveIcon.Check else if (paused) SetiveIcon.Pause else null,
    ) {
        TimerBlocks(
            timerBlocks(timer.spanSec, timer.leftMs(now)),
            on = if (paused || over) colors.control else if (preparing) colors.onPrepare else if (timer.timed) colors.onCta else colors.onRest,
            off = if (paused || over) colors.line else if (preparing) colors.prepareOff else if (timer.timed) colors.ctaOff else colors.restOff,
            modifier = Modifier.padding(top = 1.rem).fillMaxWidth().height(2.5.rem),
        )
    }

    if (timer.isLive) {
        val narrow = if (tiny) PaddingValues(0.25.rem, 0.5.rem) else PaddingValues(0.625.rem, 0.5.rem)
        val minus = @Composable { m: Modifier ->
            SetiveButton("−15초", { onAdjust(-RestTimer.STEP_SEC) }, m, ButtonKind.Text, size = 1.0625, minHeight = 3.75.rem, padding = narrow, description = "15초 줄이기")
        }
        val plus = @Composable { m: Modifier ->
            SetiveButton("+15초", { onAdjust(RestTimer.STEP_SEC) }, m, ButtonKind.Text, size = 1.0625, minHeight = 3.75.rem, padding = narrow, description = "15초 늘리기")
        }
        val toggle = @Composable { m: Modifier ->
            SetiveButton(
                if (paused) "재개" else "일시정지", { if (paused) controller.resume() else controller.pause() }, m,
                icon = if (paused) SetiveIcon.Play else SetiveIcon.Pause, filledIcon = paused,
                size = 1.0625, minHeight = 3.75.rem, padding = narrow,
            )
        }
        Column(Modifier.padding(top = 0.875.rem), verticalArrangement = Arrangement.spacedBy(0.5.rem)) {
            if (tiny) toggle(Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
                minus(Modifier.weight(1f))
                if (!tiny) toggle(Modifier.weight(1.4f))
                plus(Modifier.weight(1f))
            }
        }
    }

    // 끝나는 순간 버튼이 위로 올라오므로, ±15초를 누르려던 손가락이 다른 버튼을 누르지 않게 잠깐 막음
    var settled by remember(over) { mutableStateOf(!over) }
    LaunchedEffect(over) {
        delay(600)
        settled = true
    }
    val rest = if (timer.timed) listOf("처음부터" to controller::restart, "그만하기" to onEnd) else listOf(
        "초기화" to onReset,
        "재시작" to controller::restart,
        (if (over) "닫기" else if (timer.rest == null) "종료" else "건너뛰기") to onEnd,
    )
    val small = PaddingValues(0.25.rem, 0.5.rem)
    if (tiny) {
        Column(Modifier.padding(top = 0.5.rem), verticalArrangement = Arrangement.spacedBy(0.5.rem)) {
            rest.forEach { (label, act) -> SetiveButton(label, { if (settled) act() }, Modifier.fillMaxWidth(), ButtonKind.Text, minHeight = 48.fixed, padding = small) }
        }
    } else {
        Row(Modifier.padding(top = 0.5.rem), horizontalArrangement = Arrangement.spacedBy(0.5.rem)) {
            rest.forEach { (label, act) -> SetiveButton(label, { if (settled) act() }, Modifier.weight(1f), ButtonKind.Text, padding = small) }
        }
    }
    Txt("처음 설정 ${durationText(timer.initialSec)}", textStyle(0.875), Modifier.padding(top = 0.75.rem), color = colors.ink2)
    if (timer.isLive && permissions.window) {
        SetiveButton(
            "작은 창으로 보기", onSmallWindow, Modifier.padding(top = 0.5.rem).outdent(end = 0.rem, start = 0.625.rem),
            ButtonKind.Text, icon = SetiveIcon.Pip,
        )
    }
}

/** 상태, 큰 시간, 구간 막대가 들어가는 면 */
@Composable
private fun Face(
    label: String,
    time: String,
    background: Color,
    content: Color,
    icon: SetiveIcon? = null,
    extra: @Composable () -> Unit = {},
) {
    val fit = LocalFit.current
    BoxWithConstraints {
        val maxWidth = with(LocalDensity.current) { constraints.maxWidth.toDp() }
        // 프로토타입: 7.25rem, 좁으면 5rem, 아주 좁으면 화면 폭의 22%
        val size = when (fit) {
            Fit.Wide -> 7.25
            Fit.Compact, Fit.Narrow -> 5.0
            Fit.Tiny -> (maxWidth + 2.25.rem).value * 0.22 / 16
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.large.fixed)).background(background)
                .then(if (fit == Fit.Tiny) Modifier.padding(0.75.rem) else Modifier.padding(1.25.rem, 1.25.rem, 1.25.rem, 1.5.rem)),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) Icon(icon, content)
                Txt(label, textStyle(1.0, 700, 1.3), color = content)
            }
            Txt(time, textStyle(size, 700, 0.95, number = true, spacing = -0.03), color = content, maxLines = 1)
            extra()
        }
    }
}
