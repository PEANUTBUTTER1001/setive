package com.setive.core.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class TimerReceiver : BroadcastReceiver() {
    @Inject lateinit var engine: TimerEngine

    override fun onReceive(context: Context, intent: Intent) {
        val (action, id) = TimerIntents.read(intent) ?: return
        engine.onAction(action, id)
    }
}

@AndroidEntryPoint
class SystemChangeReceiver : BroadcastReceiver() {
    @Inject lateinit var engine: TimerEngine

    override fun onReceive(context: Context, intent: Intent) = engine.onSystemChange()
}
