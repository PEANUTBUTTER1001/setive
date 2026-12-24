package com.setive.core.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.RoutineItem
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.recentFirst

@Database(
    entities = [
        ExerciseRow::class,
        RoutineRow::class, RoutineItemRow::class, RoutineSetRow::class,
        WorkoutRow::class, WorkoutItemRow::class, WorkoutSetRow::class,
    ],
    version = 1,
)
abstract class RecordDatabase : RoomDatabase() {
    abstract fun records(): RecordDao
}

@Dao
abstract class RecordDao {
    @Transaction
    open fun read(): Records {
        val routineSets = routineSets().groupBy({ it.itemId }) { it.value.toSet(it.id) }
        val routineItems = routineItems().groupBy({ it.routineId }) {
            RoutineItem(it.id, it.exerciseId, routineSets[it.id].orEmpty(), it.restSec, it.goalSetAt)
        }
        val workoutSets = workoutSets().groupBy({ it.itemId }) { it.value.toSet(it.id, it.done, it.doneAt) }
        val workoutItems = workoutItems().groupBy({ it.workoutId }) {
            WorkoutItem(it.id, it.exerciseId, workoutSets[it.id].orEmpty(), it.restSec, it.note, it.newGoal)
        }
        val workouts = workouts().map { Workout(it.id, it.name, it.startAt, it.endAt, it.routineId, it.note, workoutItems[it.id].orEmpty()) }
        return Records(
            routines = routines().map { Routine(it.id, it.name, routineItems[it.id].orEmpty()) },
            workouts = workouts.filter { it.endAt != null }.recentFirst(),
            active = workouts.firstOrNull { it.endAt == null },
            customExercises = exercises().map(::exercise),
        )
    }

    /** [saved]에서 [next]로 달라진 부분만 씀. 도중에 실패하면 아무것도 바뀌지 않음 */
    @Transaction
    open fun write(saved: Records, next: Records) {
        if (saved.customExercises != next.customExercises) {
            deleteExercises()
            addExercises(next.customExercises.mapIndexed(::row))
        }
        if (saved.routines != next.routines) {
            (saved.routines - next.routines.toSet()).forEach { deleteRoutine(it.id) }
            next.routines.forEachIndexed { i, routine -> writeRoutine(i, routine, saved.routines) }
        }
        val before = saved.all.associateBy { it.id }
        val after = next.all
        (before.keys - after.map { it.id }.toSet()).forEach(::deleteWorkout)
        after.filter { before[it.id] != it }.forEach { workout ->
            deleteWorkout(workout.id)
            addWorkout(WorkoutRow(workout.id, workout.name, workout.startAt, workout.endAt, workout.routineId, workout.note))
            addWorkoutItems(workout.items.mapIndexed { i, it -> WorkoutItemRow(it.id, workout.id, i, it.exerciseId, it.restSec, it.note, it.newGoal) })
            addWorkoutSets(workout.items.flatMap { item -> item.sets.mapIndexed { i, it -> WorkoutSetRow(it.id, item.id, i, SetValue.of(it), it.done, it.doneAt) } })
        }
    }

    private val Records.all get() = workouts + listOfNotNull(active)

    private fun writeRoutine(position: Int, routine: Routine, saved: List<Routine>) {
        if (routine in saved) return moveRoutine(routine.id, position)
        addRoutine(RoutineRow(routine.id, position, routine.name))
        addRoutineItems(routine.items.mapIndexed { i, it -> RoutineItemRow(it.id, routine.id, i, it.exerciseId, it.restSec, it.goalSetAt) })
        addRoutineSets(routine.items.flatMap { item -> item.sets.mapIndexed { i, it -> RoutineSetRow(it.id, item.id, i, SetValue.of(it)) } })
    }

    private fun exercise(row: ExerciseRow) = Exercise(
        id = row.id,
        name = row.name,
        part = BodyPart.valueOf(row.part),
        helpers = row.helpers.split(',').filter { it.isNotEmpty() }.map(BodyPart::valueOf),
        equipment = Equipment.valueOf(row.equipment),
        type = RecordType.valueOf(row.type),
        aliases = row.aliases.lines().filter { it.isNotEmpty() },
        motion = row.motion,
        custom = true,
        archived = row.archived,
    )

    private fun row(position: Int, it: Exercise) = ExerciseRow(
        it.id, position, it.name, it.part.name, it.helpers.joinToString(",") { part -> part.name },
        it.equipment.name, it.type.name, it.aliases.joinToString("\n"), it.motion, it.archived,
    )

    @Query("SELECT * FROM exercise ORDER BY position") protected abstract fun exercises(): List<ExerciseRow>
    @Query("SELECT * FROM routine ORDER BY position") protected abstract fun routines(): List<RoutineRow>
    @Query("SELECT * FROM routine_item ORDER BY position") protected abstract fun routineItems(): List<RoutineItemRow>
    @Query("SELECT * FROM routine_set ORDER BY position") protected abstract fun routineSets(): List<RoutineSetRow>
    @Query("SELECT * FROM workout") protected abstract fun workouts(): List<WorkoutRow>
    @Query("SELECT * FROM workout_item ORDER BY position") protected abstract fun workoutItems(): List<WorkoutItemRow>
    @Query("SELECT * FROM workout_set ORDER BY position") protected abstract fun workoutSets(): List<WorkoutSetRow>

    @Insert protected abstract fun addExercises(rows: List<ExerciseRow>)
    @Insert protected abstract fun addRoutine(row: RoutineRow)
    @Insert protected abstract fun addRoutineItems(rows: List<RoutineItemRow>)
    @Insert protected abstract fun addRoutineSets(rows: List<RoutineSetRow>)
    @Insert protected abstract fun addWorkout(row: WorkoutRow)
    @Insert protected abstract fun addWorkoutItems(rows: List<WorkoutItemRow>)
    @Insert protected abstract fun addWorkoutSets(rows: List<WorkoutSetRow>)

    @Query("UPDATE routine SET position = :position WHERE id = :id") protected abstract fun moveRoutine(id: String, position: Int)

    // 종목과 세트는 연결된 채로 함께 지워짐
    @Query("DELETE FROM exercise") protected abstract fun deleteExercises()
    @Query("DELETE FROM routine WHERE id = :id") protected abstract fun deleteRoutine(id: String)
    @Query("DELETE FROM workout WHERE id = :id") protected abstract fun deleteWorkout(id: String)
}
