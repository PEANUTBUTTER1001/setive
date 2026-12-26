package com.setive.feature.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import com.setive.core.designsystem.ActionBar
import com.setive.core.designsystem.AddButton
import com.setive.core.designsystem.ChartPoint
import com.setive.core.designsystem.ChartReading
import com.setive.core.designsystem.EmptyState
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LineChart
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Stat
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.small
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.health.DayWeight
import com.setive.core.domain.health.changeText
import com.setive.core.domain.health.ofKg
import com.setive.core.domain.health.tenths
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.monthDay
import com.setive.core.domain.workout.trimmed
import java.time.LocalDate

private enum class WeightRange(val label: String, val days: Long?) { Month("1개월", 30), Quarter("3개월", 91), All("전체", null) }

private const val FIRST_ROWS = 10
private const val MORE_ROWS = 20

/** 체중의 날짜별 변화와 날짜별 기록 */
@Composable
fun WeightScreen(
    /** 날짜순 */
    weights: List<DayWeight>,
    unit: WeightUnit,
    today: LocalDate,
    /** 연결한 앱의 체중을 이 날부터만 읽음. 연결하지 않았거나 모두 읽으면 null */
    readFrom: LocalDate?,
    onReadAll: () -> Unit,
    onWeigh: (LocalDate) -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalColors.current
    Column(Modifier.fillMaxSize()) {
        TopBar("체중", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            if (weights.isEmpty()) {
                EmptyState("아직 체중 기록이 없습니다", "하루에 한 번 기록하면 날짜별 변화를 그래프로 표시합니다.\n풀업과 딥스는 체중을 더한 실제 중량도 표시합니다.", null, {})
            } else {
                WeightTrend(weights, unit, today)
                SectionTitle("날짜별 기록")
                var count by rememberSaveable { mutableIntStateOf(FIRST_ROWS) }
                val recent = remember(weights) { weights.asReversed().let { all -> all.mapIndexed { i, it -> it to all.getOrNull(i + 1) } } }
                Rows(recent.take(count)) { (weight, before) -> WeightRow(weight, before, unit) { onWeigh(weight.day) } }
                if (recent.size > count) AddButton("더 보기", { count += MORE_ROWS }, icon = SetiveIcon.Down)
                if (readFrom != null) {
                    Txt("${monthDay(readFrom)}부터 표시합니다.", textStyle(0.8125), Modifier.padding(top = 0.5.rem), color = colors.ink2)
                    AddButton("이전 기록도 보기", onReadAll, icon = null)
                }
            }
        }
        ActionBar { SetiveButton("체중 기록", { onWeigh(today) }, Modifier.weight(1f)) }
    }
}

private val DayWeight.source get() = app ?: "직접 기록"

@Composable
private fun WeightTrend(weights: List<DayWeight>, unit: WeightUnit, today: LocalDate) {
    val colors = LocalColors.current
    var range by rememberSaveable { mutableStateOf(WeightRange.Quarter) }
    val shown = remember(weights, range, today) { weights.filter { range.days == null || it.day >= today.minusDays(range.days!!) } }
    var chosen by rememberSaveable(shown) { mutableIntStateOf(shown.lastIndex) }
    Segments(WeightRange.entries.map { Segment(it.label) }, range.ordinal, { range = WeightRange.entries[it] }, "기간", Modifier.padding(top = 0.5.rem), full = true)
    if (shown.isEmpty()) return Txt("이 기간에는 체중 기록이 없습니다.", textStyle(), Modifier.padding(top = 1.rem), color = colors.ink2)

    val now = shown[chosen.coerceIn(shown.indices)]
    ChartReading(trimmed(unit.ofKg(now.kg)) + unit.label, "${dateText(now.day)} · ${now.source}", shown.indexOf(now), shown.size, { chosen = it }, Modifier.padding(top = 0.75.rem))
    if (shown.size == 1) return Txt("두 번 이상 기록하면 변화를 그래프로 표시합니다.", textStyle(), color = colors.ink2)

    val points = remember(shown, unit) { shown.map { ChartPoint(it.at, unit.ofKg(it.kg)) } }
    LineChart(points, colors.ink2, "체중 변화", { trimmed(it) + unit.label }, now = shown.indexOf(now), onPick = { chosen = it })
    WrapRow(Modifier.fillMaxWidth().padding(top = 0.75.rem), gap = 2.rem, lineGap = 0.75.rem, vertical = Alignment.Top) {
        val change = buildAnnotatedString {
            append(changeText(points.last().value - points.first().value, ""))
            small(unit.label, 600)
        }
        Stat("${monthDay(shown.first().day)}보다", change, colors.ink)
        val fats = shown.filter { it.fat != null }
        if (fats.size > 1) {
            val fat = buildAnnotatedString {
                append(trimmed(tenths(fats.last().fat!!)))
                small("%", 600)
            }
            val note = "${monthDay(fats.first().day)}보다 ${changeText(fats.last().fat!! - fats.first().fat!!, "")}%p"
            Stat("체지방", fat, colors.ink, note = buildAnnotatedString { append(note) })
        }
    }
}

/** 그날의 값과 바로 앞 기록보다 달라진 만큼. 직접 기록한 값만 고칠 수 있음 */
@Composable
private fun WeightRow(weight: DayWeight, before: DayWeight?, unit: WeightUnit, onEdit: () -> Unit) {
    val colors = LocalColors.current
    val value = trimmed(unit.ofKg(weight.kg)) + unit.label
    val own = weight.app == null
    val act = if (own) Modifier.press(RectangleShape, onClick = onEdit).semantics { contentDescription = "${dateText(weight.day)} $value, 수정" } else Modifier.semantics(mergeDescendants = true) { }
    WrapRow(act.fillMaxWidth().heightIn(min = 3.5.rem).padding(vertical = 0.5.rem), gap = 0.75.rem, lineGap = 0.rem) {
        Column(Modifier.grow()) {
            Txt(dateText(weight.day), textStyle(1.0, 700, 1.35))
            Txt(weight.source, textStyle(0.875, lineHeight = 1.35), color = colors.ink2)
        }
        Column(horizontalAlignment = Alignment.End) {
            Txt(value, textStyle(weight = 700, number = true))
            val change = before?.let { tenths(unit.ofKg(weight.kg) - unit.ofKg(it.kg)) }
            if (change != null) Txt(if (change == 0.0) "같음" else changeText(change, unit.label), textStyle(0.8125), color = colors.ink2)
        }
        if (own) Icon(SetiveIcon.Right, colors.ink, Modifier.outdent())
    }
}
