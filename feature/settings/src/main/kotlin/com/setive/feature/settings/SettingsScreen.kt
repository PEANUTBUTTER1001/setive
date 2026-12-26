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
import com.setive.core.designsystem.MainTopBar
import com.setive.core.designsystem.rem
import com.setive.core.domain.AutoBackup
import com.setive.core.domain.AutoBackupState
import com.setive.core.domain.health.DayWeight
import com.setive.core.domain.health.Health
import com.setive.core.domain.health.bodyText
import com.setive.core.domain.settings.ThemeChoice
import com.setive.core.domain.timer.TimerController
import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.timer.TimerPermissions
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.timer.prepareText
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.settings

/** 설정 탭의 첫 화면. 묶음마다 지금 값을 보여 주고, 확인할 일이 있으면 함께 표시 */
@Composable
fun SettingsScreen(
    state: RecordState.Ready,
    timer: TimerController,
    permissions: TimerPermissions,
    backup: AutoBackup,
    health: Health,
    /** 표시할 체중. 날짜순 */
    weights: List<DayWeight>,
    version: String,
    now: () -> Long,
    onPage: (SettingsPage) -> Unit,
    onWipe: () -> Unit,
) {
    val records = state.records
    val settings = records.settings
    val options by timer.options.collectAsStateWithLifecycle()
    val auto by backup.state.collectAsStateWithLifecycle()
    val connected by health.state.collectAsStateWithLifecycle()
    val row = @Composable { page: SettingsPage, summary: Summary -> SummarySetting(page.title, summary.text, summary.warn) { onPage(page) } }
    Column(Modifier.fillMaxSize()) {
        MainTopBar("설정")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 2.rem)) {
            Group(
                "프로필",
                { row(SettingsPage.Weight, Summary(weights.lastOrNull()?.let { "${settings.unit.bodyText(it.kg)} · ${dateText(it.day)}" } ?: "기록 없음")) },
                { row(SettingsPage.Health, connected.summary(records.health, now())) },
                first = true,
            )
            Group(
                "기본",
                { row(SettingsPage.View, Summary("${settings.theme.summary} · 글씨 ${settings.textSize.label}")) },
                { row(SettingsPage.Backup, auto.summary(records.lastBackupAt)) },
            )
            Group(
                "운동과 알림",
                { row(SettingsPage.Training, Summary("${settings.unit.label} · 휴식 ${durationText(settings.restSec)} · 준비 ${prepareText(options.prepareSec)}")) },
                { row(SettingsPage.Alerts, permissions.summary(options)) },
            )
            Group(
                "정리와 앱 정보",
                {
                    val all = listOf(records.workouts, records.routines, records.customExercises, records.weights)
                    val any = all.any { it.isNotEmpty() } || records.active != null || state.problem != null
                    val counts = "운동 ${records.workouts.size}회 · 루틴 ${records.routines.size}개 · 내 종목 ${records.customExercises.size}개" +
                        if (records.weights.isEmpty()) "" else " · 체중 ${records.weights.size}개"
                    Setting("모든 기록", if (any) counts else "지울 기록이 없습니다.") { SmallButton("삭제", onWipe, ButtonKind.DangerOutline, enabled = any) }
                },
                { row(SettingsPage.Info, Summary("Setive $version")) },
            )
        }
    }
}

/** 하위 화면의 지금 값. [warn]이면 확인이 필요함 */
internal class Summary(val text: String, val warn: Boolean = false)

private val ThemeChoice.summary get() = when (this) {
    ThemeChoice.System -> "시스템 테마"
    ThemeChoice.Light -> "라이트 테마"
    ThemeChoice.Dark -> "다크 테마"
}

private fun AutoBackupState.summary(lastBackupAt: Long?): Summary {
    val last = lastBackupAt?.let { dateText(dayOf(it)) }
    return when {
        failed -> Summary("자동 백업을 저장하지 못했습니다", warn = true)
        isOn -> Summary(listOfNotNull("자동 백업 켜짐", last).joinToString(" · "))
        else -> Summary(last?.let { "마지막 백업 $it" } ?: "기록은 이 휴대폰에만 있습니다")
    }
}

private fun TimerPermissions.summary(options: TimerOptions): Summary {
    val problem = missingAlert() ?: LATE_ALARM.takeUnless { exactAlarm }
    if (problem != null) return Summary(problem.removeSuffix("."), warn = true)
    val ways = listOfNotNull("소리".takeIf { options.sound }, "진동".takeIf { options.vibration }).joinToString("·")
    return Summary("허용됨 · " + ways.ifEmpty { "소리·진동 꺼짐" })
}
