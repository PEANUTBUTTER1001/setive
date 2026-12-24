package com.setive.core.timer

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.clockText
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class TimerNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)
    private val vibration = longArrayOf(0, 200, 100, 200)

    init {
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(ONGOING, text(R.string.timer_channel_ongoing), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = text(R.string.timer_channel_ongoing_desc)
                    setSound(null, null)
                    setShowBadge(false)
                },
                NotificationChannel(END, text(R.string.timer_channel_end), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = text(R.string.timer_channel_end_desc)
                    vibrationPattern = vibration
                    enableVibration(true)
                },
            ),
        )
    }

    /** 알림 권한과 진행 알림 채널이 모두 켜져 있는지 */
    val isOn: Boolean
        get() = isAllowed && manager.getNotificationChannelCompat(ONGOING)?.importance != NotificationManagerCompat.IMPORTANCE_NONE

    private val isAllowed: Boolean
        get() = manager.areNotificationsEnabled() && (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            )

    @SuppressLint("MissingPermission")
    fun showOngoing(timer: RestTimer, now: Long) {
        if (!isAllowed) return
        val running = timer.status == TimerStatus.Running
        val left = timer.leftMs(now)
        val builder = NotificationCompat.Builder(context, ONGOING)
            .setSmallIcon(R.drawable.timer_ic_timer)
            .setContentTitle(if (running) name(timer) else context.getString(R.string.timer_paused, name(timer)))
            .setContentIntent(TimerIntents.openApp(context, timer))
            .setDeleteIntent(TimerIntents.broadcast(context, TimerAction.NotificationDismissed, timer.id))
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setRequestPromotedOngoing(true)
        if (running) {
            builder.setWhen(System.currentTimeMillis() + left)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                // 종료 알람이 늦어져도 0초 아래로 내려간 알림이 남지 않게 함
                .setTimeoutAfter(left.coerceAtLeast(1))
                .addAction(action(TimerAction.Pause, timer, R.drawable.timer_ic_pause, R.string.timer_pause))
        } else {
            val leftText = clockText(timer.leftSec(now))
            builder.setShowWhen(false)
                .setContentText(context.getString(R.string.timer_left, leftText))
                .setShortCriticalText(leftText)
                // 일부 버전은 값을 비우면 실행 중에 걸어 둔 시간 제한이 남으므로 길게 덮어씀
                .setTimeoutAfter(PAUSED_TIMEOUT_MS)
                .addAction(action(TimerAction.Resume, timer, R.drawable.timer_ic_play, R.string.timer_resume))
        }
        builder.addAction(action(TimerAction.Plus, timer, R.drawable.timer_ic_plus15, R.string.timer_plus))
            .addAction(action(TimerAction.End, timer, R.drawable.timer_ic_skip, if (timer.rest == null) R.string.timer_end else R.string.timer_end_rest))
        manager.notify(ONGOING_ID, builder.build())
    }

    fun cancelOngoing() = manager.cancel(ONGOING_ID)

    @SuppressLint("MissingPermission")
    fun showEnded(timer: RestTimer) {
        if (!isAllowed) return
        manager.notify(
            END_ID,
            NotificationCompat.Builder(context, END)
                .setSmallIcon(R.drawable.timer_ic_timer)
                .setContentTitle(text(R.string.timer_over))
                .setContentText(timer.rest?.next ?: text(R.string.timer_name))
                .setContentIntent(TimerIntents.openApp(context, timer))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .build(),
        )
    }

    fun cancelEnded() = manager.cancel(END_ID)

    /** 앱 화면을 보고 있을 때의 종료 신호. 휴대폰의 무음·진동 설정을 따르고 음악은 멈추지 않음 */
    @SuppressLint("MissingPermission")
    fun signalInApp() {
        val mode = context.getSystemService(AudioManager::class.java).ringerMode
        if (mode == AudioManager.RINGER_MODE_SILENT) return
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build()
        if (mode == AudioManager.RINGER_MODE_NORMAL) {
            RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.apply {
                audioAttributes = attributes
                play()
            }
        }
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)?.vibrate(VibrationEffect.createWaveform(vibration, -1), attributes)
    }

    private fun name(timer: RestTimer) = timer.rest?.title ?: text(R.string.timer_name)

    private fun action(action: TimerAction, timer: RestTimer, @DrawableRes icon: Int, @StringRes label: Int) =
        NotificationCompat.Action.Builder(icon, text(label), TimerIntents.broadcast(context, action, timer.id)).build()

    private fun text(@StringRes id: Int) = context.getString(id)

    private companion object {
        const val ONGOING = "rest_ongoing"
        const val END = "rest_end"
        const val ONGOING_ID = 1
        const val END_ID = 2
        const val PAUSED_TIMEOUT_MS = 24 * 60 * 60 * 1000L
    }
}
