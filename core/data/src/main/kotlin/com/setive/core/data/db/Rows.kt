package com.setive.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.WorkoutSet

/*
 * 저장 형식. 열거형은 이름으로 저장하므로 코드에서 이름을 바꾸면 이전 기록을 읽지 못한다.
 * position은 목록 안의 순서
 */

/** 사용자가 만든 종목 */
@Entity(tableName = "exercise")
data class ExerciseRow(
    @PrimaryKey val id: String,
    val position: Int,
    val name: String,
    val part: String,
    /** 쉼표로 이은 부위 이름 */
    val helpers: String,
    val equipment: String,
    val type: String,
    /** 줄바꿈으로 이은 다른 이름 */
    val aliases: String,
    val motion: String,
    val archived: Boolean,
)

@Entity(tableName = "routine")
data class RoutineRow(@PrimaryKey val id: String, val position: Int, val name: String)

@Entity(
    tableName = "routine_item",
    foreignKeys = [ForeignKey(RoutineRow::class, ["id"], ["routineId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("routineId")],
)
data class RoutineItemRow(
    @PrimaryKey val id: String,
    val routineId: String,
    val position: Int,
    val exerciseId: String,
    val restSec: Int?,
    val goalSetAt: Long,
)

@Entity(
    tableName = "routine_set",
    foreignKeys = [ForeignKey(RoutineItemRow::class, ["id"], ["itemId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("itemId")],
)
data class RoutineSetRow(@PrimaryKey val id: String, val itemId: String, val position: Int, @Embedded val value: SetValue)

/** 운동 한 회. endAt이 비어 있으면 진행 중 */
@Entity(tableName = "workout")
data class WorkoutRow(
    @PrimaryKey val id: String,
    val name: String,
    val startAt: Long,
    val endAt: Long?,
    /** 지운 루틴일 수도 있어 연결을 강제하지 않음 */
    val routineId: String?,
    val note: String,
)

@Entity(
    tableName = "workout_item",
    foreignKeys = [ForeignKey(WorkoutRow::class, ["id"], ["workoutId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("workoutId")],
)
data class WorkoutItemRow(
    @PrimaryKey val id: String,
    val workoutId: String,
    val position: Int,
    val exerciseId: String,
    val restSec: Int?,
    val note: String,
    val newGoal: Boolean,
)

@Entity(
    tableName = "workout_set",
    foreignKeys = [ForeignKey(WorkoutItemRow::class, ["id"], ["itemId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("itemId")],
)
data class WorkoutSetRow(
    @PrimaryKey val id: String,
    val itemId: String,
    val position: Int,
    @Embedded val value: SetValue,
    val done: Boolean,
    val doneAt: Long?,
)

/** 설정 한 줄. 버전 2에서 추가 */
@Entity(tableName = "setting")
data class SettingRow(
    @PrimaryKey val id: Int,
    val unit: String,
    val restSec: Int,
    val autoRest: Boolean,
    val announceBest: Boolean,
    val theme: String,
    val textSize: String,
    val barKg: Double,
    val smithKg: Double?,
    /** 쉼표로 이은 원판 */
    val ownedKg: String,
    val barLb: Double,
    val smithLb: Double?,
    val ownedLb: String,
    val lastBackupAt: Long?,
    /** 버전 3에서 추가 */
    @ColumnInfo(defaultValue = "1") val realWeight: Boolean,
)

/** 직접 기록한 체중. day는 2026-12-24. 버전 3에서 추가 */
@Entity(tableName = "body_weight")
data class BodyWeightRow(@PrimaryKey val day: String, val value: Double, val unit: String)

/** 건강 데이터 연결 한 줄. 읽은 자료는 저장하지 않음. 버전 3에서 추가 */
@Entity(tableName = "health")
data class HealthRow(
    @PrimaryKey val id: Int,
    val enabled: Boolean,
    val stepGoal: Int,
    val remindMissed: Boolean,
    /** 쉼표로 이은 시각 */
    val skipped: String,
    val since: Long?,
    val denied: Int,
)

/** 종목의 기본 휴식. 버전 2에서 추가 */
@Entity(tableName = "exercise_rest")
data class ExerciseRestRow(@PrimaryKey val exerciseId: String, val sec: Int)

/** 입력한 글자 그대로의 값과 입력할 때의 중량 단위 */
data class SetValue(val kind: String, val weight: String, val unit: String, val reps: String, val seconds: String) {
    fun toSet(id: String, done: Boolean = false, doneAt: Long? = null) =
        WorkoutSet(id, SetKind.valueOf(kind), weight, WeightUnit.valueOf(unit), reps, seconds, done, doneAt)

    companion object {
        fun of(set: WorkoutSet) = SetValue(set.kind.name, set.weight, set.unit.name, set.reps, set.seconds)
    }
}
