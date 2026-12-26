package com.setive.core.domain.health

import java.time.LocalDate

/** 건강 데이터에서 읽는 정보. 휴대폰이 하나씩 따로 허용함 */
enum class HealthItem(val label: String) {
    Steps("걸음수"), Exercise("운동"), Distance("거리"), Speed("속도"), Calories("칼로리"),
    Oxygen("최대산소섭취량"), HeartRate("심박수"), Weight("체중"), BodyFat("체지방"), Sleep("수면"),
}

/** 휴대폰에서 건강 데이터를 모아 두는 Health Connect의 상태 */
enum class HealthApp { Ready, Missing, Outdated, Unsupported }

/** 휴대폰이 허용한 범위 */
data class HealthAccess(
    val app: HealthApp,
    /** 읽도록 허용한 정보 */
    val items: Set<HealthItem> = emptySet(),
    /** 연결하기 30일보다 전의 기록까지 허용했는지 */
    val history: Boolean = false,
    /** 30일보다 전의 기록을 허용하는 기능이 있는 휴대폰인지 */
    val canAskHistory: Boolean = true,
)

/** 운동의 종류. 걷기와 기타 운동은 유산소로 세지 않음 */
enum class Activity(val label: String, val cardio: Boolean = true) {
    Run("달리기"), Treadmill("러닝머신"), Walk("걷기", cardio = false), Bike("자전거"), Swim("수영"), Lift("근력 운동", cardio = false),
    Hike("등산"), Elliptical("일립티컬"), Row("로잉"), Stairs("계단 오르기"),

    /** 위에 없는 종류 */
    Other("기타 운동", cardio = false),
    ;

    /** 1km를 가는 데 걸린 시간으로 빠르기를 견주는 종류 */
    val hasPace get() = this == Run || this == Treadmill
}

/** 다른 앱이 남긴 운동 하나. 허용하지 않았거나 재지 않은 값과 아직 읽지 않은 값은 null */
data class WatchWorkout(
    val id: String,
    val type: Activity,
    val startAt: Long,
    val endAt: Long,
    /** 기록을 남긴 앱의 이름 */
    val app: String,
    val meters: Double? = null,
    val calories: Int? = null,
    val heartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val oxygen: Double? = null,
    /** 1km마다 걸린 시간(초) */
    val splits: List<Int> = emptyList(),
) {
    val durationMs get() = endAt - startAt
}

/** 운동 하나를 따로 읽어야 아는 값 */
data class WatchDetail(val meters: Double? = null, val calories: Int? = null, val heartRate: Int? = null, val maxHeartRate: Int? = null)

data class WatchWeight(val at: Long, val app: String, val kg: Double?, val fat: Double?)

data class WatchSleep(val startAt: Long, val endAt: Long, val app: String)

/** 한 시점의 심박 */
data class Beat(val at: Long, val rate: Int)

/** 가장 최근 자료의 시각과 그 자료를 남긴 앱 */
data class LastData(val at: Long, val app: String)

/** 읽은 자료. 화면에 표시하는 데만 쓰고 저장하지 않음 */
data class HealthData(
    /** 자료가 있는 날만 */
    val steps: Map<LocalDate, Int> = emptyMap(),
    val workouts: List<WatchWorkout> = emptyList(),
    val weights: List<WatchWeight> = emptyList(),
    val sleeps: List<WatchSleep> = emptyList(),
    /** 걸음수와 심박수의 마지막 자료 */
    val synced: LastData? = null,
) {
    val last: LastData? get() = (workouts.map { LastData(it.endAt, it.app) } + weights.map { LastData(it.at, it.app) } + listOfNotNull(synced)).maxByOrNull { it.at }
}

/** 휴대폰에 모인 건강 데이터를 읽기만 함 */
interface HealthSource {
    /** 확인하지 못했으면 null */
    suspend fun access(): HealthAccess?

    /** [from]부터 지금까지 [items]에 든 정보만. 읽지 못했으면 null */
    suspend fun read(from: Long, items: Set<HealthItem>): HealthData?

    /** 운동마다 거리, 칼로리, 심박 가운데 [items]에 든 것. 읽지 못했으면 null */
    suspend fun details(workouts: List<WatchWorkout>, items: Set<HealthItem>): Map<String, WatchDetail>?

    /** 1km마다 걸린 시간(초). 속도로 계산할 수 없으면 비어 있고, 읽지 못했으면 null */
    suspend fun splits(workout: WatchWorkout): List<Int>?
}
