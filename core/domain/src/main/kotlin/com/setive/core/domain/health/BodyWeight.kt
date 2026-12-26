package com.setive.core.domain.health

import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.toNumber
import com.setive.core.domain.workout.trimmed
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.floor

/** 직접 기록한 체중. 하루에 하나이며 적을 때의 단위를 그대로 둠 */
data class BodyWeight(val day: LocalDate, val value: Double, val unit: WeightUnit) {
    val kg get() = unit.convert(value, WeightUnit.Kg)
    val isValid get() = kg in 20.0..300.0

    companion object {
        /** 입력한 글자를 소수 첫째 자리까지. 범위를 벗어나거나 숫자가 아니면 null */
        fun parse(text: String, day: LocalDate, unit: WeightUnit): BodyWeight? =
            text.toNumber()?.let { BodyWeight(day, it, unit) }?.takeIf { it.isValid }?.let { it.copy(value = tenths(it.value)) }

        fun rangeText(unit: WeightUnit) = if (unit == WeightUnit.Kg) "20kg부터 300kg까지 입력할 수 있습니다" else "45lb부터 660lb까지 입력할 수 있습니다"
    }
}

/** 소수 첫째 자리에서 반올림 */
fun tenths(value: Double) = floor(value * 10 + 0.5) / 10

fun WeightUnit.ofKg(kg: Double) = tenths(WeightUnit.Kg.convert(kg, this))

/** 71.4kg */
fun WeightUnit.bodyText(kg: Double) = trimmed(ofKg(kg)) + label

/** +0.4kg, −1.2kg, ±0kg */
fun changeText(diff: Double, unit: String) = (if (diff > 0) "+" else if (diff < 0) "−" else "±") + trimmed(abs(tenths(diff))) + unit

/** 하루의 체중(kg). [app]이 없으면 직접 기록한 값 */
data class DayWeight(val day: LocalDate, val at: Long, val kg: Double, val fat: Double? = null, val app: String? = null)

/** 직접 기록한 값과 연결한 앱의 값을 날짜순으로 합침. 같은 날은 직접 기록한 값을, 앱의 값끼리는 마지막에 잰 값을 씀 */
fun dayWeights(own: List<BodyWeight>, watched: List<WatchWeight>, zone: ZoneId = ZoneId.systemDefault()): List<DayWeight> {
    val mine = own.map { DayWeight(it.day, it.day.atTime(7, 0).atZone(zone).toInstant().toEpochMilli(), it.kg) }
    val days = own.map { it.day }.toSet()
    val others = watched.sortedBy { it.at }.mapNotNull { weight -> weight.kg?.let { DayWeight(dayOf(weight.at, zone), weight.at, it, weight.fat, weight.app) } }
        .associateBy { it.day }.values.filter { it.day !in days }
    return (mine + others).sortedBy { it.at }
}

private const val NEAR_MS = 30 * 86_400_000L

/** 운동한 날의 체중. 그날까지 30일 안에 잰 마지막 값, 없으면 그 뒤 30일 안에 처음 잰 값 */
fun List<DayWeight>.near(at: Long, zone: ZoneId = ZoneId.systemDefault()): Double? {
    val nextDay = dayOf(at, zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val close = filter { it.at >= at - NEAR_MS && it.at < at + NEAR_MS }
    return (close.lastOrNull { it.at < nextDay } ?: close.firstOrNull { it.at >= nextDay })?.kg
}

/** 몸 전체를 드는 종목. 추가 중량은 더하고 보조 중량은 뺌 */
private val bodyLifts = mapOf("중량 딥스" to 1, "중량 풀업" to 1, "어시스트 딥스" to -1, "어시스트 풀업" to -1, "딥스" to 0, "풀업" to 0, "친업" to 0)

/** 체중에 세트의 중량을 더하면 1, 빼면 -1, 체중만 들면 0. 몸 전체를 들지 않는 종목이면 null */
val Exercise.bodySign get() = if (custom) null else bodyLifts[name]

/** 실제로 든 중량이 가장 무거운 세트. [body]와 [kg]은 kg */
data class RealSet(val at: Long, val body: Double, val set: WorkoutSet, val kg: Double)

/** 한 운동에서 실제로 든 가장 무거운 본 세트. 중량이 같으면 횟수가 많은 것 */
fun realTop(exercise: Exercise, sets: List<WorkoutSet>, at: Long, weights: List<DayWeight>): RealSet? {
    val sign = exercise.bodySign ?: return null
    val body = weights.near(at) ?: return null
    return sets.filter { it.isMain && it.done }
        .map { RealSet(at, body, it, body + if (sign == 0) 0.0 else sign * (it.weightIn(WeightUnit.Kg) ?: 0.0)) }
        .heaviest()
}

fun List<RealSet>.heaviest(): RealSet? =
    reduceOrNull { best, it -> if (it.kg > best.kg || it.kg == best.kg && (it.set.repsCount ?: 0.0) > (best.set.repsCount ?: 0.0)) it else best }
