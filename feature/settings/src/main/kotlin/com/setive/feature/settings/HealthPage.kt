package com.setive.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.FieldLabel
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.NumberInput
import com.setive.core.designsystem.OptionRow
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.Switch
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.health.Health
import com.setive.core.domain.health.HealthApp
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.health.HealthSettings
import com.setive.core.domain.health.HealthState
import com.setive.core.domain.workout.RecordStore
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.monthDay
import com.setive.core.domain.workout.settings
import com.setive.core.domain.workout.timeText

private const val NAME = "워치·걸음수"
private const val STALE_MS = 2 * 86_400_000L

/** 자료가 들어오지 않은 지 이틀이 지남 */
private fun HealthState.isStale(now: Long) = data.last.let { it == null || now - it.at > STALE_MS }

internal fun HealthState.summary(settings: HealthSettings, now: Long): Summary {
    val app = access?.app
    if (app == HealthApp.Unsupported) return Summary("이 휴대폰에서는 쓸 수 없습니다")
    if (!settings.on) return Summary("꺼짐")
    if (app == null) return Summary("확인하고 있습니다")
    if (app != HealthApp.Ready) return Summary("Health Connect를 ${if (app == HealthApp.Outdated) "업데이트" else "설치"}해야 합니다", warn = true)
    if (!isOn(settings)) return Summary("꺼짐")
    val last = data.last ?: return Summary("아직 데이터가 없습니다", warn = true)
    val day = dayOf(last.at)
    return if (isStale(now)) Summary("${monthDay(day)} 이후 데이터가 없습니다", warn = true) else Summary("연결됨 · ${dateText(day)} ${timeText(last.at)}")
}

/** 건강 데이터의 연결 상태와 표시 방법 */
@Composable
internal fun HealthRows(settings: HealthSettings, health: Health, store: RecordStore, phone: HealthActions, now: () -> Long, onHelp: () -> Unit) {
    val sheets = LocalSheets.current
    val state by health.state.collectAsStateWithLifecycle()
    val access = state.access
    val why = "걸음수와 워치 운동을 기록에 함께 표시합니다."
    fun change(block: (HealthSettings) -> HealthSettings) = store.change { it.copy(health = block(it.health)) }
    val turnOn = { _: Boolean ->
        when {
            access?.items.orEmpty().isNotEmpty() -> health.turnOn()
            else -> sheets.show { close ->
                HealthIntroSheet(close) {
                    close()
                    phone.ask()
                }
            }
        }
    }
    if (access == null || !state.isOn(settings)) {
        Group(
            "연결",
            {
                when {
                    access == null -> SwitchSetting(NAME, why, settings.on, enabled = false) { }
                    access.app == HealthApp.Unsupported -> SwitchSetting(NAME, "이 휴대폰에서는 쓸 수 없습니다.", false, enabled = false) { }
                    access.app == HealthApp.Missing -> Setting(NAME, "Health Connect를 설치하면 쓸 수 있습니다.") { SmallButton("설치", phone.getApp) }
                    access.app == HealthApp.Outdated -> Setting(NAME, "Health Connect를 업데이트하면 쓸 수 있습니다.") { SmallButton("업데이트", phone.getApp) }
                    // 두 번 닫으면 휴대폰이 권한 창을 다시 열지 않음
                    settings.denied > 1 && access.items.isEmpty() -> Setting(NAME, "Health Connect에서 권한을 허용해야 합니다.") {
                        Switch(false, { phone.openSettings() }, NAME)
                        SetiveButton("설정에서 허용", phone.openSettings, Modifier.grow(fraction = 1f), ButtonKind.Secondary)
                    }
                    else -> SwitchSetting(NAME, why, false, onChange = turnOn)
                }
            },
            first = true,
        )
        return
    }
    val rows = buildList<@Composable () -> Unit> {
        add { SwitchSetting(NAME, why, true) { health.turnOff() } }
        add {
            val count = access.items.size
            val all = HealthItem.entries.size
            LinkSetting("읽을 정보", if (count == all) "모두 허용" else "${all}개 중 ${count}개", phone.openSettings)
        }
        if (access.history || access.canAskHistory) add {
            val since = settings.since?.let { "지금은 ${monthDay(dayOf(it))}부터 표시합니다." }
            Permission("30일 이전 기록", if (access.history) null else since.orEmpty(), "허용", phone.askHistory)
        }
        add { Setting("최근 데이터", state.data.last?.let { "${dateText(dayOf(it.at))} ${timeText(it.at)} · ${it.app}" } ?: "아직 데이터가 없습니다.") }
        if (state.isStale(now())) add { LinkSetting("데이터가 보이지 않을 때", onClick = onHelp) }
    }
    Group("연결", *rows.toTypedArray(), first = true)
    val shown = buildList<@Composable () -> Unit> {
        if (HealthItem.Steps in access.items) add {
            LinkSetting("걸음 목표", goalText(settings.stepGoal)) {
                sheets.show { close ->
                    StepGoalSheet(settings.stepGoal, close) { goal ->
                        close()
                        change { it.copy(stepGoal = goal) }
                    }
                }
            }
        }
        add {
            val can = HealthItem.Exercise in access.items
            val note = if (can) "워치에만 있는 근력 운동을 홈에서 알립니다." else "운동을 허용하면 쓸 수 있습니다."
            SwitchSetting("빠뜨린 운동 안내", note, can && settings.remindMissed, enabled = can) { on -> change { it.copy(remindMissed = on) } }
        }
    }
    Group("표시", *shown.toTypedArray())
}

private fun goalText(goal: Int) = if (goal == 0) "없음" else "${"%,d".format(goal)}걸음"

private val uses = listOf(
    "걸음수" to "홈과 기록에 하루 걸음수를 표시합니다.",
    "워치 운동" to "시간, 거리, 속도, 칼로리, 최대산소섭취량을 표시합니다.",
    "심박수" to "운동 중 심박을 세트와 함께 표시합니다.",
    "체중과 체지방" to "체중 변화와 맨몸 종목의 실제 중량을 표시합니다.",
    "수면" to "운동 기록에 전날 수면 시간을 표시합니다.",
)

/** 휴대폰의 권한 창을 열기 전에 쓰임을 먼저 알리는 창 */
@Composable
fun HealthIntroSheet(close: () -> Unit, onContinue: () -> Unit) {
    BottomSheet("걸음수와 워치 운동을 함께 표시하시겠습니까?", close, body = "Health Connect에서 읽기만 합니다.\n저장하거나 외부로 보내지 않습니다.") {
        Rows(uses, Modifier.padding(top = 0.5.rem)) { (title, note) -> OptionRow(title, note = note) }
        SheetActions {
            SetiveButton("계속", onContinue, Modifier.fillMaxWidth())
            SetiveButton("취소", close, Modifier.fillMaxWidth(), ButtonKind.Text)
        }
    }
}

/** 하루 걸음 목표를 정하는 창 */
@Composable
fun StepGoalSheet(current: Int, close: () -> Unit, onSave: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf("$current") }
    var error by rememberSaveable { mutableStateOf(false) }
    val save = {
        val goal = HealthSettings.parseGoal(text)
        error = goal == null
        if (goal != null) onSave(goal)
    }
    BottomSheet("걸음 목표", close, body = "하루에 걸을 걸음수입니다.") {
        Segments(
            HealthSettings.GOALS.map { Segment(if (it == 0) "없음" else "%,d".format(it)) },
            HealthSettings.GOALS.indexOf(HealthSettings.parseGoal(text)),
            {
                text = "${HealthSettings.GOALS[it]}"
                error = false
            },
            "걸음 목표", Modifier.padding(top = 0.75.rem), full = true, tight = true,
        )
        FieldLabel("직접 입력", Modifier.padding(top = 1.rem))
        Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
            NumberInput(text, { text = it }, "걸음", maxLength = 5, width = if (LocalFit.current == Fit.Tiny) 3.25.rem else 6.5.rem, onDone = save)
            Txt("걸음", textStyle())
        }
        if (error) ErrorText("1,000걸음부터 50,000걸음까지 입력할 수 있습니다", Modifier.padding(top = 0.5.rem))
        SheetActions { SetiveButton("저장", save, Modifier.fillMaxWidth()) }
    }
}
