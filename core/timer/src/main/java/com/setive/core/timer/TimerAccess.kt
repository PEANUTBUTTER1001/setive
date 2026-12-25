package com.setive.core.timer

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 타이머가 앱 밖에서 제대로 작동하는 데 필요한 권한의 상태와 설정 화면 */
class TimerAccess @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarm: TimerAlarm,
    private val notifier: TimerNotifier,
) {
    val isNotificationAllowed get() = notifier.isAllowed
    val canNotify get() = notifier.isOn
    val canNotifyEnd get() = notifier.isEndOn
    val canAlarmOnTime get() = alarm.isExact

    fun notificationSettings() =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

    fun alarmSettings(): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
        } else {
            notificationSettings()
        }
}
