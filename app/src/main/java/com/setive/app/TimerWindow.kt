package com.setive.app

import android.app.AppOpsManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Process
import android.util.Rational
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.timer.R
import com.setive.core.timer.TimerAction
import com.setive.core.timer.TimerIntents

/** 작은 창(PiP)의 크기 비율과 조작 버튼 */
object TimerWindow {
    /** 기기가 지원하고 시스템 설정에서 막지 않았는지 */
    fun isAllowed(context: Context): Boolean {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return false
        val ops = context.getSystemService(AppOpsManager::class.java)
        val op = AppOpsManager.OPSTR_PICTURE_IN_PICTURE
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(op, Process.myUid(), context.packageName)
        } else {
            ops.checkOpNoThrow(op, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun params(context: Context, timer: RestTimer?, autoEnter: Boolean): PictureInPictureParams =
        PictureInPictureParams.Builder()
            .setAspectRatio(Rational(200, 118))
            .setActions(timer?.takeIf { it.isLive }?.let { actions(context, it) }.orEmpty())
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setAutoEnterEnabled(autoEnter)
                    setSeamlessResizeEnabled(false)
                }
            }
            .build()

    private fun actions(context: Context, timer: RestTimer): List<RemoteAction> {
        fun action(action: TimerAction, icon: Int, label: Int): RemoteAction {
            val text = context.getString(label)
            val intent: PendingIntent = TimerIntents.broadcast(context, action, timer.id)
            return RemoteAction(Icon.createWithResource(context, icon), text, text, intent)
        }
        val plus = action(TimerAction.Plus, R.drawable.timer_ic_plus15, R.string.timer_plus)
        return if (timer.status == TimerStatus.Running) {
            listOfNotNull(
                action(TimerAction.Pause, R.drawable.timer_ic_pause, R.string.timer_pause),
                plus,
                if (timer.timed) null else action(TimerAction.End, R.drawable.timer_ic_skip, if (timer.rest == null) R.string.timer_end else R.string.timer_end_rest),
            )
        } else {
            listOf(
                action(TimerAction.Minus, R.drawable.timer_ic_minus15, R.string.timer_minus),
                action(TimerAction.Resume, R.drawable.timer_ic_play, R.string.timer_resume),
                plus,
            )
        }
    }
}
