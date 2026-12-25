package com.setive.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.MainTopBar
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.RestTimeSheet
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Switch
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.border
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.AutoBackup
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
)

/** 설정 탭. 바꾸는 즉시 적용 */
@Composable
fun SettingsScreen(
    state: RecordState.Ready,
    store: RecordStore,
    timer: TimerController,
    permissions: TimerPermissions,
    phone: SettingsActions,
    backup: AutoBackup,
    /** 앱에 들어 있는 종목 수 */
    libraryCount: Int,
    version: String,
    /** 알림 안내를 눌러 왔으면 알림 묶음부터 보여 줌 */
    toAlerts: Boolean,
    onAlertsShown: () -> Unit,
    onDefaultRest: (Int) -> Unit,
    onPlates: () -> Unit,
    onDocument: (Document) -> Unit,
    onWipe: () -> Unit,
) {
    val colors = LocalColors.current
    val sheets = LocalSheets.current
    val records = state.records
    val settings = records.settings
    val options by timer.options.collectAsStateWithLifecycle()
    val auto by backup.state.collectAsStateWithLifecycle()
    fun change(block: (Settings) -> Settings) = store.changeSettings(block)
    Column(Modifier.fillMaxSize()) {
        MainTopBar("설정")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 2.rem)) {
            Group(
                "화면",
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
            Group(
                "백업",
                {
                    Setting("백업 파일", records.lastBackupAt?.let { "마지막 백업 ${dateText(dayOf(it))}" } ?: "기록은 이 휴대폰에만 있습니다.") { SmallButton("저장", phone.saveBackup) }
                },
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
                { Setting("백업에서 복원", "지금 기록을 백업 내용으로 바꿉니다.") { SmallButton("복원", phone.openBackup) } },
            )
            Group(
                "운동",
                {
                    Setting("중량 단위") {
                        Segments(WeightUnit.entries.map { Segment(it.label) }, settings.unit.ordinal, { at -> change { it.copy(unit = WeightUnit.entries[at]) } }, "중량 단위")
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
                { LinkSetting("봉과 원판", "봉 ${trimmed(settings.plateSetup.bar)}${settings.unit.label}", onPlates) },
                {
                    SwitchSetting("신기록 안내", if (settings.announceBest) "세트를 완료할 때 화면에 알립니다." else "운동을 끝낸 뒤 요약에서 확인합니다.", settings.announceBest) { on ->
                        change { it.copy(announceBest = on) }
                    }
                },
                {
                    SwitchSetting("자동 휴식", if (settings.autoRest) "세트를 완료하면 휴식을 시작합니다." else "휴식은 직접 시작합니다.", settings.autoRest) { on ->
                        change { it.copy(autoRest = on) }
                    }
                },
            )
            val place = remember { BringIntoViewRequester() }
            LaunchedEffect(toAlerts) {
                if (!toAlerts) return@LaunchedEffect
                place.bringIntoView()
                onAlertsShown()
            }
            Group(
                "알림",
                {
                    val missing = when {
                        !permissions.notificationAllowed -> "다른 앱에서 남은 시간을 볼 수 없습니다."
                        !permissions.notification -> "남은 시간 알림이 꺼져 있습니다."
                        !permissions.endNotification -> "시간 종료 알림이 꺼져 있습니다."
                        else -> null
                    }
                    if (permissions.canAskNotification) Permission("알림", missing, "허용", phone.askNotification) else Permission("알림", missing, "설정에서 허용", phone.openNotificationSettings)
                },
                { Permission("정시 알림", "화면이 꺼지면 종료 알림이 늦을 수 있습니다.".takeUnless { permissions.exactAlarm }, "설정에서 허용", phone.openAlarmSettings) },
                { LinkSetting("휴대폰 알림 설정", null, phone.openNotificationSettings) },
                {
                    SwitchSetting("소리", null, options.sound) { on ->
                        timer.updateOptions { it.copy(sound = on) }
                        if (on) timer.playSound()
                    }
                },
                { SwitchSetting("진동", null, options.vibration) { on -> timer.updateOptions { it.copy(vibration = on) } } },
                {
                    val note = if (!permissions.window) "이 휴대폰에서는 쓸 수 없습니다." else if (options.autoWindow) "다른 앱 위에 남은 시간을 띄웁니다." else "다른 앱에서는 알림으로 확인합니다."
                    SwitchSetting("작은 창", note, options.autoWindow && permissions.window, enabled = permissions.window) { on ->
                        timer.updateOptions { it.copy(autoWindow = on, windowHintSeen = true) }
                    }
                },
                modifier = Modifier.bringIntoViewRequester(place),
            )
            val any = records.workouts.isNotEmpty() || records.routines.isNotEmpty() || records.customExercises.isNotEmpty() || records.active != null || state.problem != null
            Group(
                "정리",
                {
                    val counts = "운동 ${records.workouts.size}회 · 루틴 ${records.routines.size}개 · 내 종목 ${records.customExercises.size}개"
                    Setting("모든 기록", if (any) counts else "지울 기록이 없습니다.") { SmallButton("삭제", onWipe, ButtonKind.DangerOutline, enabled = any) }
                },
            )
            Group(
                "앱 정보",
                { Setting("버전", "Setive $version · 기본 종목 ${libraryCount}개") },
                { LinkSetting("도움말") { onDocument(Document.Help) } },
                { LinkSetting("개인정보 처리방침") { onDocument(Document.Privacy) } },
                { LinkSetting("오픈소스 라이선스") { onDocument(Document.Licenses) } },
                { LinkSetting("이용 안내") { onDocument(Document.Terms) } },
            )
        }
    }
}

/** 행의 최소 높이. 둘째 행부터는 위의 선까지 더해 3.5rem */
private val LocalRowHeight = compositionLocalOf<Dp> { error("Group 안에서만 씀") }

/** 제목과 행을 담은 카드 하나 */
@Composable
private fun Group(title: String, vararg rows: @Composable () -> Unit, modifier: Modifier = Modifier, first: Boolean = false) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(Radius.large.fixed)
    Column(modifier.padding(top = if (first) 0.5.rem else 1.75.rem)) {
        Txt(title, textStyle(0.875, 700, 1.3), Modifier.padding(start = 1.125.rem, end = 1.125.rem, bottom = 0.5.rem).semantics { heading() }, color = colors.ink2)
        Column(Modifier.fillMaxWidth().dropShadow(shape, Shadow(2.fixed, Color(0x0A14181D), offset = DpOffset(0.fixed, 1.fixed))).background(colors.surface, shape).border(1.border, colors.line, shape).padding(1.fixed)) {
            rows.forEachIndexed { i, row ->
                if (i > 0) Spacer(Modifier.fillMaxWidth().height(1.fixed).background(colors.line))
                CompositionLocalProvider(LocalRowHeight provides if (i > 0) 3.5.rem - 1.fixed else 3.5.rem) { row() }
            }
        }
    }
}

/** 왼쪽 글, 오른쪽 조작. 한 줄에 안 들어가면 조작이 아래 줄로 */
@Composable
private fun Setting(title: String, note: String? = null, modifier: Modifier = Modifier, height: Dp = LocalRowHeight.current, control: @Composable () -> Unit = {}) {
    WrapRow(modifier.fillMaxWidth().heightIn(min = height).padding(horizontal = 1.rem, vertical = 0.625.rem), gap = 0.75.rem, lineGap = 0.5.rem) {
        Column(Modifier.grow()) {
            Txt(title, textStyle(1.0625, 600, 1.3))
            if (note != null) Txt(note, textStyle(0.875, lineHeight = 1.3), Modifier.padding(top = 0.0625.rem), color = LocalColors.current.ink3)
        }
        control()
    }
}

@Composable
private fun LinkSetting(title: String, value: String? = null, onClick: () -> Unit) {
    val colors = LocalColors.current
    Setting(title, modifier = Modifier.press(RectangleShape, onClick = onClick), height = 3.5.rem) {
        if (value != null) Txt(value, textStyle(), color = colors.ink2)
        Icon(SetiveIcon.Right, colors.ink, Modifier.outdent())
    }
}

@Composable
private fun SwitchSetting(title: String, note: String?, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) =
    Setting(title, note) { Switch(on, onChange, title, enabled = enabled) }

/** 휴대폰에서 허용한 기능. [missing]은 허용하지 않아 생기는 일 */
@Composable
private fun Permission(title: String, missing: String?, action: String, onAllow: () -> Unit) {
    val colors = LocalColors.current
    Setting(title, missing) {
        if (missing == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(0.25.rem), verticalAlignment = Alignment.CenterVertically) {
                Icon(SetiveIcon.Check, colors.done, size = 1.125.rem)
                Txt("허용됨", textStyle(0.9375, 600), color = colors.done)
            }
        } else {
            SetiveButton(action, onAllow, Modifier.grow(fraction = 1f), ButtonKind.Secondary)
        }
    }
}

@Composable
private fun SmallButton(label: String, onClick: () -> Unit, kind: ButtonKind = ButtonKind.Secondary, enabled: Boolean = true) =
    SetiveButton(label, onClick, kind = kind, small = true, enabled = enabled)
