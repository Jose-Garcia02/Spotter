package com.josegarcia.appgym.ui.stats

import android.app.Application
import androidx.annotation.NonNull
import androidx.compose.runtime.Immutable
import androidx.lifecycle.*
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.models.PerformanceComparison
import com.josegarcia.appgym.data.queries.WorkoutDao
import com.josegarcia.appgym.data.tables.*
import com.josegarcia.appgym.util.Constants
import java.text.SimpleDateFormat
import java.util.*

class PerformanceViewModel(@NonNull application: Application) : AndroidViewModel(application) {

    @Immutable
    data class PerformanceDates(
        val currentDate: String = "",
        val previousDate: String = ""
    )

    private val workoutDao: WorkoutDao = AppDatabase.getDatabase(application).workoutDao()
    private val comparisonResults = MutableLiveData<List<PerformanceComparison>>()
    private val routinesWithHistory = MutableLiveData<List<String>>()
    private val comparisonHeader = MutableLiveData<String>()
    private val comparisonDates = MutableLiveData<PerformanceDates?>(null)
    private val isLoading = MutableLiveData(false)

    @Volatile
    private var activeRoutine: String? = null

    fun getComparisonResults(): LiveData<List<PerformanceComparison>> = comparisonResults
    fun getRoutinesWithHistory(): LiveData<List<String>> = routinesWithHistory
    fun getComparisonHeader(): LiveData<String> = comparisonHeader
    fun getComparisonDates(): LiveData<PerformanceDates?> = comparisonDates
    fun getIsLoading(): LiveData<Boolean> = isLoading

    fun loadRoutines() {
        AppDatabase.databaseWriteExecutor.execute {
            val routines = workoutDao.getRoutineNamesWithHistory()
                .filterNot { it.trim().equals(Constants.ROUTINE_FREE, ignoreCase = true) }
            routinesWithHistory.postValue(routines)
        }
    }

    fun compareCurrentVsPrevious(routineName: String) {
        activeRoutine = routineName
        isLoading.value = true
        AppDatabase.databaseWriteExecutor.execute {
            val history = workoutDao.getSessionsForRoutine(routineName, 2)
            if (activeRoutine != routineName) return@execute

            if (history.size < 2) {
                if (activeRoutine == routineName) {
                    comparisonDates.postValue(null)
                    comparisonHeader.postValue("No hay sesiones previas de $routineName para comparar.")
                    comparisonResults.postValue(emptyList())
                    isLoading.postValue(false)
                }
                return@execute
            }

            val current: WorkoutSession = history[0] // The most recent
            val previous: WorkoutSession = history[1] // The one before

            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            val dateCur = sdf.format(Date(current.date))
            val datePrev = sdf.format(Date(previous.date))

            val currentSets = workoutDao.getSetsForSession(current.id)
            val previousSets = workoutDao.getSetsForSession(previous.id)

            val results = ArrayList<PerformanceComparison>()

            // Group sets by exercise name to display them with a header
            val groupedCurrent = HashMap<String, MutableList<ExerciseSet>>()
            // To maintain order, we keep a list of unique names as they appear
            val orderedExercises = ArrayList<String>()
            for (set in currentSets) {
                val exName = set.exerciseName ?: continue
                if (!groupedCurrent.containsKey(exName)) {
                    groupedCurrent[exName] = ArrayList()
                    orderedExercises.add(exName)
                }
                groupedCurrent[exName]?.add(set)
            }

            for (exerciseName in orderedExercises) {
                // Add Header flag object
                val header = PerformanceComparison()
                header.isHeader = true
                header.exerciseName = exerciseName
                results.add(header)

                val setsForExercise = groupedCurrent[exerciseName].orEmpty()
                for (currentSet in setsForExercise) {
                    var prevSet: ExerciseSet? = null
                    for (s in previousSets) {
                        if (s.exerciseName.equals(exerciseName, ignoreCase = true) &&
                            s.setOrder == currentSet.setOrder
                        ) {
                            prevSet = s
                            break
                        }
                    }

                    val comp = PerformanceComparison()
                    comp.isHeader = false
                    comp.exerciseName = exerciseName // Keep track if needed
                    comp.setOrder = currentSet.setOrder
                    comp.currentWeight = currentSet.weight
                    comp.currentReps = currentSet.reps
                    comp.unit = currentSet.unit ?: "kg"

                    if (prevSet == null) {
                        comp.status = "NUEVO"
                        comp.previousWeight = 0.0
                        comp.previousReps = 0
                    } else {
                        comp.previousWeight = prevSet.weight
                        comp.previousReps = prevSet.reps
                        comp.status = when {
                            currentSet.weight > prevSet.weight -> "MEJORA"
                            currentSet.weight < prevSet.weight -> "EMPEORA"
                            currentSet.reps > prevSet.reps -> "MEJORA"
                            currentSet.reps < prevSet.reps -> "EMPEORA"
                            else -> "MANTIENE"
                        }
                    }
                    results.add(comp)
                }
            }
            if (activeRoutine == routineName) {
                comparisonDates.postValue(PerformanceDates(dateCur, datePrev))
                comparisonHeader.postValue("Comparando $routineName ($dateCur vs $datePrev)")
                comparisonResults.postValue(results)
                isLoading.postValue(false)
            }
        }
    }
}
