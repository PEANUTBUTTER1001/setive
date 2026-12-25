package com.setive.core.data.timer

import android.content.Context
import android.provider.Settings
import androidx.core.content.edit
import com.setive.core.domain.timer.RestLabel
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.SavedTimer
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.TimerStorage
import com.setive.core.domain.timer.restore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 타이머 상태를 바뀔 때마다 바로 저장 */
class SavedTimerStorage @Inject constructor(@ApplicationContext private val context: Context) : TimerStorage {
    private val prefs = context.getSharedPreferences("timer", Context.MODE_PRIVATE)
    private val bootCount get() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    override fun load(now: Long, wallNow: Long): RestTimer? {
        val status = TimerStatus.entries.find { it.name == prefs.getString("status", null) } ?: return null
        val timer = RestTimer(
            id = prefs.getLong("id", 0),
            initialSec = prefs.getInt("initial", RestTimer.DEFAULT_SEC),
            spanSec = prefs.getInt("span", RestTimer.DEFAULT_SEC),
            status = status,
            endAt = prefs.getLong("endAt", 0),
            leftMs = prefs.getLong("left", 0),
            notificationDismissed = prefs.getBoolean("noteOff", false),
            windowDismissed = prefs.getBoolean("windowOff", false),
            // 값이 없으면 따로 켠 타이머
            rest = prefs.getString("restTitle", null)?.let {
                RestLabel(prefs.getString("restItem", null), prefs.getString("restSet", null), it, prefs.getString("restNext", null).orEmpty())
            },
            timed = prefs.getBoolean("timed", false),
            prepareSec = prefs.getInt("prepare", 0),
        )
        return SavedTimer(timer, prefs.getInt("boot", -1), prefs.getLong("wallEndAt", 0)).restore(bootCount, now, wallNow)
    }

    override fun save(timer: RestTimer?, now: Long, wallNow: Long) = prefs.edit(commit = true) {
        if (timer == null) {
            remove("status")
            return@edit
        }
        putLong("id", timer.id)
        putInt("initial", timer.initialSec)
        putInt("span", timer.spanSec)
        putString("status", timer.status.name)
        putLong("endAt", timer.endAt)
        putLong("left", timer.leftMs)
        putBoolean("noteOff", timer.notificationDismissed)
        putBoolean("windowOff", timer.windowDismissed)
        putInt("boot", bootCount)
        // 다 잰 세트는 완료하기 전에 휴대폰이 꺼져도 끝난 시각을 알 수 있게 함
        putLong("wallEndAt", wallNow + if (timer.awaitsFinish) timer.endAt - now else timer.leftMs(now))
        putBoolean("timed", timer.timed)
        putInt("prepare", timer.prepareSec)
        // null을 넣으면 그 항목이 지워짐
        putString("restTitle", timer.rest?.title)
        putString("restNext", timer.rest?.next)
        putString("restItem", timer.rest?.itemId)
        putString("restSet", timer.rest?.setId)
    }

    override fun loadOptions() = TimerOptions(
        autoWindow = prefs.getBoolean("autoWindow", false),
        windowHintSeen = prefs.getBoolean("windowHintSeen", false),
        notificationAsked = prefs.getBoolean("notificationAsked", false),
        sound = prefs.getBoolean("sound", true),
        vibration = prefs.getBoolean("vibration", true),
        prepareSec = prefs.getInt("prepareSec", RestTimer.PREPARE_SEC),
    )

    override fun saveOptions(options: TimerOptions) = prefs.edit(commit = true) {
        putBoolean("autoWindow", options.autoWindow)
        putBoolean("windowHintSeen", options.windowHintSeen)
        putBoolean("notificationAsked", options.notificationAsked)
        putBoolean("sound", options.sound)
        putBoolean("vibration", options.vibration)
        putInt("prepareSec", options.prepareSec)
    }
}
