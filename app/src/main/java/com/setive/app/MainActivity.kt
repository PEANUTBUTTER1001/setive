package com.setive.app

import android.Manifest
import android.app.UiModeManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.setive.core.data.HealthPhone
import com.setive.core.designsystem.SetiveTheme
import com.setive.core.domain.RecordFormat
import com.setive.core.domain.health.Health
import com.setive.core.domain.settings.TextSize
import com.setive.core.domain.settings.ThemeChoice
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerPermissions
import com.setive.core.domain.timer.TimerStatus
import com.setive.core.domain.workout.Library
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.settings
import com.setive.core.timer.TimerAccess
import com.setive.core.timer.TimerIntents
import com.setive.feature.settings.BackupViewModel
import com.setive.feature.settings.HealthActions
import com.setive.feature.workout.PhoneActions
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
    @Inject lateinit var health: Health

    private val workouts: WorkoutViewModel by viewModels()
    private val backups: BackupViewModel by viewModels()
    private var inWindow by mutableStateOf(false)
    private var openingSettings = false

    /** 화면에 쓰는 테마. 설정을 읽기 전에는 휴대폰을 따름 */
    private var dark = false

    /** 설정에 맞춘 첫 화면이 준비됨 */
    private var ready = false

    private val askNotification = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        readPermissions()
        workouts.proceed()
    }

    private val saveBackup = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(backups::save) }
    private val openBackup = registerForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(backups::open) }
    private val pickFolder = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { it?.let { folder -> backups.auto.turnOn(folder.toString()) } }

    private val askHealth = registerForActivityResult(HealthPhone.permissionWindow()) { health.answered() }
    private val askHealthHistory = registerForActivityResult(HealthPhone.permissionWindow()) { health.answeredHistory() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        drawBehindSystemBars()
        holdFirstFrame()
        inWindow = isInPictureInPictureMode
        readPermissions()
        // 화면을 되살리거나 최근 앱에서 다시 열 때는 예전에 누른 알림을 따라가지 않음
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromRecents) openFromNotification(intent)
        lifecycleScope.launch {
            combine(controller.timer, controller.options) { timer, _ -> timer }.collect { timer ->
                updateWindow()
                // 휴식이 끝나거나 종료되면 작은 창도 정리. 운동 시간이 끝나면 휴식으로 이어지므로 남겨 둠
                if (isInPictureInPictureMode && timer?.isLive != true && timer?.awaitsFinish != true) finish()
            }
        }
        val phone = PhoneActions(
            askNotification = ::requestNotification,
            openNotificationSettings = { openSettings(notification = true) },
            openAlarmSettings = { openSettings(notification = false) },
            openSmallWindow = ::openWindow,
        )
        val phoneHealth = HealthActions(
            ask = { openHealth { askHealth.launch(HealthPhone.permissions) } },
            askHistory = { openHealth { askHealthHistory.launch(HealthPhone.history) } },
            openSettings = { openHealth { startActivity(HealthPhone.settings(this)) } },
            getApp = {
                openingSettings = true
                runCatching { startActivity(HealthPhone.store(this)) }.onFailure { workouts.messages.show("Google Play를 열 수 없습니다") }
            },
        )
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent {
            val state by store.state.collectAsStateWithLifecycle()
            val settings = (state as? RecordState.Ready)?.records?.settings
            val system = isSystemInDarkTheme()
            val dark = settings?.theme?.isDark ?: system
            LaunchedEffect(settings?.theme) { settings?.theme?.let(::keepNightMode) }
            LaunchedEffect(dark) {
                this@MainActivity.dark = dark
                drawBehindSystemBars()
            }
            SideEffect { ready = settings != null }
            SetiveTheme(dark, settings?.textSize ?: TextSize.Normal) {
                val saved = rememberSaveableStateHolder()
                if (inWindow) {
                    val timer by controller.timer.collectAsStateWithLifecycle()
                    SmallWindow(timer, controller::now)
                } else {
                    saved.SaveableStateProvider("app") { SetiveScreen(workouts, backups, store, library, format, phone, ::pickBackupPlace, ::pickBackup, ::pickBackupFolder, health, phoneHealth, version) }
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

    /** 다른 테마로 잠깐 보이지 않게, 설정을 읽을 때까지 시작 화면을 유지 */
    private fun holdFirstFrame() {
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (ready) content.viewTreeObserver.removeOnPreDrawListener(this)
                return ready
            }
        })
    }

    /** 앱을 켤 때의 시작 화면과 시스템이 띄우는 창도 고른 테마를 따르게 함 */
    private fun keepNightMode(theme: ThemeChoice) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val mode = when (theme) {
            ThemeChoice.System -> UiModeManager.MODE_NIGHT_AUTO
            ThemeChoice.Light -> UiModeManager.MODE_NIGHT_NO
            ThemeChoice.Dark -> UiModeManager.MODE_NIGHT_YES
        }
        getSystemService(UiModeManager::class.java).setApplicationNightMode(mode)
    }

    /** 화면을 다시 만들지 않으므로, 다크 모드가 바뀌면 상태 표시줄 아이콘 색도 직접 맞춤 */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        drawBehindSystemBars()
    }

    private fun drawBehindSystemBars() {
        enableEdgeToEdge(
            SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            // 버튼식 내비게이션이 바탕과 겹쳐 안 보이지 않게 까는 시스템 기본 막
            SystemBarStyle.auto(Color.argb(0xE6, 0xFF, 0xFF, 0xFF), Color.argb(0x80, 0x1B, 0x1B, 0x1B)) { dark },
        )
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
        health.refresh()
        controller.refresh()
        updateWindow()
    }

    override fun onStop() {
        super.onStop()
        controller.setAppVisible(false)
        backups.auto.save()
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
            notificationAllowed = access.isNotificationAllowed,
            notification = access.canNotify,
            endNotification = access.canNotifyEnd,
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

    private fun pickBackupPlace() {
        if (backups.canSave()) pickFile { saveBackup.launch(backups.fileName) }
    }

    /** 저장소에 따라 백업 파일의 종류가 다르게 표시되므로 모든 파일에서 고르고, 내용은 읽은 뒤 확인 */
    private fun pickBackup() = pickFile { openBackup.launch(arrayOf("*/*")) }

    /** 다운로드 폴더는 고를 수 없는 휴대폰이 있어 문서 폴더부터 보여 줌 */
    private fun pickBackupFolder() = pickFile { pickFolder.launch(DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Documents")) }

    private fun pickFile(open: () -> Unit) {
        openingSettings = true
        runCatching(open).onFailure { workouts.messages.show("파일을 고르는 앱을 열 수 없습니다") }
    }

    private fun openHealth(open: () -> Unit) {
        openingSettings = true
        runCatching(open).onFailure { workouts.messages.show("Health Connect를 열 수 없습니다") }
    }

    private fun openSettings(notification: Boolean) {
        openingSettings = true
        runCatching { startActivity(if (notification) access.notificationSettings() else access.alarmSettings()) }
    }
}
