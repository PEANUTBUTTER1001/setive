package com.setive.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.RestTimeSheet
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Switch
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.rem
import com.setive.core.domain.AutoBackup
import com.setive.core.domain.health.DayWeight
import com.setive.core.domain.health.Health
import com.setive.core.domain.health.bodyText
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.settings.TextSize
import com.setive.core.domain.settings.ThemeChoice
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerPermissions
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.timer.prepareText
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.changeSettings
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.trimmed

/** 설정의 하위 화면 */
enum class SettingsPage(val title: String) {
    Weight("체중"), Health("건강 데이터"), View("화면"), Backup("백업"), Training("운동"), Alerts("알림"), Info("앱 정보")
}

/** 설정 화면이 휴대폰에 부탁하는 일 */
class SettingsActions(
    val askNotification: () -> Unit = {},
    val openNotificationSettings: () -> Unit = {},
    val openAlarmSettings: () -> Unit = {},
    /** 저장할 자리나 복원할 파일을 고르는 시스템 창을 엶 */
    val saveBackup: () -> Unit = {},
    val openBackup: () -> Unit = {},
    /** 자동 백업을 저장할 폴더를 고르는 시스템 창을 엶 */
    val pickBackupFolder: () -> Unit = {},
    val health: HealthActions = HealthActions(),
)

/** Health Connect에 부탁하는 일 */
class HealthActions(
    /** 휴대폰이 그리는 권한 창을 엶 */
    val ask: () -> Unit = {},
    /** 30일보다 전의 기록을 읽는 권한 창을 엶 */
    val askHistory: () -> Unit = {},
    val openSettings: () -> Unit = {},
    /** Health Connect를 설치하거나 업데이트하는 화면을 엶 */
    val getApp: () -> Unit = {},
)

/** 설정 묶음 하나의 자세한 설정. 바꾸는 즉시 적용 */
@Composable
fun SettingsPageScreen(
    page: SettingsPage,
    state: RecordState.Ready,
    store: RecordStore,
    timer: TimerController,
    permissions: TimerPermissions,
    phone: SettingsActions,
    backup: AutoBackup,
    health: Health,
    /** 표시할 체중. 날짜순 */
    weights: List<DayWeight>,
    /** 앱에 들어 있는 종목 수 */
    libraryCount: Int,
    version: String,
    now: () -> Long,
    onDefaultRest: (Int) -> Unit,
    onPlates: () -> Unit,
    onWeight: () -> Unit,
    onDocument: (Document) -> Unit,
    onHealthHelp: () -> Unit,
    onBack: () -> Unit,
) {
    val settings = state.records.settings
    fun change(block: (Settings) -> Settings) = store.changeSettings(block)
    Column(Modifier.fillMaxSize()) {
        TopBar(page.title, onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 2.rem)) {
            when (page) {
                SettingsPage.Weight -> WeightRows(settings, weights, ::change, onWeight)
                SettingsPage.Health -> HealthRows(state.records.health, health, store, phone.health, now, onHealthHelp)
                SettingsPage.View -> ViewRows(settings, ::change)
                SettingsPage.Backup -> BackupRows(state.records.lastBackupAt, backup, phone)
                SettingsPage.Training -> TrainingRows(settings, timer, ::change, onDefaultRest, onPlates)
                SettingsPage.Alerts -> AlertRows(timer, permissions, phone)
                SettingsPage.Info -> Group(
                    "Setive",
                    { Setting("버전", "Setive $version · 기본 종목 ${libraryCount}개") },
                    { LinkSetting("도움말") { onDocument(Document.Help) } },
                    { LinkSetting("개인정보 처리방침") { onDocument(Document.Privacy) } },
                    { LinkSetting("오픈소스 라이선스") { onDocument(Document.Licenses) } },
                    { LinkSetting("이용 안내") { onDocument(Document.Terms) } },
                    first = true,
                )
            }
        }
    }
}

@Composable
private fun WeightRows(settings: Settings, weights: List<DayWeight>, change: ((Settings) -> Settings) -> Unit, onWeight: () -> Unit) {
    val last = weights.lastOrNull()
    Group(
        "기록과 표시",
        { LinkSetting("체중 기록", last?.let { settings.unit.bodyText(it.kg) } ?: "기록 없음", onWeight) },
        {
            val note = if (last != null) "풀업과 딥스에 체중을 더해 표시합니다." else "체중을 기록하면 풀업과 딥스에 더해 표시합니다."
            SwitchSetting("맨몸 종목 실제 중량", note, settings.realWeight) { on -> change { it.copy(realWeight = on) } }
        },
        first = true,
    )
}

@Composable
private fun ViewRows(settings: Settings, change: ((Settings) -> Settings) -> Unit) {
    val colors = LocalColors.current
    Group(
        "보기",
        {
            Setting("테마") {
                val themes = listOf(Segment("시스템"), Segment("라이트", SetiveIcon.Sun, colors.sun), Segment("다크", SetiveIcon.Moon, colors.moon))
                Segments(themes, settings.theme.ordinal, { at -> change { it.copy(theme = ThemeChoice.entries[at]) } }, "테마")
            }
        },
        {
            Setting("글씨 크기") {
                Segments(TextSize.entries.map { Segment(it.label) }, settings.textSize.ordinal, { at -> change { it.copy(textSize = TextSize.entries[at]) } }, "글씨 크기")
            }
        },
        first = true,
    )
}

@Composable
private fun BackupRows(lastBackupAt: Long?, backup: AutoBackup, phone: SettingsActions) {
    val auto by backup.state.collectAsStateWithLifecycle()
    Group(
        "백업 파일",
        { Setting("지금 백업", lastBackupAt?.let { "마지막 백업 ${dateText(dayOf(it))}" } ?: "기록은 이 휴대폰에만 있습니다.") { SmallButton("저장", phone.saveBackup) } },
        {
            val note = when {
                auto.failed -> "자동 백업을 저장하지 못했습니다."
                auto.isOn -> "운동을 끝내면 ‘${auto.folder}’ 폴더에 저장합니다."
                else -> "운동을 끝내면 고른 폴더에 저장합니다."
            }
            Setting("자동 백업", note) {
                Switch(auto.isOn, { on -> if (on) phone.pickBackupFolder() else backup.turnOff() }, "자동 백업")
                if (auto.failed) SetiveButton("폴더 다시 선택", phone.pickBackupFolder, Modifier.grow(fraction = 1f), ButtonKind.Secondary)
            }
        },
        first = true,
    )
    Group("복원", { Setting("백업에서 복원", "지금 기록을 백업 내용으로 바꿉니다.") { SmallButton("복원", phone.openBackup) } })
}

@Composable
private fun TrainingRows(settings: Settings, timer: TimerController, change: ((Settings) -> Settings) -> Unit, onDefaultRest: (Int) -> Unit, onPlates: () -> Unit) {
    val sheets = LocalSheets.current
    val options by timer.options.collectAsStateWithLifecycle()
    Group(
        "기록",
        {
            Setting("중량 단위") {
                Segments(WeightUnit.entries.map { Segment(it.label) }, settings.unit.ordinal, { at -> change { it.copy(unit = WeightUnit.entries[at]) } }, "중량 단위")
            }
        },
        { LinkSetting("봉과 원판", "봉 ${trimmed(settings.plateSetup.bar)}${settings.unit.label}", onPlates) },
        {
            SwitchSetting("신기록 안내", if (settings.announceBest) "세트를 완료할 때 화면에 알립니다." else "운동을 끝낸 뒤 요약에서 확인합니다.", settings.announceBest) { on ->
                change { it.copy(announceBest = on) }
            }
        },
        first = true,
    )
    Group(
        "휴식과 준비",
        {
            SwitchSetting("자동 휴식", if (settings.autoRest) "세트를 완료하면 휴식을 시작합니다." else "휴식은 직접 시작합니다.", settings.autoRest) { on ->
                change { it.copy(autoRest = on) }
            }
        },
        {
            LinkSetting("기본 휴식", durationText(settings.restSec)) {
                sheets.show { close ->
                    RestTimeSheet("기본 휴식", settings.restSec, close, null) { sec ->
                        close()
                        if (sec != null) onDefaultRest(sec)
                    }
                }
            }
        },
        {
            LinkSetting("준비 시간", prepareText(options.prepareSec)) {
                sheets.show { close ->
                    PrepareTimeSheet(options.prepareSec, close) { sec ->
                        close()
                        timer.updateOptions { it.copy(prepareSec = sec) }
                    }
                }
            }
        },
    )
}

@Composable
private fun AlertRows(timer: TimerController, permissions: TimerPermissions, phone: SettingsActions) {
    val options by timer.options.collectAsStateWithLifecycle()
    Group(
        "권한",
        {
            val missing = permissions.missingAlert()
            if (permissions.canAskNotification) Permission("알림", missing, "허용", phone.askNotification) else Permission("알림", missing, "설정에서 허용", phone.openNotificationSettings)
        },
        { Permission("정시 알림", LATE_ALARM.takeUnless { permissions.exactAlarm }, "설정에서 허용", phone.openAlarmSettings) },
        { LinkSetting("휴대폰 알림 설정", null, phone.openNotificationSettings) },
        first = true,
    )
    Group(
        "시간이 끝날 때",
        {
            SwitchSetting("소리", null, options.sound) { on ->
                timer.updateOptions { it.copy(sound = on) }
                if (on) timer.playSound()
            }
        },
        { SwitchSetting("진동", null, options.vibration) { on -> timer.updateOptions { it.copy(vibration = on) } } },
    )
    Group(
        "다른 앱을 볼 때",
        {
            val note = if (!permissions.window) "이 휴대폰에서는 쓸 수 없습니다." else if (options.autoWindow) "다른 앱 위에 남은 시간을 띄웁니다." else "다른 앱에서는 알림으로 확인합니다."
            SwitchSetting("작은 창", note, options.autoWindow && permissions.window, enabled = permissions.window) { on ->
                timer.updateOptions { it.copy(autoWindow = on, windowHintSeen = true) }
            }
        },
    )
}

internal const val LATE_ALARM = "화면이 꺼지면 종료 알림이 늦을 수 있습니다."

/** 알림을 허용하지 않아 생기는 일. 모두 허용했으면 null */
internal fun TimerPermissions.missingAlert() = when {
    !notificationAllowed -> "다른 앱에서 남은 시간을 볼 수 없습니다."
    !notification -> "남은 시간 알림이 꺼져 있습니다."
    !endNotification -> "시간 종료 알림이 꺼져 있습니다."
    else -> null
}
