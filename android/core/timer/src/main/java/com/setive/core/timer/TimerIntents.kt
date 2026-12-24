package com.setive.core.timer

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

enum class TimerAction { Pause, Resume, Plus, Minus, End, NotificationDismissed, Expire }

/** 알림, 작은 창, 알람이 함께 쓰는 조작 신호. 타이머 번호를 넣어 지난 타이머의 신호를 무시하게 함 */
object TimerIntents {
    private const val EXTRA_ID = "timer_id"

    fun broadcast(context: Context, action: TimerAction, timerId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            action.ordinal,
            intent(context, action).putExtra(EXTRA_ID, timerId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** 앱의 첫 화면. 이미 열려 있으면 그 화면으로 돌아감 */
    fun openApp(context: Context): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 100, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

    internal fun read(intent: Intent): Pair<TimerAction, Long>? {
        val action = TimerAction.entries.find { it.name == intent.action?.substringAfterLast('.') } ?: return null
        return action to intent.getLongExtra(EXTRA_ID, -1)
    }

    private fun intent(context: Context, action: TimerAction) =
        Intent(context, TimerReceiver::class.java).setAction("com.setive.timer.${action.name}")
}
