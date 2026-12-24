package com.setive.feature.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.stopwatchText
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.delay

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

/** 운동을 시작한 뒤 흐른 시간. 1초마다 바뀜 */
@Composable
internal fun elapsedText(startAt: Long, clock: Clock): String {
    var text by remember(startAt) { mutableStateOf(stopwatchText(clock.millis() - startAt)) }
    LaunchedEffect(startAt) {
        while (true) {
            val passed = clock.millis() - startAt
            text = stopwatchText(passed)
            delay(1000 - passed.mod(1000L))
        }
    }
    return text
}

/** 오늘. 앱을 열어 둔 채 날이 바뀌면 돌아왔을 때 다시 계산 */
@Composable
internal fun rememberToday(clock: Clock): LocalDate {
    var today by remember { mutableStateOf(dayOf(clock.millis())) }
    LifecycleResumeEffect(Unit) {
        today = dayOf(clock.millis())
        onPauseOrDispose { }
    }
    return today
}
