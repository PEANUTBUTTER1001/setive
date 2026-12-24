package com.setive.feature.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.Notice
import com.setive.core.domain.Messages
import com.setive.core.domain.workout.LoadProblem
import com.setive.core.domain.workout.RecordStore
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private enum class PhoneHint { Notification, Alarm, Window }

@Composable
private fun phoneHint(viewModel: WorkoutViewModel): PhoneHint? {
    val timer by viewModel.timer.timer.collectAsStateWithLifecycle()
    val options by viewModel.timer.options.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val closed by viewModel.closedHints.collectAsStateWithLifecycle()
    return when {
        !permissions.notification && Hint.Notification !in closed -> PhoneHint.Notification
        !permissions.exactAlarm && Hint.Alarm !in closed -> PhoneHint.Alarm
        permissions.window && timer?.isLive == true && !options.autoWindow && !options.windowHintSeen -> PhoneHint.Window
        else -> null
    }
}

@Composable
internal fun hasPhoneNotice(viewModel: WorkoutViewModel) = phoneHint(viewModel) != null

/** 휴식 시간을 제대로 알릴 수 없거나 작은 창을 쓸 수 있을 때의 안내. 한 번에 하나 */
@Composable
internal fun PhoneNotice(
    viewModel: WorkoutViewModel,
    phone: PhoneActions,
    /** 설정 화면의 알림 묶음을 엶 */
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    fun close(hint: Hint) = viewModel.closedHints.update { it + hint }
    fun window(on: Boolean) = viewModel.timer.updateOptions { it.copy(autoWindow = on, windowHintSeen = true) }
    when (phoneHint(viewModel)) {
        PhoneHint.Notification -> Notice(
            "알림이 꺼져 있습니다", "다른 앱에서 남은 시간을 볼 수 없습니다.", "허용",
            { if (permissions.canAskNotification) viewModel.askNotification() else phone.openNotificationSettings() },
            modifier, onOpen = onSettings, onClose = { close(Hint.Notification) },
        )
        PhoneHint.Alarm -> Notice(
            "종료 알림이 늦을 수 있습니다", "정시 알림을 허용하면 제시간에 알립니다.", "허용",
            phone.openAlarmSettings, modifier, onOpen = onSettings, onClose = { close(Hint.Alarm) },
        )
        PhoneHint.Window -> Notice(
            "작은 창으로도 볼 수 있습니다", "다른 앱 위에 남은 시간을 띄웁니다.", "켜기",
            {
                window(true)
                viewModel.messages.show("다른 앱을 열면 작은 창이 열립니다")
            },
            modifier, onOpen = onSettings, onClose = { window(false) },
        )
        null -> Unit
    }
}

/** 방금 바꾼 내용을 저장하지 못했을 때 */
@Composable
fun SaveNotice(store: RecordStore, messages: Messages, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    Notice(
        "저장 공간이 부족합니다", "방금 바꾼 내용이 저장되지 않았습니다.", "다시 저장",
        { scope.launch { if (store.retrySave()) messages.show("저장했습니다") } }, modifier, bad = true,
    )
}

/** 기록 파일을 읽지 못했을 때 */
@Composable
fun LoadNotice(problem: LoadProblem, store: RecordStore, messages: Messages, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val damaged = problem == LoadProblem.Damaged
    Notice(
        "기록을 불러오지 못했습니다",
        if (damaged) "읽지 못한 기록은 지우지 않고 따로 보관했습니다." else "다른 기능은 그대로 쓸 수 있습니다.",
        "다시 시도",
        { scope.launch { messages.show(if (store.retryLoad()) "기록을 불러왔습니다" else "아직 불러올 수 없습니다") } },
        modifier, bad = true, onClose = if (damaged) store::closeProblem else null,
    )
}
