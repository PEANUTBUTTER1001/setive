package com.setive.core.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.health.BodyWeight
import com.setive.core.domain.health.HealthSettings
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.settings.TextSize
import com.setive.core.domain.settings.ThemeChoice
import com.setive.core.domain.workout.PlateSetup
import com.setive.core.domain.workout.Records
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.RoutineItem
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutItem
import com.setive.core.domain.workout.recentFirst
import java.time.LocalDate

@Database(
    entities = [
        ExerciseRow::class,
        RoutineRow::class, RoutineItemRow::class, RoutineSetRow::class,
        WorkoutRow::class, WorkoutItemRow::class, WorkoutSetRow::class,
        SettingRow::class, ExerciseRestRow::class,
        BodyWeightRow::class, HealthRow::class,
    ],
    version = RecordDatabase.VERSION,
)
abstract class RecordDatabase : RoomDatabase() {
    abstract fun records(): RecordDao

    companion object {
        const val VERSION = 3

        /** 설정을 기록과 함께 저장. 원래 있던 표는 건드리지 않음 */
        val addSettings = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE `setting` (`id` INTEGER NOT NULL, `unit` TEXT NOT NULL, `restSec` INTEGER NOT NULL, `autoRest` INTEGER NOT NULL, " +
                        "`announceBest` INTEGER NOT NULL, `theme` TEXT NOT NULL, `textSize` TEXT NOT NULL, `barKg` REAL NOT NULL, `smithKg` REAL, " +
                        "`ownedKg` TEXT NOT NULL, `barLb` REAL NOT NULL, `smithLb` REAL, `ownedLb` TEXT NOT NULL, `lastBackupAt` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE TABLE `exercise_rest` (`exerciseId` TEXT NOT NULL, `sec` INTEGER NOT NULL, PRIMARY KEY(`exerciseId`))")
            }
        }

        /** 체중, 실제 중량 표시, 건강 데이터 연결. 원래 있던 값은 건드리지 않음 */
        val addWeights = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `setting` ADD COLUMN `realWeight` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE TABLE `body_weight` (`day` TEXT NOT NULL, `value` REAL NOT NULL, `unit` TEXT NOT NULL, PRIMARY KEY(`day`))")
                db.execSQL(
                    "CREATE TABLE `health` (`id` INTEGER NOT NULL, `enabled` INTEGER NOT NULL, `stepGoal` INTEGER NOT NULL, `remindMissed` INTEGER NOT NULL, " +
                        "`skipped` TEXT NOT NULL, `since` INTEGER, `denied` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
            }
        }
    }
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
        val setting = settings().firstOrNull()
        return Records(
            routines = routines().map { Routine(it.id, it.name, routineItems[it.id].orEmpty()) },
            workouts = workouts.filter { it.endAt != null }.recentFirst(),
            active = workouts.firstOrNull { it.endAt == null },
            customExercises = exercises().map(::exercise),
            settings = setting?.let(::settings) ?: Settings(),
            restByExercise = rests().associate { it.exerciseId to it.sec },
            lastBackupAt = setting?.lastBackupAt,
            weights = weights().map { BodyWeight(LocalDate.parse(it.day), it.value, WeightUnit.valueOf(it.unit)) },
            health = health().firstOrNull()?.let(::health) ?: HealthSettings(),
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
        if (saved.settings != next.settings || saved.lastBackupAt != next.lastBackupAt) putSetting(row(next.settings, next.lastBackupAt))
        if (saved.restByExercise != next.restByExercise) {
            deleteRests()
            addRests(next.restByExercise.map { (id, sec) -> ExerciseRestRow(id, sec) })
        }
        if (saved.weights != next.weights) {
            deleteWeights()
            addWeights(next.weights.map { BodyWeightRow(it.day.toString(), it.value, it.unit.name) })
        }
        if (saved.health != next.health) {
            putHealth(next.health.let { HealthRow(0, it.on, it.stepGoal, it.remindMissed, it.skipped.joinToString(","), it.since, it.denied) })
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

    private fun settings(row: SettingRow) = Settings(
        unit = WeightUnit.valueOf(row.unit),
        restSec = row.restSec,
        autoRest = row.autoRest,
        announceBest = row.announceBest,
        plates = mapOf(
            WeightUnit.Kg to PlateSetup(row.barKg, row.smithKg, row.ownedKg.plates()),
            WeightUnit.Lb to PlateSetup(row.barLb, row.smithLb, row.ownedLb.plates()),
        ),
        theme = ThemeChoice.valueOf(row.theme),
        textSize = TextSize.valueOf(row.textSize),
        realWeight = row.realWeight,
    )

    private fun health(row: HealthRow) = HealthSettings(
        row.enabled, row.stepGoal, row.remindMissed, row.skipped.split(',').filter { it.isNotEmpty() }.map { it.toLong() }.toSet(), row.since, row.denied,
    )

    private fun String.plates() = split(',').filter { it.isNotEmpty() }.map { it.toDouble() }

    private fun row(it: Settings, lastBackupAt: Long?): SettingRow {
        val kg = it.plates.getValue(WeightUnit.Kg)
        val lb = it.plates.getValue(WeightUnit.Lb)
        return SettingRow(
            id = 0, it.unit.name, it.restSec, it.autoRest, it.announceBest, it.theme.name, it.textSize.name,
            kg.bar, kg.smithBar, kg.owned.joinToString(","), lb.bar, lb.smithBar, lb.owned.joinToString(","), lastBackupAt, it.realWeight,
        )
    }

    @Query("SELECT * FROM setting") protected abstract fun settings(): List<SettingRow>
    @Query("SELECT * FROM exercise_rest") protected abstract fun rests(): List<ExerciseRestRow>
    @Insert(onConflict = OnConflictStrategy.REPLACE) protected abstract fun putSetting(row: SettingRow)
    @Insert protected abstract fun addRests(rows: List<ExerciseRestRow>)
    @Query("DELETE FROM exercise_rest") protected abstract fun deleteRests()

    @Query("SELECT * FROM body_weight ORDER BY day DESC") protected abstract fun weights(): List<BodyWeightRow>
    @Insert protected abstract fun addWeights(rows: List<BodyWeightRow>)
    @Query("DELETE FROM body_weight") protected abstract fun deleteWeights()
    @Query("SELECT * FROM health") protected abstract fun health(): List<HealthRow>
    @Insert(onConflict = OnConflictStrategy.REPLACE) protected abstract fun putHealth(row: HealthRow)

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
