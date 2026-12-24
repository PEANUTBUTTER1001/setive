package com.setive.core.domain.settings

import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.workout.PlateSetup
import com.setive.core.domain.workout.WeightUnit
import kotlinx.coroutines.flow.StateFlow

data class Settings(
    val unit: WeightUnit = WeightUnit.Kg,
    val restSec: Int = RestTimer.DEFAULT_SEC,
    /** 세트를 완료하면 휴식을 자동으로 시작 */
    val autoRest: Boolean = true,
    /** 신기록이 나오면 화면 안에서 안내 */
    val announceBest: Boolean = true,
    val plates: Map<WeightUnit, PlateSetup> = WeightUnit.entries.associateWith(PlateSetup::default),
) {
    val plateSetup get() = plates.getValue(unit)
}

interface SettingsStore {
    val settings: StateFlow<Settings>
    fun update(change: (Settings) -> Settings)
}
