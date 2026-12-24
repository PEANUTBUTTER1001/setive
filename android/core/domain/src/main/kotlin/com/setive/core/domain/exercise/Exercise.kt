package com.setive.core.domain.exercise

/** 세트에 적는 값의 종류 */
enum class RecordType(val label: String) {
    Weight("중량 × 횟수"),
    Bodyweight("맨몸 × 횟수"),
    AddedWeight("추가 중량 × 횟수"),
    AssistedWeight("보조 중량 × 횟수"),
    Time("시간"),
    ;

    val hasWeight get() = this == Weight || this == AddedWeight || this == AssistedWeight
    val hasReps get() = this != Time
    val hasTime get() = this == Time
}

data class Exercise(
    /** 기본 종목은 e로, 사용자가 만든 종목은 c로 시작. 바뀌지 않음 */
    val id: String,
    val name: String,
    val part: BodyPart,
    val equipment: Equipment,
    val type: RecordType,
    val english: String = "",
    val helpers: List<BodyPart> = emptyList(),
    val aliases: List<String> = emptyList(),
    /** 동작 그림의 이름 */
    val motion: String = STANDING,
    val custom: Boolean = false,
    /** 목록에서 숨김. 지난 기록과 루틴에서는 계속 쓰임 */
    val archived: Boolean = false,
) {
    /** 원판 계산기를 쓸 수 있는 종목 */
    val usesPlates get() = type == RecordType.Weight && (equipment == Equipment.Barbell || equipment == Equipment.Smith)
}

/** 이름, 영문, 줄임말로 찾음. 띄어쓰기, 붙임표, 대소문자는 구분하지 않음 */
fun Exercise.matches(query: String): Boolean {
    val q = query.squeezed()
    return q.isEmpty() || (listOf(name, english) + aliases).any { q in it.squeezed() }
}

private fun String.squeezed() = filterNot { it.isWhitespace() || it == '-' }.lowercase()

/** 새 종목의 그림으로 고를 수 있는 같은 부위의 기본 종목. 같은 기구를 쓰는 종목부터, 동작마다 하나씩 */
fun List<Exercise>.motionChoices(part: BodyPart, equipment: Equipment): List<Exercise> =
    filter { !it.custom && it.part == part && it.motion != STANDING }.sortedByDescending { it.equipment == equipment }.distinctBy { it.motion }

/** 동작을 직접 고르지 않았을 때의 그림 */
fun List<Exercise>.suggestedMotion(part: BodyPart, equipment: Equipment) = motionChoices(part, equipment).firstOrNull()?.motion ?: STANDING

const val STANDING = "stand"
