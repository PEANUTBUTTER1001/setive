package com.setive.core.domain.workout

import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** 봉 무게와 가지고 있는 원판. 스미스 봉은 기구마다 달라 사용자가 적기 전에는 없음 */
data class PlateSetup(val bar: Double, val smithBar: Double?, val owned: List<Double>) {
    fun barFor(exercise: Exercise) = if (exercise.equipment == Equipment.Smith) smithBar else bar

    companion object {
        const val MAX_BAR = 200.0

        fun default(unit: WeightUnit) = when (unit) {
            WeightUnit.Kg -> PlateSetup(20.0, null, listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25))
            WeightUnit.Lb -> PlateSetup(45.0, null, listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5))
        }
    }
}

/** 고를 수 있는 원판. 무거운 것부터 */
val WeightUnit.plates: List<Double>
    get() = if (this == WeightUnit.Kg) listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25, 0.5) else listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5, 1.25)

data class PlateLoad(
    /** 봉과 양쪽 원판을 더한 중량 */
    val total: Double,
    /** 한쪽에 끼울 원판과 장수 */
    val side: List<Pair<Double, Int>>,
    /** 목표보다 무거우면 양수 */
    val difference: Double,
    val lighterThanBar: Boolean = false,
)

/** 목표에 가장 가깝고 장수가 적은 원판 조합 */
fun loadPlates(target: Double, bar: Double, owned: List<Double>): PlateLoad {
    val side = (target - bar) / 2
    if (side < 0) return PlateLoad(bar, emptyList(), cents(bar - target), lighterThanBar = true)
    val plates = owned.sortedDescending().ifEmpty { return PlateLoad(bar, emptyList(), cents(bar - target)) }
    // 아주 무거운 중량은 가장 큰 원판을 먼저 덜어 계산량을 줄임
    val base = maxOf(0, floor(side / plates[0]).toInt() - 8)
    val rest = (side - base * plates[0]) * QUARTER
    val steps = plates.map { (it * QUARTER).roundToInt() }
    val limit = ceil(rest).toInt() + steps[0]
    val fewest = IntArray(limit + 1) { if (it == 0) 0 else Int.MAX_VALUE }
    val lastPlate = IntArray(limit + 1) { -1 }
    for (sum in 1..limit) {
        steps.forEachIndexed { i, step ->
            if (sum >= step && fewest[sum - step] != Int.MAX_VALUE && fewest[sum - step] + 1 < fewest[sum]) {
                fewest[sum] = fewest[sum - step] + 1
                lastPlate[sum] = i
            }
        }
    }
    var hit = 0
    for (sum in 1..limit) if (fewest[sum] != Int.MAX_VALUE && abs(sum - rest) < abs(hit - rest) - 1e-9) hit = sum
    val counts = IntArray(plates.size)
    counts[0] = base
    var left = hit
    while (left > 0) {
        counts[lastPlate[left]]++
        left -= steps[lastPlate[left]]
    }
    val total = cents(bar + 2 * (base * plates[0] + hit / QUARTER))
    return PlateLoad(total, plates.zip(counts.toList()).filter { it.second > 0 }, cents(total - target))
}

/** 가장 작은 원판이 0.25의 배수라 넷으로 나눈 단위로 계산 */
private const val QUARTER = 4.0

private fun cents(value: Double) = floor(value * 100 + 0.5) / 100
