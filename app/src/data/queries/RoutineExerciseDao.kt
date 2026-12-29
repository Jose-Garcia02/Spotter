package com.josegarcia.appgym.data.queries

import androidx.room.*
import com.josegarcia.appgym.data.tables.RoutineExercise

@Dao
interface RoutineExerciseDao {
    @Insert
    fun insertAll(exercises: List<RoutineExercise>)

    @Query("SELECT * FROM routine_exercises WHERE routineId = :routineId ORDER BY `order` ASC")
    fun getExercisesForRoutine(routineId: Int): List<RoutineExercise>

    // Helper to get by name directly via join, simplifying calling code
    @Query("SELECT re.* FROM routine_exercises re INNER JOIN routines r ON re.routineId = r.id WHERE r.name = :routineName ORDER BY re.`order` ASC")
    fun getExercisesForRoutineByName(routineName: String): List<RoutineExercise>

    @Delete
    fun delete(routineExercise: RoutineExercise)

    @Update
    fun update(exercise: RoutineExercise)
}
