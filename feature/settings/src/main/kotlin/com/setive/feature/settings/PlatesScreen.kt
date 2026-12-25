package com.setive.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.setive.core.designsystem.ChoiceChips
import com.setive.core.designsystem.FieldLabel
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WeightInput
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.workout.PlateSetup
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.plates
import com.setive.core.domain.workout.trimmed

/** 봉 무게와 가지고 있는 원판. 고치는 즉시 저장 */
@Composable
fun PlatesScreen(settings: Settings, start: WeightUnit, onChange: ((Settings) -> Settings) -> Unit, onBack: () -> Unit) {
    val colors = LocalColors.current
    var unit by rememberSaveable { mutableStateOf(start) }
    val setup = settings.plates.getValue(unit)
    fun edit(change: (PlateSetup) -> PlateSetup) = onChange { it.withPlates(unit, change) }
    Column(Modifier.fillMaxSize()) {
        TopBar("봉과 원판", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            Segments(WeightUnit.entries.map { Segment(it.label) }, unit.ordinal, { unit = WeightUnit.entries[it] }, "단위", Modifier.padding(top = 0.5.rem), full = true)
            key(unit) {
                BarWeight("바벨 봉 무게", "", setup.bar, unit, optional = false) { weight -> edit { it.copy(bar = weight ?: it.bar) } }
                BarWeight("스미스 봉 무게", "기구마다 다릅니다", setup.smithBar, unit, optional = true) { weight -> edit { it.copy(smithBar = weight) } }
            }
            SectionTitle("가지고 있는 원판")
            val plates = unit.plates
            ChoiceChips(
                plates.map { trimmed(it) + unit.label }, plates.indices.filter { plates[it] in setup.owned }.toSet(),
                { at -> edit { it.copy(owned = plates.filter { plate -> (plate in it.owned) != (plate == plates[at]) }) } }, "가지고 있는 원판",
            )
            Txt("같은 원판을 양쪽에 한 장씩 쓸 수 있다고 보고 계산합니다.", textStyle(0.875), Modifier.padding(top = 0.75.rem), color = colors.ink2)
        }
    }
}

/** 0부터 200까지만 저장. 잘못 적은 동안은 칸에 표시하고 이전 값을 유지 */
@Composable
private fun BarWeight(label: String, note: String, value: Double?, unit: WeightUnit, optional: Boolean, onChange: (Double?) -> Unit) {
    var text by rememberSaveable { mutableStateOf(value?.let(::trimmed).orEmpty()) }
    fun read(text: String) = text.toDoubleOrNull()?.takeIf { it in 0.0..PlateSetup.MAX_BAR }
    FieldLabel(label, Modifier.padding(top = 1.rem), note = note)
    WeightInput(
        text,
        {
            text = it
            if (it.isEmpty() && optional) onChange(null) else read(it)?.let(onChange)
        },
        label, unit.label, 5, error = if (text.isEmpty()) !optional else read(text) == null,
    )
}
