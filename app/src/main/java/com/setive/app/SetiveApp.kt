package com.setive.app

import android.app.Application
import com.setive.core.domain.workout.WorkoutSession
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@HiltAndroidApp
class SetiveApp : Application() {
    @Inject lateinit var session: WorkoutSession

    /** 화면 없이 알람만 울려 앱이 켜져도 재던 세트를 완료 */
    override fun onCreate() {
        super.onCreate()
        // 타이머가 상태를 바꾸는 도중에 끼어들지 않도록 다음 차례에 실행
        CoroutineScope(Dispatchers.Main).launch { session.watchTimed() }
    }
}
