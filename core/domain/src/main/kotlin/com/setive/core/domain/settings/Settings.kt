package com.setive.core.domain.settings

import com.setive.core.domain.timer.RestTimer
import com.setive.core.domain.workout.PlateSetup
import com.setive.core.domain.workout.WeightUnit

/** [isDark]가 없으면 휴대폰을 따름 */
enum class ThemeChoice(val label: String, val isDark: Boolean?) { System("시스템", null), Light("라이트", false), Dark("다크", true) }

/** [scale]은 휴대폰의 글자 크기에 곱함 */
enum class TextSize(val label: String, val scale: Float) { Normal("기본", 1f), Large("크게", 1.15f), Huge("아주 크게", 1.3f) }

/** 기록과 함께 저장하는 설정. 휴식 종료를 알리는 방법은 [com.setive.core.domain.timer.TimerOptions]에 있음 */
data class Settings(
    val unit: WeightUnit = WeightUnit.Kg,
    val restSec: Int = RestTimer.DEFAULT_SEC,
    /** 세트를 완료하면 휴식을 자동으로 시작 */
    val autoRest: Boolean = true,
    /** 신기록이 나오면 화면 안에서 안내 */
    val announceBest: Boolean = true,
    val plates: Map<WeightUnit, PlateSetup> = WeightUnit.entries.associateWith(PlateSetup::default),
    val theme: ThemeChoice = ThemeChoice.System,
    val textSize: TextSize = TextSize.Normal,
    /** 풀업과 딥스에 체중을 더한 실제 중량을 표시 */
    val realWeight: Boolean = true,
) {
    val plateSetup get() = plates.getValue(unit)

    fun withPlates(unit: WeightUnit, change: (PlateSetup) -> PlateSetup) = copy(plates = plates + (unit to change(plates.getValue(unit))))

    companion object {
        /** 앱에서 키운 글자는 휴대폰 설정과 곱해 두 배까지만. 휴대폰에서 더 키웠으면 그대로 따름 */
        fun fontScale(phone: Float, size: TextSize) = maxOf(phone, minOf(2f, phone * size.scale))
    }
}
