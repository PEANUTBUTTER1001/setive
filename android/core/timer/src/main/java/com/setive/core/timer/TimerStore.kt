package com.setive.core.timer

import android.content.Context
import android.provider.Settings
import androidx.core.content.edit
import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.timer.SavedTimer
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.timer.restore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 타이머 상태를 즉시 저장. 4단계에 core:data로 이전 */
class TimerStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val prefs = context.getSharedPreferences("timer", Context.MODE_PRIVATE)
    private val bootCount get() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    fun load(now: Long, wallNow: Long): RestTimer? {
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
        )
        return SavedTimer(timer, prefs.getInt("boot", -1), prefs.getLong("wallEndAt", 0)).restore(bootCount, now, wallNow)
    }

    fun save(timer: RestTimer?, now: Long, wallNow: Long) = prefs.edit(commit = true) {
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
        putLong("wallEndAt", wallNow + timer.leftMs(now))
    }

    fun loadOptions() = TimerOptions(
        autoWindow = prefs.getBoolean("autoWindow", false),
        windowHintSeen = prefs.getBoolean("windowHintSeen", false),
        notificationAsked = prefs.getBoolean("notificationAsked", false),
    )

    fun saveOptions(options: TimerOptions) = prefs.edit(commit = true) {
        putBoolean("autoWindow", options.autoWindow)
        putBoolean("windowHintSeen", options.windowHintSeen)
        putBoolean("notificationAsked", options.notificationAsked)
    }
}
