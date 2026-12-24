package com.setive.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.FieldLabel
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.Notice
import com.setive.core.designsystem.NumberInput
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.RestPresets
import com.setive.core.designsystem.Screen
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.Snackbar
import com.setive.core.designsystem.TimerBlocks
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.clockText
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.timer.parseDuration
import com.setive.core.domain.timer.timerBlocks
import kotlinx.coroutines.delay

data class TimerPermissions(
    val notification: Boolean = true,
    /** 알림 권한을 아직 물어보지 않음 */
    val canAskNotification: Boolean = false,
    val exactAlarm: Boolean = true,
    val window: Boolean = true,
)

@Composable
fun TimerScreen(
    timer: RestTimer?,
    options: TimerOptions,
    permissions: TimerPermissions,
    controller: TimerController,
    onBack: () -> Unit,
    onAskNotification: (allow: Boolean, then: () -> Unit) -> Unit,
    onNotificationSettings: () -> Unit,
    onAlarmSettings: () -> Unit,
    onSmallWindow: () -> Unit,
) {
    var picked by rememberSaveable { mutableIntStateOf(RestTimer.DEFAULT_SEC) }
    var asking by rememberSaveable { mutableStateOf(false) }
    var startAfterAsk by rememberSaveable { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    // 초기화한 상태로 앱을 다시 열어도 처음 설정값을 보여 줌
    LaunchedEffect(timer?.id, timer?.status) {
        if (timer?.status == TimerStatus.Ready) picked = timer.initialSec
    }

    fun start(sec: Int) {
        if (permissions.canAskNotification) {
            startAfterAsk = sec
            asking = true
        } else {
            controller.start(sec)
        }
    }

    fun answer(allow: Boolean) {
        val sec = startAfterAsk
        asking = false
        startAfterAsk = 0
        onAskNotification(allow) { if (sec > 0) controller.start(sec) }
    }

    Screen(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            TopBar("휴식 타이머", onBack)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(start = 1.125.rem, end = 1.125.rem, top = 0.5.rem, bottom = 1.5.rem),
            ) {
                if (timer == null || timer.status == TimerStatus.Ready) {
                    IdleTimer(picked, onPick = { picked = it }, onStart = ::start)
                } else {
                    ActiveTimer(
                        timer, permissions, controller,
                        onReset = {
                            picked = timer.initialSec
                            controller.reset()
                        },
                        onSmallWindow = onSmallWindow,
                    )
                }
                if (timer != null && timer.status != TimerStatus.Ready) {
                    TimerNotice(
                        timer, options, permissions,
                        onNotification = { if (permissions.canAskNotification) asking = true else onNotificationSettings() },
                        onAlarm = onAlarmSettings,
                        onWindow = { on ->
                            controller.updateOptions { it.copy(autoWindow = on, windowHintSeen = true) }
                            if (on) message = "다른 앱을 열면 작은 창이 열립니다"
                        },
                    )
                }
            }
        }
        message?.let { text ->
            LaunchedEffect(text) {
                delay(4000)
                message = null
            }
            Snackbar(text, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(0.75.rem))
        }
        if (asking) {
            BackHandler { asking = false; startAfterAsk = 0 }
            BottomSheet(
                "휴식 시간을 알림으로 표시하시겠습니까?",
                onDismiss = { asking = false; startAfterAsk = 0 },
                body = "다른 앱에서도 남은 시간을 보고 조작할 수 있습니다.",
            ) {
                SheetActions {
                    SetiveButton("알림 켜기", { answer(true) }, Modifier.fillMaxWidth())
                    SetiveButton("나중에", { answer(false) }, Modifier.fillMaxWidth(), ButtonKind.Text)
                }
            }
        }
    }
}

@Composable
private fun IdleTimer(sec: Int, onPick: (Int) -> Unit, onStart: (Int) -> Unit) {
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
    Spacer(Modifier.height(1.rem))
    FieldLabel("직접 입력")
    Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
        NumberInput(min, { min = it }, "분", onDone = submit)
        Txt("분", textStyle())
        NumberInput(second, { second = it }, "초", onDone = submit)
        Txt("초", textStyle())
    }
    if (error) ErrorText("1초부터 60분까지 입력할 수 있습니다", Modifier.padding(top = 0.5.rem))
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
    onReset: () -> Unit,
    onSmallWindow: () -> Unit,
) {
    val colors = LocalColors.current
    val now = rememberNow(timer, controller::now)
    val paused = timer.status == TimerStatus.Paused
    val over = timer.status == TimerStatus.Over
    val tiny = LocalFit.current == Fit.Tiny

    Face(
        label = if (over) "휴식 끝" else if (paused) "멈춤" else "휴식 중",
        time = clockText(timer.leftSec(now)),
        background = if (paused || over) colors.surface else colors.rest,
        content = if (paused || over) colors.ink else colors.onRest,
        icon = if (over) SetiveIcon.Check else if (paused) SetiveIcon.Pause else null,
    ) {
        TimerBlocks(
            timerBlocks(timer.spanSec, timer.leftMs(now)),
            on = if (paused || over) colors.control else colors.onRest,
            off = if (paused || over) colors.line else colors.restOff,
            modifier = Modifier.padding(top = 1.rem).fillMaxWidth().height(2.5.rem),
        )
    }

    if (timer.isLive) {
        val narrow = if (tiny) PaddingValues(0.25.rem, 0.5.rem) else PaddingValues(0.625.rem, 0.5.rem)
        val minus = @Composable { m: Modifier ->
            SetiveButton("−15초", { controller.adjust(-RestTimer.STEP_SEC) }, m, ButtonKind.Text, size = 1.0625, minHeight = 3.75.rem, padding = narrow, description = "15초 줄이기")
        }
        val plus = @Composable { m: Modifier ->
            SetiveButton("+15초", { controller.adjust(RestTimer.STEP_SEC) }, m, ButtonKind.Text, size = 1.0625, minHeight = 3.75.rem, padding = narrow, description = "15초 늘리기")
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
    val rest = listOf(
        "초기화" to onReset,
        "재시작" to controller::restart,
        (if (over) "닫기" else "종료") to controller::end,
    )
    val small = PaddingValues(0.25.rem, 0.5.rem)
    if (tiny) {
        Column(Modifier.padding(top = 0.5.rem), verticalArrangement = Arrangement.spacedBy(0.5.rem)) {
            rest.forEach { (label, act) -> SetiveButton(label, { if (settled) act() }, Modifier.fillMaxWidth(), ButtonKind.Text, padding = small) }
        }
    } else {
        Row(Modifier.padding(top = 0.5.rem), horizontalArrangement = Arrangement.spacedBy(0.5.rem)) {
            rest.forEach { (label, act) -> SetiveButton(label, { if (settled) act() }, Modifier.weight(1f), ButtonKind.Text, padding = small) }
        }
    }
    Txt("처음 설정 ${durationText(timer.initialSec)}", textStyle(0.875), Modifier.padding(top = 0.75.rem), color = colors.ink2)
    if (timer.isLive && permissions.window) {
        SetiveButton(
            "작은 창으로 보기", onSmallWindow, Modifier.padding(top = 0.5.rem).offset(x = (-0.625).rem),
            ButtonKind.Text, icon = SetiveIcon.Pip,
        )
    }
}

@Composable
private fun TimerNotice(
    timer: RestTimer,
    options: TimerOptions,
    permissions: TimerPermissions,
    onNotification: () -> Unit,
    onAlarm: () -> Unit,
    onWindow: (Boolean) -> Unit,
) {
    var hideNotification by rememberSaveable { mutableStateOf(false) }
    var hideAlarm by rememberSaveable { mutableStateOf(false) }
    val modifier = Modifier.padding(top = 0.75.rem)
    when {
        !permissions.notification && !hideNotification ->
            Notice("알림이 꺼져 있습니다", "다른 앱에서 남은 시간을 볼 수 없습니다.", "허용", onNotification, modifier, onClose = { hideNotification = true })
        !permissions.exactAlarm && !hideAlarm ->
            Notice("종료 알림이 늦을 수 있습니다", "정시 알림을 허용하면 제시간에 알립니다.", "허용", onAlarm, modifier, onClose = { hideAlarm = true })
        permissions.window && timer.isLive && !options.autoWindow && !options.windowHintSeen ->
            Notice("작은 창으로도 볼 수 있습니다", "다른 앱 위에 남은 시간을 띄웁니다.", "켜기", { onWindow(true) }, modifier, onClose = { onWindow(false) })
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

/** 화면이 보이고 타이머가 흐르는 동안만 시각을 갱신 */
@Composable
fun rememberNow(timer: RestTimer, clock: () -> Long): Long {
    var now by remember(timer) { mutableLongStateOf(clock()) }
    if (timer.status == TimerStatus.Running) {
        LaunchedEffect(timer) {
            while (true) {
                delay(100)
                now = clock()
            }
        }
    }
    return now
}
