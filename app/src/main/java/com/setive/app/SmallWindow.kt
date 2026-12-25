package com.setive.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.TimerBlocks
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.clockText
import com.setive.core.domain.timer.timerBlocks
import com.setive.feature.workout.endedText
import com.setive.feature.workout.phaseName
import com.setive.feature.workout.rememberNow

/** 작은 창 안의 내용. 200×118 기준으로 그리고 실제 창 크기에 맞춰 통째로 늘리거나 줄임 */
@Composable
fun SmallWindow(timer: RestTimer?, clock: () -> Long) {
    if (timer == null) return
    val colors = LocalColors.current
    val now = rememberNow(timer, clock)
    val running = timer.status == TimerStatus.Running
    val ink = if (running && !timer.timed) colors.onRest else Color.White
    val back = if (!running) Color(0xFF20262C) else if (timer.isPreparing(now)) colors.prepare else if (timer.timed) Color(0xFF2350E8) else colors.rest
    BoxWithConstraints(Modifier.fillMaxSize().background(back)) {
        val scale = constraints.maxWidth / 200f
        CompositionLocalProvider(LocalDensity provides Density(scale, 1f)) {
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
                Txt(if (timer.status == TimerStatus.Over) timer.endedText else timer.phaseName(now), textStyle(0.75, 700, 1.2), color = ink, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Txt(clockText(timer.shownSec(now)), textStyle(3.125, 700, 1.0, number = true, spacing = -0.03), color = ink, maxLines = 1)
                TimerBlocks(
                    timerBlocks(timer.spanSec, timer.leftMs(now)),
                    on = ink,
                    off = if (!running) Color(0x40FFFFFF) else if (timer.timed) Color(0x47FFFFFF) else colors.restOff,
                    modifier = Modifier.padding(top = 4.dp).fillMaxWidth().height(8.dp),
                    gap = 3.dp,
                    radius = 1.dp,
                )
            }
        }
    }
}
