package com.setive.core.timer

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.setive.core.domain.timer.RestTimer

enum class TimerAction { Pause, Resume, Plus, Minus, End, NotificationDismissed, Expire }

/** 알림, 작은 창, 알람이 함께 쓰는 조작 신호. 타이머 번호를 넣어 지난 타이머의 신호를 무시하게 함 */
object TimerIntents {
    private const val EXTRA_ID = "timer_id"
    private const val EXTRA_REST = "opens_rest"

    fun broadcast(context: Context, action: TimerAction, timerId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            action.ordinal,
            intent(context, action).putExtra(EXTRA_ID, timerId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** 앱을 열고 세트 휴식이면 진행 중인 운동, 아니면 타이머 화면으로 이동 */
    fun openApp(context: Context, timer: RestTimer): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            val rest = timer.rest != null
            it.putExtra(EXTRA_REST, rest)
            PendingIntent.getActivity(context, if (rest) 101 else 100, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

    /** 알림을 눌러 열었으면 세트 휴식인지, 아니면 null */
    fun opensRest(intent: Intent): Boolean? =
        if (intent.hasExtra(EXTRA_REST)) intent.getBooleanExtra(EXTRA_REST, false) else null

    internal fun read(intent: Intent): Pair<TimerAction, Long>? {
        val action = TimerAction.entries.find { it.name == intent.action?.substringAfterLast('.') } ?: return null
        return action to intent.getLongExtra(EXTRA_ID, -1)
    }

    private fun intent(context: Context, action: TimerAction) =
        Intent(context, TimerReceiver::class.java).setAction("com.setive.timer.${action.name}")
}
