package com.setive.core.domain.health

/** 건강 데이터 연결에 관해 저장하는 값. 읽은 자료는 저장하지 않음. 휴대폰마다 다르므로 백업에는 넣지 않음 */
data class HealthSettings(
    val on: Boolean = false,
    /** 하루 걸음 목표. 0이면 없음 */
    val stepGoal: Int = 0,
    /** 워치에만 있는 근력 운동을 홈에서 알림 */
    val remindMissed: Boolean = true,
    /** 다시 알리지 않을 워치 운동의 시작 시각 */
    val skipped: Set<Long> = emptySet(),
    /** 처음 허용했을 때 읽을 수 있던 첫날의 시작 */
    val since: Long? = null,
    /** 권한 창을 허용 없이 닫은 횟수. 두 번이면 휴대폰이 창을 다시 열지 않음 */
    val denied: Int = 0,
) {
    /** 모든 기록을 지운 뒤에도 남기는 값. 휴대폰의 권한 상태를 따름 */
    fun wiped() = HealthSettings(since = since, denied = denied)

    companion object {
        val GOALS = listOf(0, 6_000, 8_000, 10_000)

        /** 0은 목표 없음. 읽을 수 없거나 범위를 벗어나면 null */
        fun parseGoal(text: String): Int? = text.toIntOrNull()?.takeIf { it == 0 || it in 1_000..50_000 }
    }
}
