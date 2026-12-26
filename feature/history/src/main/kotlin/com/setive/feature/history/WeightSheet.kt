package com.setive.feature.history

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WeightInput
import com.setive.core.designsystem.bleed
import com.setive.core.designsystem.border
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.remText
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.health.BodyWeight
import com.setive.core.domain.health.DayWeight
import com.setive.core.domain.health.bodyText
import com.setive.core.domain.health.ofKg
import com.setive.core.domain.health.tenths
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.trimmed
import java.time.LocalDate
import kotlinx.coroutines.launch

private const val STEP = 0.1

/** 처음 기록할 때 버튼을 누르면 시작하는 값(kg) */
private const val START_KG = 70.0

/** 하루의 체중을 기록하거나 고치는 창. 그날 값이 없으면 가까운 앞 기록에서 시작 */
@Composable
fun WeightSheet(day: LocalDate, own: List<BodyWeight>, weights: List<DayWeight>, unit: WeightUnit, today: LocalDate, editor: RecordEditor, close: () -> Unit) {
    val colors = LocalColors.current
    val scope = rememberCoroutineScope()
    fun ownOf(day: LocalDate) = own.firstOrNull { it.day == day }
    fun startOf(day: LocalDate): String {
        ownOf(day)?.let { return trimmed(if (it.unit == unit) it.value else unit.ofKg(it.kg)) }
        return (weights.lastOrNull { it.day <= day } ?: weights.firstOrNull())?.let { trimmed(unit.ofKg(it.kg)) }.orEmpty()
    }

    var chosen by rememberSaveable { mutableStateOf(day.toString()) }
    val now = LocalDate.parse(chosen)
    var text by rememberSaveable { mutableStateOf(startOf(day)) }
    var error by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    fun move(days: Long) {
        val next = now.plusDays(days)
        if (next > today) return
        chosen = next.toString()
        text = startOf(next)
        error = false
    }

    fun step(by: Double) {
        text = trimmed(maxOf(0.0, tenths((text.replace(',', '.').toDoubleOrNull() ?: unit.ofKg(START_KG)) + by)))
        error = false
    }

    val save: () -> Unit = {
        val weight = BodyWeight.parse(text, now, unit)
        error = weight == null
        if (weight != null && !saving) {
            saving = true
            scope.launch {
                if (editor.saveWeight(weight)) close()
                saving = false
            }
        }
    }
    val saved = ownOf(now)
    BottomSheet(if (saved != null) "체중 수정" else "체중 기록", close) {
        Row(Modifier.bleed(0.6875.rem).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(SetiveIcon.Back, "하루 전", { move(-1) })
            val title = buildAnnotatedString {
                val date = dateText(now)
                append(date)
                if (now != today) return@buildAnnotatedString
                // 줄이 나뉘지 않는 좁은 빈칸. 글꼴의 폭 0.13rem에 더해 0.375rem만큼 띄움
                withStyle(SpanStyle(letterSpacing = 0.245.remText)) { append('\u202F') }
                withStyle(SpanStyle(colors.ink2, 0.875.remText, FontWeight(500))) { append("오늘") }
            }
            Txt(title, textStyle(1.125, 700), Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, align = TextAlign.Center)
            IconButton(SetiveIcon.Right, "하루 뒤", { move(1) }, enabled = now < today)
        }
        val other = weights.firstOrNull { it.day == now && it.app != null }.takeIf { saved == null }
        val space = if (error || other != null) 0.75.rem else 0.rem
        val input = @Composable {
            WeightInput(text, { text = it }, "체중", unit.label, 5, error = error, placeholder = "70", width = 5.5.rem, onDone = save)
        }
        val minus = @Composable { m: Modifier -> Step("−$STEP", "$STEP 줄이기", m) { step(-STEP) } }
        val plus = @Composable { m: Modifier -> Step("+$STEP", "$STEP 늘리기", m) { step(STEP) } }
        if (LocalFit.current == Fit.Tiny) {
            Column(Modifier.fillMaxWidth().padding(top = 1.rem, bottom = space), Arrangement.spacedBy(0.5.rem), Alignment.CenterHorizontally) {
                Box(Modifier.wrapContentWidth(unbounded = true)) { input() }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(0.5.rem, Alignment.CenterHorizontally)) {
                    minus(Modifier.weight(1f))
                    plus(Modifier.weight(1f))
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(top = 1.rem, bottom = space).wrapContentWidth(unbounded = true),
                Arrangement.spacedBy(0.5.rem), Alignment.CenterVertically,
            ) {
                minus(Modifier.widthIn(min = 3.25.rem))
                input()
                plus(Modifier.widthIn(min = 3.25.rem))
            }
        }
        if (error) ErrorText(BodyWeight.rangeText(unit))
        if (other != null) {
            Txt("${other.app}에 ${unit.bodyText(other.kg)}가 있습니다. 저장하면 직접 입력한 값으로 표시합니다.", textStyle(), color = colors.ink2)
        }
        SheetActions {
            SetiveButton("저장", save, Modifier.fillMaxWidth())
            if (saved != null) {
                SetiveButton("기록 삭제", {
                    editor.deleteWeight(now)
                    close()
                }, Modifier.fillMaxWidth(), ButtonKind.DangerText)
            }
        }
    }
}

@Composable
private fun Step(label: String, description: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        Modifier
            .press(RoundedCornerShape(Radius.medium.fixed), onClick = onClick)
            .semantics { contentDescription = description }
            .border(1.border, LocalColors.current.control, RoundedCornerShape(Radius.medium.fixed))
            .then(modifier)
            .heightIn(min = maxOf(3.rem, 48.fixed))
            .padding(0.5.rem),
        contentAlignment = Alignment.Center,
    ) { Txt(label, textStyle(1.0, 700, 1.25, number = true, tabular = false)) }
}
