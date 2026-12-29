package com.josegarcia.appgym.ui.splits

import android.content.Context
import android.os.*
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.josegarcia.appgym.data.database.*
import com.josegarcia.appgym.data.tables.*
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.ui.workout.WorkoutViewModel

data class SplitEditorData(
    val splitId: Int = 0,
    val splitName: String,
    val routines: List<Routine>,
    val exercisesByRoutine: Map<Int, List<RoutineExercise>>
)

/**
 * Shared wizard state that cannot travel through the navigation route arguments
 * (the original activities passed it through Intent extras).
 */
object SetupWizardState {
    var isHybrid: Boolean = false
}

/**
 * Card background matching the legacy @color/surface_card token:
 * white in light mode and #1E1E20 in dark mode.
 */
@Composable
fun setupCardColor(): Color {
    return if (LocalIsDarkTheme.current) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
}

/**
 * Split card replicating item_split_card.xml (12dp corners, 16dp content padding,
 * 20sp bold name, 14sp description, optional green ACTIVO label and delete button).
 */
@Composable
fun SplitSummaryCard(
    split: Split,
    onClick: () -> Unit,
    showDelete: Boolean = false,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        shape = RoundedCornerShape(12.dp),
        color = setupCardColor(),
        tonalElevation = 0.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = split.name ?: "",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val description = split.description
                if (!description.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = description,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (split.isActive) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ACTIVO",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            if (showDelete) {
                IconButton(
                    onClick = { onDelete?.invoke() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar plan",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

object SplitWizardSupport {
    const val APP_PREFS = "app_prefs"
    const val KEY_SETUP_COMPLETED = "is_setup_completed"
    const val TOAST_SPLIT_SAVED = "¡Rutina guardada y activada!"
    const val TOAST_PLAN_ACTIVATED = "Plan activado correctamente"
    const val ERROR_DRAFT = "Error de borrador"

    fun markSetupCompletedIfNeeded(context: Context, isInitialSetup: Boolean) {
        if (!isInitialSetup) return
        val prefs = context.getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SETUP_COMPLETED, true).apply()
    }

    fun runOnMain(block: () -> Unit) {
        Handler(Looper.getMainLooper()).post(block)
    }

    fun activateSplit(context: Context, splitId: Int) {
        AppDatabase.databaseWriteExecutor.execute {
            AppDatabase.getDatabase(context).splitDao().setActiveSplit(splitId)
            runOnMain {
                Toast.makeText(context, TOAST_PLAN_ACTIVATED, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun loadDraftForEdit(): SplitEditorData? {
        val dm = SplitDraftManager.getInstance()
        val split = dm.getDraftSplit() ?: return null
        val routines = dm.getDraftRoutines().map { it.copy() }
        val exercises = routines.indices.associateWith { index ->
            dm.getExercisesForRoutine(index).map { it.copy() }
        }
        return SplitEditorData(
            splitId = 0,
            splitName = split.name ?: "",
            routines = routines,
            exercisesByRoutine = exercises
        )
    }

    fun loadExistingSplitForEdit(context: Context, splitId: Int): SplitEditorData? {
        val db = AppDatabase.getDatabase(context)
        val split = db.splitDao().getSplitById(splitId) ?: return null
        val routines = db.routineDao().getRoutinesForSplitSync(splitId)
        if (routines.isEmpty()) return null
        val exercises = routines.mapIndexed { index, routine ->
            index to db.routineExerciseDao().getExercisesForRoutine(routine.id)
        }.toMap()
        return SplitEditorData(
            splitId = split.id,
            splitName = split.name ?: "",
            routines = routines,
            exercisesByRoutine = exercises
        )
    }

    fun loadOrBuildTemplateDraft(context: Context, templateType: String): SplitEditorData? {
        val db = AppDatabase.getDatabase(context)
        val dm = SplitDraftManager.getInstance()
        val draft = dm.getDraftSplit()
        if (draft != null) {
            val requestedName = findMatchingTemplate(db.splitDao().getTemplateSplits(), templateType)?.name
                ?: templateType
            val draftName = draft.name?.trim().orEmpty()
            if (requestedName.isBlank() || draftName.equals(requestedName.trim(), ignoreCase = true)) {
                val loaded = loadDraftForEdit()
                if (loaded != null && loaded.routines.isNotEmpty()) return loaded
            }
        }
        if (!buildTemplateDraft(context, templateType)) return null
        return loadDraftForEdit()
    }

    fun buildTemplateDraft(context: Context, templateType: String): Boolean {
        val db = AppDatabase.getDatabase(context)
        val templates = db.splitDao().getTemplateSplits()
        val template = findMatchingTemplate(templates, templateType)
        val dm = SplitDraftManager.getInstance()

        if (template != null) {
            val sourceRoutines = db.routineDao().getRoutinesForSplitSync(template.id)
            if (sourceRoutines.isNotEmpty()) {
                val draftSplit = Split(template.name, template.description, false, template.type)
                val draftRoutines = sourceRoutines.mapIndexed { index, routine ->
                    Routine(0, routine.name, routine.colorKey, routine.isSystem, index + 1)
                }
                dm.startDraft(draftSplit, draftRoutines)
                sourceRoutines.forEachIndexed { index, routine ->
                    val exercises = db.routineExerciseDao()
                        .getExercisesForRoutine(routine.id)
                        .mapIndexed { exIndex, ex ->
                            RoutineExercise(0, ex.exerciseName, exIndex + 1, ex.targetSets, ex.targetUnit)
                        }
                    dm.setExercises(index, exercises)
                }
                return true
            }
        }

        val spec = resolveClassicTemplate(templateType)
        val draftRoutines = spec.routines(0)
        if (draftRoutines.isEmpty()) return false

        val draftSplit = Split(spec.name, spec.description, false, "Classic")
        dm.startDraft(draftSplit, draftRoutines)
        draftRoutines.forEachIndexed { index, routine ->
            val exercises = InitialData.getExercisesForRoutine(routine.name)
                .mapIndexed { exIndex, name ->
                    RoutineExercise(0, name, exIndex + 1, 3, "KG")
                }
            dm.setExercises(index, exercises)
        }
        return true
    }

    fun syncStateToDraft(
        splitName: String,
        routines: List<Routine>,
        exercisesByRoutine: Map<Int, List<RoutineExercise>>
    ) {
        val dm = SplitDraftManager.getInstance()
        val draft = dm.getDraftSplit() ?: return
        if (splitName.isNotBlank()) {
            draft.name = splitName
        }
        val draftRoutines = dm.getDraftRoutines()
        if (routines.size != draftRoutines.size) {
            dm.startDraft(draft, routines.map { it.copy() })
        }
        val syncedRoutines = dm.getDraftRoutines()
        routines.forEachIndexed { index, routine ->
            if (index in syncedRoutines.indices) {
                syncedRoutines[index].name = routine.name
                syncedRoutines[index].colorKey = routine.colorKey
                syncedRoutines[index].orderIndex = index + 1
            }
            dm.setExercises(index, exercisesByRoutine[index].orEmpty().map { it.copy() })
        }
    }

    fun commitDraftToRoom(
        context: Context,
        splitName: String,
        routines: List<Routine>,
        exercisesByRoutine: Map<Int, List<RoutineExercise>>,
        isInitialSetup: Boolean,
        onSaved: () -> Unit
    ) {
        AppDatabase.databaseWriteExecutor.execute {
            val db = AppDatabase.getDatabase(context)
            val dm = SplitDraftManager.getInstance()
            val draftSplit = dm.getDraftSplit()
            if (draftSplit == null) {
                runOnMain {
                    Toast.makeText(context, ERROR_DRAFT, Toast.LENGTH_SHORT).show()
                }
                return@execute
            }

            db.runInTransaction {
                val finalName = splitName.trim().ifEmpty { draftSplit.name ?: "Rutina Personalizada" }
                val splitToInsert = Split(
                    name = finalName,
                    description = draftSplit.description,
                    isActive = false,
                    type = draftSplit.type,
                    isTemplate = false
                )
                val newSplitId = db.splitDao().insert(splitToInsert)

                routines.forEachIndexed { index, routine ->
                    val newRoutine = Routine(
                        splitId = newSplitId.toInt(),
                        name = routine.name?.takeIf { it.isNotBlank() } ?: "Día ${index + 1}",
                        colorKey = routine.colorKey,
                        isSystem = routine.isSystem,
                        orderIndex = index + 1
                    )
                    val newRoutineId = db.routineDao().insert(newRoutine)
                    val exercises = exercisesByRoutine[index].orEmpty()
                    if (exercises.isNotEmpty()) {
                        val toInsert = exercises.mapIndexed { exIndex, ex ->
                            RoutineExercise(
                                routineId = newRoutineId.toInt(),
                                exerciseName = ex.exerciseName,
                                order = exIndex + 1,
                                targetSets = ex.targetSets,
                                targetUnit = ex.targetUnit,
                                id = 0
                            )
                        }
                        db.routineExerciseDao().insertAll(toInsert)
                    }
                }

                db.splitDao().setActiveSplit(newSplitId.toInt())
            }

            dm.clear()

            runOnMain {
                markSetupCompletedIfNeeded(context, isInitialSetup)
                Toast.makeText(context, TOAST_SPLIT_SAVED, Toast.LENGTH_SHORT).show()
                onSaved()
            }
        }
    }

    fun saveExistingSplit(
        context: Context,
        splitId: Int,
        splitName: String,
        routines: List<Routine>,
        exercisesByRoutine: Map<Int, List<RoutineExercise>>,
        isInitialSetup: Boolean,
        deletedExercises: List<RoutineExercise> = emptyList(),
        deletedRoutines: List<Routine> = emptyList(),
        onSaved: () -> Unit
    ) {
        AppDatabase.databaseWriteExecutor.execute {
            val db = AppDatabase.getDatabase(context)
            val affectedRoutineNames = LinkedHashSet<String>()
            db.runInTransaction {
                val fallbackName = db.splitDao().getSplitById(splitId)?.name ?: "Rutina"
                val finalName = splitName.trim().ifEmpty { fallbackName }
                db.openHelper.writableDatabase.execSQL(
                    "UPDATE splits SET name = ? WHERE id = ?",
                    arrayOf(finalName, splitId)
                )

                db.routineDao().getRoutinesForSplitSync(splitId).forEach { routine ->
                    affectedRoutineNames.add(routine.name.orEmpty())
                }
                routines.forEach { routine ->
                    affectedRoutineNames.add(routine.name.orEmpty())
                }

                for (deletedRoutine in deletedRoutines) {
                    if (deletedRoutine.id > 0) {
                        affectedRoutineNames.add(deletedRoutine.name.orEmpty())
                        db.routineDao().delete(deletedRoutine)
                    }
                }

                for (deleted in deletedExercises) {
                    if (deleted.id > 0) {
                        db.routineExerciseDao().delete(deleted)
                    }
                }

                routines.forEachIndexed { index, routine ->
                    val routineName = routine.name?.takeIf { it.isNotBlank() } ?: "Día ${index + 1}"
                    affectedRoutineNames.add(routineName)
                    val routineId = if (routine.id <= 0) {
                        db.routineDao().insert(
                            Routine(
                                splitId = splitId,
                                name = routineName,
                                colorKey = routine.colorKey,
                                isSystem = routine.isSystem,
                                orderIndex = index + 1
                            )
                        ).toInt()
                    } else {
                        db.routineDao().update(
                            routine.copy(
                                splitId = splitId,
                                name = routineName,
                                orderIndex = index + 1
                            )
                        )
                        routine.id
                    }

                    val exercises = exercisesByRoutine[index].orEmpty()
                    val newExercises = ArrayList<RoutineExercise>()
                    exercises.forEachIndexed { exIndex, exercise ->
                        if (exercise.id > 0) {
                            db.routineExerciseDao().update(
                                exercise.copy(routineId = routineId, order = exIndex + 1)
                            )
                        } else {
                            newExercises.add(
                                exercise.copy(routineId = routineId, order = exIndex + 1, id = 0)
                            )
                        }
                    }
                    if (newExercises.isNotEmpty()) {
                        db.routineExerciseDao().insertAll(newExercises)
                    }
                }

                db.splitDao().setActiveSplit(splitId)
            }

            clearWorkoutDraftsForRoutines(context, affectedRoutineNames)

            runOnMain {
                markSetupCompletedIfNeeded(context, isInitialSetup)
                Toast.makeText(context, TOAST_SPLIT_SAVED, Toast.LENGTH_SHORT).show()
                onSaved()
            }
        }
    }

    private fun clearWorkoutDraftsForRoutines(context: Context, routineNames: Iterable<String>) {
        val keys = draftKeysForRoutines(routineNames)
        if (keys.isEmpty()) return
        val prefs = context.getSharedPreferences(WorkoutViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        for (key in keys) {
            editor.remove(key)
        }
        editor.apply()
    }

    private data class ClassicTemplateSpec(
        val name: String,
        val description: String,
        val routines: (Int) -> List<Routine>
    )

    private fun findMatchingTemplate(templates: List<Split>, templateType: String): Split? {
        if (templates.isEmpty()) return null
        val normalized = templateType.trim().lowercase()
        if (normalized.isEmpty()) return templates.firstOrNull()

        templates.firstOrNull { it.name?.trim()?.lowercase() == normalized }?.let { return it }

        return when {
            normalized.contains("upper") || normalized.contains("lower") ->
                templates.firstOrNull {
                    val name = it.name?.lowercase().orEmpty()
                    name.contains("upper") || name.contains("lower")
                }
            normalized.contains("push") || normalized.contains("pull") ||
                normalized.contains("ppl") || normalized.contains("empuje") ||
                normalized.contains("tracc") ->
                templates.firstOrNull {
                    val name = it.name?.lowercase().orEmpty()
                    name.contains("push") || name.contains("pull")
                }
            normalized.contains("arnold") ->
                templates.firstOrNull { it.name?.lowercase()?.contains("arnold") == true }
            normalized.contains("full") ->
                templates.firstOrNull { it.name?.lowercase()?.contains("full") == true }
            normalized.contains("classic") -> templates.firstOrNull()
            else -> null
        }
    }

    private fun resolveClassicTemplate(templateType: String): ClassicTemplateSpec {
        val normalized = templateType.trim().lowercase()
        return when {
            normalized.contains("full") -> ClassicTemplateSpec(
                name = "Full Body",
                description = "Frecuencia 3 días",
                routines = { splitId -> InitialData.getFullBodyRoutines(splitId) }
            )
            normalized.contains("arnold") -> ClassicTemplateSpec(
                name = "Arnold Split",
                description = "Pecho/Espalda + Hombro/Brazo + Pierna",
                routines = { splitId -> InitialData.getArnoldRoutines(splitId) }
            )
            normalized.contains("push") || normalized.contains("pull") ||
                normalized.contains("ppl") || normalized.contains("empuje") ||
                normalized.contains("tracc") -> ClassicTemplateSpec(
                name = "Push / Pull / Legs",
                description = "Frecuencia 6 días",
                routines = { splitId -> InitialData.getPPLRoutines(splitId) }
            )
            else -> ClassicTemplateSpec(
                name = "Upper / Lower",
                description = "Frecuencia 4 días",
                routines = { splitId -> InitialData.getUpperLowerRoutines(splitId) }
            )
        }
    }
}

internal fun draftKeysForRoutines(routineNames: Iterable<String>): Set<String> {
    val keys = LinkedHashSet<String>()
    for (name in routineNames) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) continue
        val suffix = "_$trimmed"
        keys.add(WorkoutViewModel.KEY_EXERCISES + suffix)
        keys.add(WorkoutViewModel.KEY_CACHE_SESSION_ID + suffix)
        keys.add(WorkoutViewModel.KEY_CACHE_TIMESTAMP + suffix)
    }
    return keys
}
