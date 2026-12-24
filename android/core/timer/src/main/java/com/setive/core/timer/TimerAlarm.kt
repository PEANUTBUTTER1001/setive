package com.setive.core.timer

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import com.setive.core.domain.timer.RestTimer
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 앱이 화면에 없어도 종료 시각에 깨어나도록 예약 */
class TimerAlarm @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager = context.getSystemService(AlarmManager::class.java)

    val isExact get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    fun schedule(timer: RestTimer, now: Long) {
        val fire = TimerIntents.broadcast(context, TimerAction.Expire, timer.id)
        if (isExact) {
            // 절전 중에도 제시간에 울리는 방식. 시계 시각을 쓰므로 시계가 바뀌면 다시 예약함
            val wallEndAt = System.currentTimeMillis() + timer.leftMs(now)
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(wallEndAt, TimerIntents.openApp(context, timer)), fire)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, timer.endAt, fire)
        }
    }

    fun cancel(timer: RestTimer) = manager.cancel(TimerIntents.broadcast(context, TimerAction.Expire, timer.id))
}
