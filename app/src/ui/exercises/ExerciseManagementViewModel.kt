package com.josegarcia.appgym.ui.exercises

import android.app.Application
import androidx.lifecycle.*
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.queries.ExerciseCatalogDao
import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.util.ExerciseUtils

class ExerciseManagementViewModel(application: Application) : AndroidViewModel(application) {

    private val dao: ExerciseCatalogDao
    val allExercises: LiveData<List<ExerciseCatalog>>

    init {
        val db = AppDatabase.getDatabase(application)
        dao = db.exerciseCatalogDao()
        allExercises = dao.getAllActive()
    }

    fun insertExercise(name: String, unit: String, muscleTag: String) {
        AppDatabase.databaseWriteExecutor.execute {
            val exercise = ExerciseCatalog(
                name = name.trim(),
                defaultUnit = ExerciseUtils.normalizeUnitForStorage(unit),
                muscleTag = normalizeMuscleTag(muscleTag)
            )
            dao.insert(exercise)
        }
    }

    fun updateExercise(existing: ExerciseCatalog, name: String, unit: String, muscleTag: String) {
        AppDatabase.databaseWriteExecutor.execute {
            val updated = existing.copy(
                name = name.trim(),
                defaultUnit = ExerciseUtils.normalizeUnitForStorage(unit),
                muscleTag = normalizeMuscleTag(muscleTag),
                updatedAt = System.currentTimeMillis()
            )
            dao.update(updated)
        }
    }

    fun deleteExercise(id: Long) {
        AppDatabase.databaseWriteExecutor.execute {
            dao.deleteById(id)
        }
    }
}
