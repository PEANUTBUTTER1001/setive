package com.setive.core.domain.workout

import com.setive.core.domain.exercise.Exercise
import kotlinx.coroutines.flow.StateFlow

/** 앱에 들어 있는 종목과 기본 루틴 */
class Library(val exercises: List<Exercise>, val starters: List<Starter>)

/** 휴대폰에 저장하는 운동 자료 전체 */
data class Records(
    val routines: List<Routine> = emptyList(),
    /** 끝낸 운동. 최근에 시작한 순 */
    val workouts: List<Workout> = emptyList(),
    val active: Workout? = null,
    val customExercises: List<Exercise> = emptyList(),
) {
    /** 읽지 못하던 기록을 되찾았을 때 그 사이에 쌓인 기록과 합침. 진행 중인 운동이 둘이면 되찾은 쪽을 끝낸 것으로 처리 */
    fun mergedWith(found: Records): Records {
        val left = found.active?.takeIf { active != null && it.anyDone }?.let { it.finished(it.lastDoneAt ?: it.startAt) }
        return Records(
            routines = (routines + found.routines).distinctBy { it.id },
            workouts = (workouts + listOfNotNull(left) + found.workouts).distinctBy { it.id }.recentFirst(),
            active = active ?: found.active,
            customExercises = (customExercises + found.customExercises).distinctBy { it.id },
        )
    }
}

fun List<Workout>.recentFirst() = sortedByDescending { it.startAt }

private val Workout.lastDoneAt get() = items.flatMap { it.sets }.mapNotNull { it.doneAt }.maxOrNull()

enum class LoadProblem {
    /** 기록 파일을 열지 못함. 파일은 그대로 있음 */
    Unavailable,
    /** 손상된 기록 파일을 따로 보관하고 새로 시작함 */
    Damaged,
}

sealed interface RecordState {
    data object Loading : RecordState

    data class Ready(
        val records: Records,
        val exercises: Exercises,
        /** 마지막 변경이 저장되지 않음. 값은 화면에 그대로 있음 */
        val saveFailed: Boolean = false,
        val problem: LoadProblem? = null,
    ) : RecordState
}

/** 운동 자료의 유일한 보관소. 한 번에 바꾼 내용은 전부 저장되거나 전부 저장되지 않는다 */
interface RecordStore {
    val state: StateFlow<RecordState>

    /** 화면에 바로 보이고 곧이어 저장됨. 읽기를 마치기 전에는 아무 일도 하지 않음 */
    fun change(block: (Records) -> Records)

    /** 저장에 성공했을 때만 화면에 반영. 실패하면 false이고 아무것도 바뀌지 않음 */
    suspend fun commit(block: (Records) -> Records): Boolean

    /** 저장하지 못한 내용을 다시 저장. 이번에도 실패하면 false */
    suspend fun retrySave(): Boolean

    /** 열지 못했거나 따로 보관한 기록 파일을 다시 읽음. 읽지 못하면 false */
    suspend fun retryLoad(): Boolean

    /** 손상 안내를 닫음. 보관한 파일은 남겨 둠 */
    fun closeProblem()
}

val RecordStore.ready get() = state.value as? RecordState.Ready
