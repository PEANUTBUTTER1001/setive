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
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.clockText
import com.setive.core.domain.timer.durationText
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class TimerNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)
    private val system = context.getSystemService(NotificationManager::class.java)
    private val vibration = longArrayOf(0, 200, 100, 200)

    init {
        system.createNotificationChannel(
            NotificationChannel(ONGOING, text(R.string.timer_channel_ongoing), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = text(R.string.timer_channel_ongoing_desc)
                setSound(null, null)
                setShowBadge(false)
            },
        )
    }

    /**
     * 종료 알림의 소리와 진동을 설정에 맞춤. 만든 채널의 소리는 앱이 바꿀 수 없어 조합마다 따로 두고, 쓰는 것 하나만 남김.
     * 휴대폰 설정에서 낮추거나 끈 중요도는 새 채널에도 이어받음
     */
    fun setSignal(options: TimerOptions) {
        val name = endChannel(options)
        val old = endChannels()
        if (old.map { it.id.substringBefore(AGAIN) } == listOf(name)) {
            // 이미 있는 채널은 이름과 설명만 바뀜
            return create(old.single().id, old.single().importance, options)
        }
        val importance = old.minOfOrNull { it.importance } ?: NotificationManager.IMPORTANCE_HIGH
        // 지웠던 채널을 같은 이름으로 만들면 예전에 켜거나 끈 상태까지 되살아나고 앱이 바꿀 수 없음. 이어받을 값과 다르면 새 이름을 씀
        val id = (0..MOST_AGAIN).map { if (it == 0) name else "$name$AGAIN$it" }.first { id ->
            create(id, importance, options)
            val fits = system.getNotificationChannel(id)?.importance == importance || id.endsWith("$AGAIN$MOST_AGAIN")
            if (!fits) system.deleteNotificationChannel(id)
            fits
        }
        old.filter { it.id != id }.forEach { system.deleteNotificationChannel(it.id) }
    }

    private fun endChannels() = system.notificationChannels.filter { it.id.startsWith(END) }

    private fun create(id: String, importance: Int, options: TimerOptions) =
        system.createNotificationChannel(
            NotificationChannel(id, text(R.string.timer_channel_end), importance).apply {
                description = text(R.string.timer_channel_end_desc)
                if (!options.sound) setSound(null, null)
                if (options.vibration) vibrationPattern = this@TimerNotifier.vibration
                enableVibration(options.vibration)
            },
        )

    private fun endChannel(options: TimerOptions) =
        END + (if (options.sound) "" else "_no_sound") + if (options.vibration) "" else "_no_vibration"

    /** 알림 권한과 진행 알림 채널이 모두 켜져 있는지 */
    val isOn: Boolean
        get() = isAllowed && manager.getNotificationChannelCompat(ONGOING)?.importance != NotificationManagerCompat.IMPORTANCE_NONE

    /** 알림 권한과 종료 알림 채널이 모두 켜져 있는지 */
    val isEndOn: Boolean
        get() = isAllowed && endChannels().none { it.importance == NotificationManager.IMPORTANCE_NONE }

    val isAllowed: Boolean
        get() = manager.areNotificationsEnabled() && (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            )

    @SuppressLint("MissingPermission")
    fun showOngoing(timer: RestTimer, now: Long) {
        if (!isAllowed) return
        val running = timer.status == TimerStatus.Running
        val preparing = timer.isPreparing(now)
        val left = timer.leftMs(now)
        // 준비 중이면 시작까지 남은 시간을 셈
        val shown = if (preparing) left - timer.spanSec * 1000L else left
        val builder = NotificationCompat.Builder(context, ONGOING)
            .setSmallIcon(R.drawable.timer_ic_timer)
            .setContentTitle(
                if (!running) context.getString(R.string.timer_paused, name(timer)) else if (preparing) context.getString(R.string.timer_preparing, name(timer)) else name(timer),
            )
            .setContentIntent(TimerIntents.openApp(context, timer))
            .setDeleteIntent(TimerIntents.broadcast(context, TimerAction.NotificationDismissed, timer.id))
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setRequestPromotedOngoing(true)
        if (running) {
            builder.setWhen(System.currentTimeMillis() + shown)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                // 종료 알람이 늦어져도 0초 아래로 내려간 알림이 남지 않게 함
                .setTimeoutAfter(left.coerceAtLeast(1))
                .addAction(action(TimerAction.Pause, timer, R.drawable.timer_ic_pause, R.string.timer_pause))
        } else {
            val leftText = clockText(timer.shownSec(now))
            builder.setShowWhen(false)
                .setContentText(context.getString(R.string.timer_left, leftText))
                .setShortCriticalText(leftText)
                // 일부 버전은 값을 비우면 실행 중에 걸어 둔 시간 제한이 남으므로 길게 덮어씀
                .setTimeoutAfter(PAUSED_TIMEOUT_MS)
                .addAction(action(TimerAction.Resume, timer, R.drawable.timer_ic_play, R.string.timer_resume))
        }
        builder.addAction(action(TimerAction.Plus, timer, R.drawable.timer_ic_plus15, R.string.timer_plus))
        // 재던 세트를 끝내는 일은 기록이 바뀌므로 앱 안에서만 함
        if (!timer.timed) builder.addAction(action(TimerAction.End, timer, R.drawable.timer_ic_skip, if (timer.rest == null) R.string.timer_end else R.string.timer_end_rest))
        manager.notify(ONGOING_ID, builder.build())
    }

    fun cancelOngoing() = manager.cancel(ONGOING_ID)

    @SuppressLint("MissingPermission")
    fun showEnded(timer: RestTimer, options: TimerOptions) {
        if (!isAllowed) return
        manager.notify(
            END_ID,
            NotificationCompat.Builder(context, endChannels().firstOrNull()?.id ?: endChannel(options))
                .setSmallIcon(R.drawable.timer_ic_timer)
                .setContentTitle(text(if (timer.timed) R.string.timer_over_timed else R.string.timer_over))
                .setContentText(if (timer.timed) "${name(timer)} · ${durationText(timer.spanSec)}" else timer.rest?.next ?: text(R.string.timer_name))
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
    fun signalInApp(options: TimerOptions) {
        val mode = context.getSystemService(AudioManager::class.java).ringerMode
        if (mode == AudioManager.RINGER_MODE_SILENT) return
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build()
        if (options.sound && mode == AudioManager.RINGER_MODE_NORMAL) {
            RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.apply {
                audioAttributes = attributes
                play()
            }
        }
        if (!options.vibration) return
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
        const val AGAIN = "#"
        const val MOST_AGAIN = 50
        const val ONGOING_ID = 1
        const val END_ID = 2
        const val PAUSED_TIMEOUT_MS = 24 * 60 * 60 * 1000L
    }
}
