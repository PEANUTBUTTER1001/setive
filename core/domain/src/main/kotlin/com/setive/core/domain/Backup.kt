package com.setive.core.domain

import com.setive.core.domain.timer.TimerOptions
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.Workout

/** 백업 파일 하나의 내용. 진행 중인 운동과 건강 데이터 연결은 넣지 않음 */
data class Backup(
    val exportedAt: Long,
    val records: Records,
    val alerts: TimerOptions,
    /** 체중을 기록하기 전의 앱이 만든 파일이면 false */
    val hasWeights: Boolean = true,
) {
    /** 이 백업으로 되돌린 기록. 파일에 없는 것은 [now]의 값을 그대로 둠 */
    fun restoredOver(now: Records) = records.copy(
        active = null, lastBackupAt = now.lastBackupAt, weights = if (hasWeights) records.weights else now.weights, health = now.health,
    )
}

/** 앱의 자료를 글자로 바꾸고 되돌림 */
interface RecordFormat {
    fun write(backup: Backup): String

    /** 다른 앱의 파일이거나 한 곳이라도 잘못된 값이 있으면 null */
    fun read(text: String): Backup?

    // 앱이 정리됐다가 돌아와도 편집을 이어서 하도록 초안을 보관할 때 씀
    fun writeRoutine(routine: Routine): String
    fun readRoutine(text: String): Routine
    fun writeWorkout(workout: Workout): String
    fun readWorkout(text: String): Workout
}
