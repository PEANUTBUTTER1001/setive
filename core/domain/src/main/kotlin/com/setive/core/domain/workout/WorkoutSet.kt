package com.setive.core.domain.workout

import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import kotlin.math.floor

enum class SetKind(val label: String) { Main("본 세트"), Warmup("워밍업"), Drop("드롭 세트") }

enum class WeightUnit(val label: String, val step: Double) {
    Kg("kg", 2.5),
    Lb("lb", 5.0),
    ;

    fun convert(weight: Double, to: WeightUnit): Double = when {
        this == to -> weight
        to == Lb -> weight * LB_PER_KG
        else -> weight / LB_PER_KG
    }

    private companion object {
        const val LB_PER_KG = 2.2046226218
    }
}

/**
 * 세트 하나. 중량·횟수·시간은 입력한 글자를 그대로 두어, 쓰다 만 값도 앱을 다시 열면 이어서 고칠 수 있다.
 * [unit]은 중량을 입력했을 때의 단위이며 표시 단위를 바꿔도 달라지지 않는다.
 */
data class WorkoutSet(
    val id: String,
    val kind: SetKind = SetKind.Main,
    val weight: String = "",
    val unit: WeightUnit = WeightUnit.Kg,
    val reps: String = "",
    val seconds: String = "",
    val done: Boolean = false,
    /** 완료한 시각(ms). 예전 백업에서 온 기록에는 없을 수 있음 */
    val doneAt: Long? = null,
) {
    val isMain get() = kind == SetKind.Main
    val weightIn get() = weight.toNumber()
    val repsCount get() = reps.toNumber()
    val secondsCount get() = seconds.toNumber()

    fun weightIn(to: WeightUnit): Double? = weightIn?.let { unit.convert(it, to) }
}

internal fun String.toNumber(): Double? = replace(',', '.').toDoubleOrNull()

/** 소수점 아래 필요 없는 0을 뺀 숫자 */
fun trimmed(value: Double): String {
    val rounded = floor(value * 100 + 0.5) / 100
    return if (rounded == floor(rounded)) rounded.toLong().toString() else rounded.toString()
}

/** 표시 단위로 바꾼 중량. 입력한 단위와 같으면 입력값 그대로 */
fun WorkoutSet.weightText(display: WeightUnit): String {
    val value = weightIn ?: return weight
    return if (unit == display) trimmed(value) else trimmed(floor(unit.convert(value, display) * 10 + 0.5) / 10)
}

/** 입력칸에 넣을 중량. 쓰는 중인 글자를 바꾸지 않음 */
fun WorkoutSet.weightInput(display: WeightUnit): String = if (unit == display) weight else weightText(display)

enum class SetField { Weight, Reps, Seconds }

/** 입력칸에 쓴 글자를 넣음. 중량은 화면에 보이는 단위로 적은 값 */
fun WorkoutSet.typed(field: SetField, text: String, display: WeightUnit) = when (field) {
    SetField.Weight -> copy(weight = text, unit = display)
    SetField.Reps -> copy(reps = text)
    SetField.Seconds -> copy(seconds = text)
}

data class SetError(val field: SetField, val message: String)

/** 완료할 수 없는 이유. 문제가 없으면 null */
fun WorkoutSet.error(type: RecordType): SetError? {
    if (type.hasWeight) {
        val value = weightIn
        val message = when {
            value == null -> if (type == RecordType.AssistedWeight) "보조 중량이 필요합니다" else "중량이 필요합니다"
            value < 0 -> "중량은 0 이상이어야 합니다"
            type != RecordType.Weight && value == 0.0 -> "0보다 큰 중량이 필요합니다"
            else -> null
        }
        if (message != null) return SetError(SetField.Weight, message)
    }
    if (type.hasReps && !repsCount.isCount()) return SetError(SetField.Reps, "횟수는 1 이상이어야 합니다")
    if (type.hasTime && !secondsCount.isCount()) return SetError(SetField.Seconds, "시간은 1초 이상이어야 합니다")
    return null
}

private fun Double?.isCount() = this != null && this >= 1 && this % 1 == 0.0

/** 입력값을 정리된 숫자로 바꿈. 062.50 → 62.5 */
fun WorkoutSet.normalized(): WorkoutSet = copy(
    weight = weightIn?.let(::plain) ?: weight,
    reps = repsCount?.let(::plain) ?: reps,
    seconds = secondsCount?.let(::plain) ?: seconds,
)

private fun plain(value: Double) = if (value == floor(value)) value.toLong().toString() else value.toBigDecimal().stripTrailingZeros().toPlainString()

/** 볼륨 막대와 세트 모양에 쓰는 크기 */
fun WorkoutSet.magnitude(type: RecordType): Double = when (type) {
    RecordType.Weight -> (weightIn(WeightUnit.Kg) ?: 0.0) * (repsCount ?: 0.0)
    RecordType.Time -> secondsCount ?: 0.0
    else -> repsCount ?: 0.0
}

/**
 * 세트의 자리. 지난 기록과 목표는 [key]가 같은 세트끼리 연결한다.
 * 드롭은 앞 본 세트의 순번과 드롭 순번으로 정해진다.
 */
data class Slot(val key: String, val group: Int, val number: Int, val drop: Int, val short: String, val name: String)

fun List<WorkoutSet>.slots(): List<Slot> {
    var main = 0
    var warmup = 0
    var drop = 0
    return map {
        when (it.kind) {
            SetKind.Warmup -> {
                warmup++
                Slot("u$warmup", 0, warmup, 0, "워밍업", if (warmup > 1) "워밍업 $warmup" else "워밍업")
            }
            SetKind.Drop -> {
                drop++
                Slot("d$main.$drop", 1, main, drop, "드롭", "${main}세트 드롭")
            }
            SetKind.Main -> {
                main++
                drop = 0
                Slot("m$main", 1, main, 0, "$main", "${main}세트")
            }
        }
    }
}

fun List<WorkoutSet>.bySlot(): Map<String, WorkoutSet> = slots().map { it.key }.zip(this).toMap()

val List<WorkoutSet>.mainCount get() = count { it.isMain }
val List<WorkoutSet>.doneCount get() = count { it.isMain && it.done }

/** 대표로 보여 줄 세트 */
val List<WorkoutSet>.lead get() = firstOrNull { it.isMain } ?: firstOrNull()

/** 드롭은 본 세트나 다른 드롭 바로 뒤에만 둘 수 있음. 자리가 맞지 않는 드롭은 본 세트로 바꿈 */
fun List<WorkoutSet>.fixKinds(): List<WorkoutSet> = fold(emptyList()) { fixed, set ->
    val previous = fixed.lastOrNull()
    fixed + if (set.kind == SetKind.Drop && (previous == null || previous.kind == SetKind.Warmup)) set.copy(kind = SetKind.Main) else set
}

fun List<WorkoutSet>.withKind(id: String, kind: SetKind): List<WorkoutSet> =
    map { if (it.id == id) it.copy(kind = kind) else it }.fixKinds()

/** 이 세트를 드롭으로 바꿀 수 있는지 */
fun List<WorkoutSet>.canBeDrop(id: String): Boolean {
    val i = indexOfFirst { it.id == id }
    return i > 0 && this[i - 1].kind != SetKind.Warmup
}

/** 본 세트를 지우면 바로 뒤 첫 드롭이 본 세트가 됨 */
fun List<WorkoutSet>.without(id: String): List<WorkoutSet> {
    val i = indexOfFirst { it.id == id }
    if (i < 0) return this
    val left = toMutableList().apply { removeAt(i) }
    val next = left.getOrNull(i)
    if (this[i].isMain && next?.kind == SetKind.Drop) left[i] = next.copy(kind = SetKind.Main)
    return left.fixKinds()
}

/** [index] 세트와 뒤에 이어진 드롭까지 지난 자리 */
fun List<WorkoutSet>.groupEnd(index: Int): Int {
    var i = index + 1
    while (getOrNull(i)?.kind == SetKind.Drop) i++
    return i
}

/** 완료한 세트만 남김. 본 세트를 하지 않고 드롭만 했으면 첫 드롭이 본 세트 */
fun List<WorkoutSet>.onlyDone(): List<WorkoutSet> {
    var lost = false
    return mapNotNull { set ->
        var kept = set
        when {
            set.isMain -> lost = !set.done
            set.kind == SetKind.Warmup -> lost = false
            set.done && lost -> {
                kept = set.copy(kind = SetKind.Main)
                lost = false
            }
        }
        kept.takeIf { it.done }
    }.fixKinds()
}

private fun List<WorkoutSet>.insert(at: Int, set: WorkoutSet) = toMutableList().apply { add(at, set) }.fixKinds()

private fun WorkoutSet.again(kind: SetKind = this.kind) = copy(id = newId(), kind = kind, done = false, doneAt = null)

/** 마지막 본 세트와 같은 값으로 하나 더 */
fun List<WorkoutSet>.plusNext(blank: WorkoutSet): List<WorkoutSet> =
    this + ((lastOrNull { it.isMain } ?: lastOrNull())?.again(SetKind.Main) ?: blank)

/** 같은 값으로 하나 더. 이미 끝낸 세트 앞에는 넣지 않음 */
fun List<WorkoutSet>.plusCopy(id: String): List<WorkoutSet> {
    val i = indexOfFirst { it.id == id }
    if (i < 0) return this
    var at = if (this[i].kind == SetKind.Drop) groupEnd(i) else maxOf(i, indexOfLast { it.done }) + 1
    while (getOrNull(at)?.kind == SetKind.Drop) at++
    return insert(at, this[i].again())
}

fun List<WorkoutSet>.plusDrop(id: String): List<WorkoutSet> {
    val i = indexOfFirst { it.id == id }
    if (i < 0) return this
    val at = groupEnd(i)
    return insert(at, this[at - 1].again(SetKind.Drop))
}

fun List<WorkoutSet>.plusWarmup(blank: WorkoutSet): List<WorkoutSet> {
    val at = if (any { it.done }) groupEnd(indexOfLast { it.done }) else indexOfFirst { it.isMain }.let { if (it < 0) size else it }
    return insert(at, lastOrNull { it.kind == SetKind.Warmup }?.again() ?: blank.copy(kind = SetKind.Warmup))
}

fun blankSet(exercise: Exercise, unit: WeightUnit) =
    WorkoutSet(newId(), unit = if (exercise.type.hasWeight) unit else WeightUnit.Kg)
