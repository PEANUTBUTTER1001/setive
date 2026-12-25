package com.setive.core.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.setive.core.domain.workout.WorkoutSession
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@AndroidEntryPoint
class TimerReceiver : BroadcastReceiver() {
    @Inject lateinit var engine: TimerEngine
    @Inject lateinit var session: WorkoutSession

    override fun onReceive(context: Context, intent: Intent) {
        val (action, id) = TimerIntents.read(intent) ?: return
        engine.onAction(action, id)
        holdUntilSetIsDone(engine, session)
    }
}

@AndroidEntryPoint
class SystemChangeReceiver : BroadcastReceiver() {
    @Inject lateinit var engine: TimerEngine
    @Inject lateinit var session: WorkoutSession

    override fun onReceive(context: Context, intent: Intent) {
        engine.onSystemChange()
        holdUntilSetIsDone(engine, session)
    }
}

/** 시스템이 기다려 주는 10초보다 짧게 */
private const val FINISH_MS = 8_000L

/** 운동 시간이 끝났으면, 앱이 꺼져 있었더라도 기록을 읽어 세트를 완료하고 저장할 때까지 앱이 멈추지 않게 함 */
private fun BroadcastReceiver.holdUntilSetIsDone(engine: TimerEngine, session: WorkoutSession) {
    if (engine.timer.value?.awaitsFinish != true) return
    val pending = goAsync()
    CoroutineScope(Dispatchers.Main).launch {
        try {
            withTimeoutOrNull(FINISH_MS) { session.settleTimed() }
        } finally {
            pending.finish()
        }
    }
}
