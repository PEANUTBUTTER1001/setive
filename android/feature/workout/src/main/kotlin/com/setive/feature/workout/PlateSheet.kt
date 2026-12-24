package com.setive.feature.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WeightInput
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.remText
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.workout.PlateLoad
import com.setive.core.domain.workout.PlateSetup
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.item
import com.setive.core.domain.workout.loadPlates
import com.setive.core.domain.workout.plates
import com.setive.core.domain.workout.slots
import com.setive.core.domain.workout.trimmed
import com.setive.core.domain.workout.weightText
import kotlin.math.abs
import kotlin.math.roundToInt

/** 원판 계산 */
@Composable
internal fun PlateSheet(viewModel: WorkoutViewModel, state: RecordState.Ready, sheet: WorkoutSheet.Plates, close: () -> Unit) {
    val colors = LocalColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val unit = settings.unit
    val setup = settings.plateSetup
    val item = state.records.active?.item(sheet.itemId) ?: return
    val index = item.sets.indexOfFirst { it.id == sheet.setId }
    val set = item.sets.getOrNull(index) ?: return
    val exercise = state.exercises[item.exerciseId]
    var weight by rememberSaveable { mutableStateOf(sheet.weight) }
    var smith by rememberSaveable { mutableStateOf(setup.smithBar?.let(::trimmed).orEmpty()) }
    val target = weight.toDoubleOrNull()
    val bar = setup.barFor(exercise)
    val load = if (bar != null && target != null && target > 0) loadPlates(target, bar, setup.owned) else null

    fun step(by: Double) {
        weight = trimmed(maxOf(0.0, (target ?: 0.0) + by))
    }

    BottomSheet("원판 계산", close, body = "${exercise.name} ${item.sets.slots()[index].name}") {
        if (exercise.equipment == Equipment.Smith) {
            val label = buildAnnotatedString {
                append("스미스 봉 무게 ")
                withStyle(SpanStyle(color = colors.ink2, fontSize = 0.7292.remText)) { append("기구에 적힌 무게") }
            }
            Txt(label, textStyle(0.875, 600), Modifier.padding(top = 1.rem, bottom = 0.375.rem))
            val value = smith.toDoubleOrNull()
            WeightInput(
                smith,
                { text ->
                    smith = text
                    if (text.isEmpty()) viewModel.setSmithBar(null)
                    text.toDoubleOrNull()?.takeIf { it in 0.0..PlateSetup.MAX_BAR }?.let(viewModel::setSmithBar)
                },
                "스미스 봉 무게", unit.label, 5,
                error = smith.isNotEmpty() && (value == null || value !in 0.0..PlateSetup.MAX_BAR), placeholder = "",
            )
        }
        val input = @Composable { WeightInput(weight, { weight = it }, "목표 중량", unit.label, 7, color = colors.weight) }
        val by = trimmed(unit.step)
        val minus = @Composable { StepWeight("−$by", "$by${unit.label} 줄이기") { step(-unit.step) } }
        val plus = @Composable { StepWeight("+$by", "$by${unit.label} 늘리기") { step(unit.step) } }
        if (LocalFit.current == Fit.Tiny) {
            Column(Modifier.fillMaxWidth().padding(top = 1.rem, bottom = 0.75.rem), Arrangement.spacedBy(0.5.rem), Alignment.CenterHorizontally) {
                Box(Modifier.wrapContentWidth(unbounded = true)) { input() }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(0.5.rem, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(0.5.rem),
                ) {
                    minus()
                    plus()
                }
            }
        } else {
            Row(
                // 좁으면 버튼을 줄이지 않고 양쪽 여백을 씀
                Modifier.fillMaxWidth().padding(top = 1.rem, bottom = 0.75.rem).wrapContentWidth(unbounded = true),
                Arrangement.spacedBy(0.5.rem), Alignment.CenterVertically,
            ) {
                minus()
                input()
                plus()
            }
        }
        Column(Modifier.fillMaxWidth().heightIn(min = 9.rem).semantics { liveRegion = LiveRegionMode.Polite }) {
            when {
                load != null -> Result(load, bar!!, unit)
                else -> Txt(
                    if (bar == null) "봉 무게를 입력하면 원판을 계산합니다." else "중량을 입력하면 원판을 계산합니다.",
                    textStyle(), Modifier.fillMaxWidth().padding(vertical = 2.rem), color = colors.ink2, align = TextAlign.Center,
                )
            }
        }
        SheetActions {
            when {
                load == null -> SetiveButton("닫기", close, Modifier.fillMaxWidth(), ButtonKind.Secondary)
                load.total > 0 && trimmed(load.total) != set.weightText(unit) -> SetiveButton(
                    "${trimmed(load.total)}${unit.label}${if (unit == WeightUnit.Kg) "으로" else "로"} 적용",
                    {
                        viewModel.session.setWeight(item.id, set.id, load.total)
                        close()
                    },
                    Modifier.fillMaxWidth(),
                )
                else -> SetiveButton("확인", close, Modifier.fillMaxWidth())
            }
            SetiveButton("봉과 원판 설정", { viewModel.messages.notReady() }, Modifier.fillMaxWidth(), ButtonKind.Text)
        }
    }
}

@Composable
private fun StepWeight(label: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .press(RoundedCornerShape(Radius.medium.fixed), onClick = onClick)
            .semantics { contentDescription = description }
            .widthIn(min = 3.75.rem)
            .heightIn(min = maxOf(3.rem, 48.fixed))
            .padding(0.625.rem, 0.5.rem),
        contentAlignment = Alignment.Center,
    ) { Txt(label, textStyle(1.0, 700, 1.25, number = true), color = LocalColors.current.weight) }
}

@Composable
private fun Result(load: PlateLoad, bar: Double, unit: WeightUnit) {
    val colors = LocalColors.current
    PlatePicture(load.side.flatMap { (plate, count) -> List(minOf(count, 12)) { unit.plates.indexOf(plate) } })
    Txt("한쪽에 끼울 원판", textStyle(0.875, 600), Modifier.padding(top = 0.75.rem), color = colors.ink2)
    if (load.side.isEmpty()) {
        Txt("원판 없이 봉만 사용합니다.", textStyle())
    } else {
        WrapRow(gap = 1.25.rem, lineGap = 0.25.rem) {
            load.side.forEach { (plate, count) ->
                val text = buildAnnotatedString {
                    colored(trimmed(plate) + unit.label, colors.weight)
                    append(" ")
                    withStyle(SpanStyle(fontWeight = FontWeight(600))) { append("× $count") }
                }
                Txt(text, textStyle(1.25, number = true))
            }
        }
    }
    val both = load.side.sumOf { (plate, count) -> plate * count } * 2
    fun text(value: Double) = trimmed(value) + unit.label
    Txt("봉 ${text(bar)} + 양쪽 ${text(both)} = ${text(load.total)}", textStyle(0.9375), Modifier.padding(top = 0.375.rem), color = colors.ink2)
    val note = when {
        load.lighterThanBar -> "봉 무게 ${text(bar)}보다 가볍습니다. 봉만 들어도 ${text(bar)}입니다."
        load.difference != 0.0 ->
            "정확히 맞출 수 없습니다. 가장 가까운 중량은 ${text(load.total)}이며 목표보다 ${text(abs(load.difference))} ${if (load.difference > 0) "무겁습니다" else "가볍습니다"}."
        else -> return
    }
    Row(Modifier.padding(top = 0.5.rem), horizontalArrangement = Arrangement.spacedBy(0.5.rem)) {
        Icon(SetiveIcon.Info, colors.weight)
        Txt(note, textStyle(0.9375))
    }
}

/** 봉 한쪽 끝의 그림. 원판 높이는 무게 순이고, 자리가 모자라면 원판을 얇게 그림 */
@Composable
private fun PlatePicture(plates: List<Int>) {
    val colors = LocalColors.current
    val gap = 2.fixed
    Spacer(
        Modifier.fillMaxWidth().height(5.rem).clipToBounds().drawBehind {
            val steel = colors.control
            val fixedWidth = (4 + 0.5 + 2).rem.toPx() + if (plates.isEmpty()) 0f else gap.toPx() * plates.size
            val plate = if (plates.isEmpty()) 0f else minOf(1.125.rem.toPx(), (size.width - fixedWidth) / plates.size).coerceAtLeast(gap.toPx())
            var x = (size.width - fixedWidth - plate * plates.size) / 2
            fun part(width: Float, height: Float, color: Color, radius: Float) {
                drawRoundRect(color, Offset(x, (size.height - height) / 2), Size(width, height), CornerRadius(radius))
                x += width
            }
            part(4.rem.toPx(), 0.5.rem.toPx(), steel, 0f)
            part(0.5.rem.toPx(), 1.5.rem.toPx(), steel, gap.toPx())
            plates.forEach { order ->
                x += gap.toPx()
                part(plate, size.height * (100 - order * 9.5f).roundToInt() / 100, colors.weight, 1.5f * gap.toPx())
            }
            part(2.rem.toPx(), 0.75.rem.toPx(), steel, 0f)
        },
    )
}
