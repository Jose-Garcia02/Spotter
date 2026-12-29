package com.josegarcia.appgym.data.queries

import androidx.lifecycle.LiveData
import androidx.room.*
import com.josegarcia.appgym.data.tables.ExerciseCatalog

@Dao
interface ExerciseCatalogDao {
    @Insert
    fun insert(exercise: ExerciseCatalog): Long

    @Insert
    fun insertAll(exercises: List<ExerciseCatalog>): List<Long>

    @Update
    fun update(exercise: ExerciseCatalog)

    @Query("SELECT * FROM exercise_catalog WHERE isActive = 1 ORDER BY muscleTag, name ASC")
    fun getAllActive(): LiveData<List<ExerciseCatalog>>

    @Query("SELECT * FROM exercise_catalog WHERE isActive = 1 AND muscleTag = :muscleTag ORDER BY name ASC")
    fun getByMuscleTag(muscleTag: String): List<ExerciseCatalog>

    @Query("SELECT * FROM exercise_catalog WHERE name = :name LIMIT 1")
    fun getByName(name: String): ExerciseCatalog?

    @Query("UPDATE exercise_catalog SET isActive = 0 WHERE id = :id")
    fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM exercise_catalog")
    fun getCount(): Int
}
