package com.josegarcia.appgym.ui.workout

import android.content.Context
import android.os.*
import android.widget.Toast
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.*
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.queries.WorkoutDao
import com.josegarcia.appgym.data.tables.*
import com.josegarcia.appgym.util.*
import java.io.Serializable
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class SetUiState(
    val id: Long,
    val weight: Double = 0.0,
    val reps: Int = 0,
    val prevWeight: Double = 0.0,
    val prevReps: Int = 0
)

@Immutable
data class ExerciseUiState(
    val id: Long,
    val name: String,
    val unit: String = Constants.UNIT_KG,
    val sets: List<SetUiState> = emptyList()
)

class WorkoutViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val KEY_SESSION_ID = "session_id"
        private const val KEY_TIMESTAMP = "timestamp"
        private const val KEY_ROUTINE_NAME = "routine_name"

        const val PREFS_NAME = "workout_cache"
        const val KEY_EXERCISES = "cached_exercises"
        const val KEY_CACHE_SESSION_ID = "cached_session_id" // For editing existing sessions
        const val KEY_CACHE_TIMESTAMP = "cached_timestamp" // For maintaining original date

        private val nextId = AtomicLong(1L)
    }

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private var appContext: Context? = null

    var exercises by mutableStateOf<List<ExerciseUiState>>(emptyList())
        private set

    var isLoaded by mutableStateOf(false)
        private set

    var currentRoutineName by mutableStateOf<String?>(null)
        private set

    private var editingSessionId = -1L
    private var sessionTimestamp = -1L

    private fun newId(): Long = nextId.getAndIncrement()

    init {
        if (savedStateHandle.contains(KEY_SESSION_ID)) {
            editingSessionId = savedStateHandle.get<Long>(KEY_SESSION_ID) ?: -1L
        }
        if (savedStateHandle.contains(KEY_TIMESTAMP)) {
            sessionTimestamp = savedStateHandle.get<Long>(KEY_TIMESTAMP) ?: -1L
        }
        if (savedStateHandle.contains(KEY_ROUTINE_NAME)) {
            currentRoutineName = savedStateHandle.get<String>(KEY_ROUTINE_NAME)
        }
    }

    fun getEditingSessionId(): Long = editingSessionId

    fun setEditingSessionId(id: Long) {
        editingSessionId = id
        savedStateHandle.set(KEY_SESSION_ID, id)
    }

    fun getSessionTimestamp(): Long = sessionTimestamp

    fun setSessionTimestamp(timestamp: Long) {
        sessionTimestamp = timestamp
        savedStateHandle.set(KEY_TIMESTAMP, timestamp)
    }

    private fun updateCurrentRoutineName(name: String?) {
        currentRoutineName = name
        savedStateHandle.set(KEY_ROUTINE_NAME, name)
    }

    // region Draft helpers

    fun toDraftEntries(): List<ExerciseEntry> = exercises.map { exercise ->
        val entry = ExerciseEntry(exercise.name)
        entry.unit = exercise.unit
        for (set in exercise.sets) {
            val setEntry = SetEntry()
            setEntry.weight = set.weight
            setEntry.reps = set.reps
            setEntry.prevWeight = set.prevWeight
            setEntry.prevReps = set.prevReps
            entry.sets.add(setEntry)
        }
        entry
    }

    fun restoreFromDraft(entries: List<ExerciseEntry>) {
        exercises = entries.map { entry ->
            ExerciseUiState(
                id = newId(),
                name = entry.name,
                unit = entry.unit,
                sets = entry.sets.map { set ->
                    SetUiState(
                        id = newId(),
                        weight = set.weight,
                        reps = set.reps,
                        prevWeight = set.prevWeight,
                        prevReps = set.prevReps
                    )
                }
            )
        }
    }

    // endregion

    // region Compose helpers

    fun hasData(): Boolean =
        exercises.any { exercise ->
            exercise.sets.any { set -> set.weight > 0.0 || set.reps > 0 }
        }

    /**
     * Configures the tracker for a routine/session and loads the initial data once.
     * Called from LaunchedEffect(routineId, routineName, sessionId).
     */
    fun initialize(context: Context, routineId: Long, routineName: String, sessionId: Long) {
        appContext = context.applicationContext
        if (currentRoutineName == null) {
            updateCurrentRoutineName(routineName.ifBlank { "General" })
        }
        if (sessionId != -1L && editingSessionId == -1L) {
            setEditingSessionId(sessionId)
        }
        if (!isLoaded) {
            loadInitialData(routineId)
        }
    }

    private fun loadInitialData(routineId: Long) {
        if (editingSessionId != -1L) {
            loadSessionForEditing(editingSessionId)
        } else {
            loadExercisesForRoutine(routineId)
        }
    }

    private fun loadExercisesForRoutine(routineId: Long) {
        if (isLoaded) return

        // Free workout: started from the exercise selection screen, no template to load
        if (routineId == -1L && currentRoutineName == Constants.ROUTINE_FREE) {
            isLoaded = true
            return
        }

        // Prefer ID to avoid duplicates (Micro-Modulo 6.2)
        if (routineId != -1L && routineId >= Int.MIN_VALUE && routineId <= Int.MAX_VALUE) {
            loadTemplateById(routineId.toInt())
        } else {
            loadTemplate(currentRoutineName) // Fallback by name
        }
    }

    private fun loadTemplateById(routineId: Int) {
        val context = appContext ?: return
        AppDatabase.databaseWriteExecutor.execute {
            val db = AppDatabase.getDatabase(context)
            val template = db.routineExerciseDao().getExercisesForRoutine(routineId)
            val loadedStates = buildTemplateStates(template, db.workoutDao())

            mainHandler.post {
                if (loadedStates != null) {
                    exercises = loadedStates
                } else {
                    Toast.makeText(
                        context,
                        "Plantilla vacía o no encontrada",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                isLoaded = true
            }
        }
    }

    private fun loadTemplate(routineName: String?) {
        val context = appContext ?: return
        AppDatabase.databaseWriteExecutor.execute {
            val db = AppDatabase.getDatabase(context)
            // This might return duplicates if routine names are not unique. Prefer loadTemplateById.
            val template = db.routineExerciseDao()
                .getExercisesForRoutineByName(routineName ?: "")
            val loadedStates = buildTemplateStates(template, db.workoutDao())

            mainHandler.post {
                if (loadedStates != null) {
                    exercises = loadedStates
                } else {
                    Toast.makeText(
                        context,
                        "Plantilla vacía o no encontrada",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                isLoaded = true
            }
        }
    }

    private fun buildTemplateStates(
        template: List<RoutineExercise>?,
        dao: WorkoutDao
    ): List<ExerciseUiState>? {
        if (template.isNullOrEmpty()) return null

        val previous = loadLastHistory(dao, template.map { it.exerciseName ?: "" })
        return template.map { routineExercise ->
            val name = routineExercise.exerciseName ?: ""
            val history = previous[name.trim().uppercase()].orEmpty()
            val sets = (0 until routineExercise.targetSets).map { index ->
                val histSet = history.getOrNull(index)
                SetUiState(
                    id = newId(),
                    prevWeight = histSet?.weight ?: 0.0,
                    prevReps = histSet?.reps ?: 0
                )
            }
            ExerciseUiState(
                id = newId(),
                name = name,
                unit = ExerciseUtils.normalizeUnitForStorage(routineExercise.targetUnit),
                sets = sets
            )
        }
    }

    private fun loadSessionForEditing(sessionId: Long) {
        val context = appContext ?: return
        AppDatabase.databaseWriteExecutor.execute {
            val db = AppDatabase.getDatabase(context)
            val dao = db.workoutDao()
            val sets = dao.getSetsForSession(sessionId)

            // Preserve the original session date when editing an existing session
            var restoredTimestamp: Long? = null
            if (sessionTimestamp <= 0L) {
                val existingSession = dao.getAllSessions().firstOrNull { it.id == sessionId }
                restoredTimestamp = existingSession?.date ?: System.currentTimeMillis()
            }

            val loadedStates = buildSessionStates(sets, dao)

            mainHandler.post {
                restoredTimestamp?.let { setSessionTimestamp(it) }
                exercises = loadedStates
                isLoaded = true
            }
        }
    }

    private fun buildSessionStates(
        sets: List<ExerciseSet>,
        dao: WorkoutDao
    ): List<ExerciseUiState> {
        val entries = ArrayList<ExerciseEntry>()
        var currentEntry: ExerciseEntry? = null

        for (set in sets) {
            if (currentEntry == null || currentEntry.name != set.exerciseName) {
                val entry = ExerciseEntry(set.exerciseName ?: "")
                set.unit?.let { entry.unit = it }
                entries.add(entry)
                currentEntry = entry
            }

            val setEntry = SetEntry()
            setEntry.weight = set.weight
            setEntry.reps = set.reps
            currentEntry!!.sets.add(setEntry)
        }

        val previous = loadLastHistory(dao, entries.map { it.name })
        return entries.map { entry ->
            val history = previous[entry.name.trim().uppercase()].orEmpty()
            ExerciseUiState(
                id = newId(),
                name = entry.name,
                unit = entry.unit,
                sets = entry.sets.mapIndexed { index, setEntry ->
                    val histSet = history.getOrNull(index)
                    SetUiState(
                        id = newId(),
                        weight = setEntry.weight,
                        reps = setEntry.reps,
                        prevWeight = histSet?.weight ?: 0.0,
                        prevReps = histSet?.reps ?: 0
                    )
                }
            )
        }
    }

    /**
     * Loads the sets of the latest session for every given exercise name in a single query
     * and groups them by normalized name, keeping only the first session for each exercise.
     */
    private fun loadLastHistory(
        dao: WorkoutDao,
        names: List<String>
    ): Map<String, List<ExerciseSet>> {
        val normalizedNames = names.map { it.trim().uppercase() }.distinct()
        if (normalizedNames.isEmpty()) return emptyMap()

        val lastSets = dao.getLastSetsForExercises(normalizedNames)
        return groupLatestSetsByExercise(lastSets)
    }

    /** Adds a single exercise (from ExerciseSelectionScreen), preloading its last session history. */
    fun addExercise(exerciseName: String) {
        val unit = if (ExerciseUtils.shouldUsePlacas(exerciseName)) {
            Constants.UNIT_PLACAS
        } else {
            Constants.UNIT_KG
        }
        val exercise = ExerciseUiState(
            id = newId(),
            name = exerciseName,
            unit = unit,
            sets = listOf(SetUiState(id = newId()))
        )
        exercises = exercises + exercise

        loadHistoryForSingleExercise(exercise)
    }

    private fun loadHistoryForSingleExercise(exercise: ExerciseUiState) {
        val context = appContext ?: return
        AppDatabase.databaseWriteExecutor.execute {
            val dao = AppDatabase.getDatabase(context).workoutDao()
            val historySets = dao.getLastSetsForExercises(
                listOf(exercise.name.trim().uppercase())
            )
            val lastSessionSets = lastSessionSets(historySets)
            if (lastSessionSets.isEmpty()) return@execute

            mainHandler.post {
                val current = exercises.firstOrNull { it.id == exercise.id } ?: return@post
                val targetSize = maxOf(current.sets.size, lastSessionSets.size)
                val updatedSets = ArrayList<SetUiState>(targetSize)
                for (i in 0 until targetSize) {
                    val base = current.sets.getOrNull(i) ?: SetUiState(id = newId())
                    val histSet = lastSessionSets.getOrNull(i)
                    updatedSets.add(
                        if (histSet != null) {
                            base.copy(
                                prevWeight = histSet.weight,
                                prevReps = histSet.reps
                            )
                        } else {
                            base
                        }
                    )
                }
                exercises = exercises.map { item ->
                    if (item.id == current.id) item.copy(sets = updatedSets) else item
                }
            }
        }
    }

    private fun lastSessionSets(sets: List<ExerciseSet>): List<ExerciseSet> {
        val firstSessionId = sets.firstOrNull()?.sessionId ?: return emptyList()
        return sets
            .filter { it.sessionId == firstSessionId }
            .sortedBy { it.setOrder }
    }

    fun updateSetWeight(exerciseId: Long, setId: Long, weight: Double) {
        exercises = exercises.map { exercise ->
            if (exercise.id == exerciseId) {
                exercise.copy(
                    sets = exercise.sets.map { set ->
                        if (set.id == setId) set.copy(weight = weight) else set
                    }
                )
            } else {
                exercise
            }
        }
    }

    fun updateSetReps(exerciseId: Long, setId: Long, reps: Int) {
        exercises = exercises.map { exercise ->
            if (exercise.id == exerciseId) {
                exercise.copy(
                    sets = exercise.sets.map { set ->
                        if (set.id == setId) set.copy(reps = reps) else set
                    }
                )
            } else {
                exercise
            }
        }
    }

    fun cycleUnit(exerciseId: Long) {
        exercises = exercises.map { exercise ->
            if (exercise.id == exerciseId) {
                exercise.copy(
                    unit = when (exercise.unit) {
                        Constants.UNIT_KG -> Constants.UNIT_LBS
                        Constants.UNIT_LBS -> Constants.UNIT_PLACAS
                        else -> Constants.UNIT_KG
                    }
                )
            } else {
                exercise
            }
        }
    }

    fun addSet(exerciseId: Long) {
        exercises = exercises.map { exercise ->
            if (exercise.id == exerciseId) {
                val last = exercise.sets.lastOrNull()
                val newSet = SetUiState(
                    id = newId(),
                    weight = last?.weight ?: 0.0,
                    reps = last?.reps ?: 0
                )
                exercise.copy(sets = exercise.sets + newSet)
            } else {
                exercise
            }
        }
    }

    /** Removes a set. Returns true if the exercise was removed because it ran out of sets. */
    fun removeSet(exerciseId: Long, setId: Long): Boolean {
        var removedExercise = false
        exercises = exercises.mapNotNull { exercise ->
            if (exercise.id != exerciseId) return@mapNotNull exercise
            val updatedSets = exercise.sets.filterNot { it.id == setId }
            if (updatedSets.size == exercise.sets.size) return@mapNotNull exercise
            removedExercise = updatedSets.isEmpty()
            if (removedExercise) null else exercise.copy(sets = updatedSets)
        }
        return removedExercise
    }

    fun removeExercise(exerciseId: Long) {
        exercises = exercises.filterNot { it.id == exerciseId }
    }

    fun moveExercise(fromIndex: Int, toIndex: Int) {
        val list = exercises.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        exercises = list
    }

    /**
     * Persists the current session (creating or updating it) and notifies on the main thread.
     * Reproduces TrackerActivity.saveWorkout exactly.
     */
    fun saveWorkout(onSaved: () -> Unit) {
        val context = appContext ?: return
        val routineName = currentRoutineName
        val exercisesSnapshot = exercises

        AppDatabase.databaseWriteExecutor.execute {
            val sessionId: Long
            val dao = AppDatabase.getDatabase(context).workoutDao()

            val editId = getEditingSessionId()

            if (editId != -1L) {
                // Actualizar sesión existente
                sessionId = editId
                val session = WorkoutSession(getSessionTimestamp(), routineName)
                session.id = sessionId
                dao.updateSession(session)

                // Reemplazar series
                dao.deleteSetsForSession(sessionId)
            } else {
                // Crear nueva sesión
                val session = WorkoutSession(System.currentTimeMillis(), routineName)
                sessionId = dao.insertSession(session)
            }

            // Recopilar series
            val setsToSave = ArrayList<ExerciseSet>()
            for (exercise in exercisesSnapshot) {
                var order = 1
                for (set in exercise.sets) {
                    // Save if it has meaningful data
                    if (set.reps > 0 || set.weight > 0) {
                        val dbSet = ExerciseSet(
                            sessionId,
                            exercise.name,
                            set.weight,
                            set.reps,
                            order++ // Auto-increment order
                        )
                        dbSet.unit = exercise.unit
                        setsToSave.add(dbSet)
                    }
                }
            }

            // Insertar series
            if (setsToSave.isNotEmpty()) {
                dao.insertSets(setsToSave)
            }

            mainHandler.post { onSaved() }
        }
    }

    // endregion
}

class ExerciseEntry(name: String) : Serializable {
    @JvmField var name: String = name
    @JvmField var unit: String = Constants.UNIT_KG // Default
    @JvmField var sets: MutableList<SetEntry> = ArrayList()
}

class SetEntry : Serializable {
    @JvmField var weight: Double = 0.0
    @JvmField var reps: Int = 0
    @JvmField var prevWeight: Double = 0.0
    @JvmField var prevReps: Int = 0
}

internal fun groupLatestSetsByExercise(lastSets: List<ExerciseSet>): Map<String, List<ExerciseSet>> {
    val grouped = HashMap<String, MutableList<ExerciseSet>>()
    for (set in lastSets) {
        val key = set.exerciseName?.trim()?.uppercase() ?: continue
        grouped.getOrPut(key) { ArrayList() }.add(set)
    }

    val result = HashMap<String, List<ExerciseSet>>()
    for ((key, sets) in grouped) {
        val firstSessionId = sets.firstOrNull()?.sessionId ?: continue
        result[key] = sets
            .filter { it.sessionId == firstSessionId }
            .sortedBy { it.setOrder }
    }
    return result
}
