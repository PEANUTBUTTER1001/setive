package com.setive.core.domain.timer

/** 휴대폰 설정에서 허용된 기능 */
data class TimerPermissions(
    /** 앱의 알림이 허용됨 */
    val notificationAllowed: Boolean = true,
    /** 남은 시간 알림을 띄울 수 있음 */
    val notification: Boolean = notificationAllowed,
    /** 휴식·운동 시간 종료 알림을 띄울 수 있음 */
    val endNotification: Boolean = notificationAllowed,
    /** 알림 권한을 아직 물어보지 않음 */
    val canAskNotification: Boolean = false,
    val exactAlarm: Boolean = true,
    val window: Boolean = true,
)
