package com.setive.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.setive.core.designsystem.SetiveTheme
import com.setive.core.domain.RecordFormat
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.workout.Library
import com.setive.core.domain.workout.RecordStore
import com.setive.core.timer.TimerAccess
import com.setive.core.timer.TimerIntents
import com.setive.feature.workout.PhoneActions
import com.setive.feature.workout.TimerPermissions
import com.setive.feature.workout.WorkoutViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var controller: TimerController
    @Inject lateinit var access: TimerAccess
    @Inject lateinit var store: RecordStore
    @Inject lateinit var library: Library
    @Inject lateinit var format: RecordFormat

    private val workouts: WorkoutViewModel by viewModels()
    private var inWindow by mutableStateOf(false)
    private var openingSettings = false

    private val askNotification = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        readPermissions()
        workouts.proceed()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        drawBehindSystemBars()
        inWindow = isInPictureInPictureMode
        readPermissions()
        // 화면을 되살리거나 최근 앱에서 다시 열 때는 예전에 누른 알림을 따라가지 않음
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromRecents) openFromNotification(intent)
        lifecycleScope.launch {
            combine(controller.timer, controller.options) { timer, _ -> timer }.collect { timer ->
                updateWindow()
                // 휴식이 끝나거나 종료되면 작은 창도 정리
                if (isInPictureInPictureMode && timer?.isLive != true) finish()
            }
        }
        val phone = PhoneActions(
            askNotification = ::requestNotification,
            openNotificationSettings = { openSettings(notification = true) },
            openAlarmSettings = { openSettings(notification = false) },
            openSmallWindow = ::openWindow,
        )
        setContent {
            SetiveTheme {
                val saved = rememberSaveableStateHolder()
                if (inWindow) {
                    val timer by controller.timer.collectAsStateWithLifecycle()
                    SmallWindow(timer, controller::now)
                } else {
                    saved.SaveableStateProvider("app") { SetiveScreen(workouts, store, library.starters, format, phone) }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openFromNotification(intent)
    }

    private fun openFromNotification(intent: Intent) {
        TimerIntents.opensRest(intent)?.let(workouts::openFromNotification)
    }

    /** 화면을 다시 만들지 않으므로, 다크 모드가 바뀌면 상태 표시줄 아이콘 색도 직접 맞춤 */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        drawBehindSystemBars()
    }

    private fun drawBehindSystemBars() {
        enableEdgeToEdge()
        // 버튼식 내비게이션 뒤에 시스템이 까는 반투명 막을 끔
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
    }

    override fun onStart() {
        super.onStart()
        controller.setAppVisible(!isInPictureInPictureMode)
    }

    override fun onResume() {
        super.onResume()
        openingSettings = false
        readPermissions()
        controller.refresh()
        updateWindow()
    }

    override fun onStop() {
        super.onStop()
        controller.setAppVisible(false)
    }

    /** Android 11 이하에는 자동 진입 기능이 없어 앱을 벗어날 때 직접 엶 */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !openingSettings && autoEnter()) enterWindow()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inWindow = isInPictureInPictureMode
        val stopped = !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        // 창을 닫으면 화면이 멈춘 채로, 앱으로 돌아오면 보이는 채로 호출됨
        if (!isInPictureInPictureMode && stopped) controller.dismissWindow()
        controller.setAppVisible(!isInPictureInPictureMode && !stopped)
    }

    private fun autoEnter(): Boolean {
        val timer = controller.timer.value ?: return false
        return controller.options.value.autoWindow && timer.status == TimerStatus.Running && !timer.windowDismissed
    }

    private fun updateWindow() {
        if (workouts.permissions.value.window) {
            setPictureInPictureParams(TimerWindow.params(this, controller.timer.value, autoEnter()))
        }
    }

    private fun openWindow() {
        controller.allowWindow()
        controller.updateOptions { it.copy(windowHintSeen = true) }
        enterWindow()
    }

    private fun enterWindow() {
        // 시스템 설정에서 방금 막은 경우 예외가 날 수 있음
        runCatching { enterPictureInPictureMode(TimerWindow.params(this, controller.timer.value, autoEnter())) }
    }

    private fun readPermissions() {
        workouts.permissions.value = TimerPermissions(
            notification = access.canNotify,
            canAskNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !controller.options.value.notificationAsked &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED,
            exactAlarm = access.canAlarmOnTime,
            window = TimerWindow.isAllowed(this),
        )
    }

    private fun requestNotification() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return workouts.proceed()
        openingSettings = true
        askNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun openSettings(notification: Boolean) {
        openingSettings = true
        runCatching { startActivity(if (notification) access.notificationSettings() else access.alarmSettings()) }
    }
}
