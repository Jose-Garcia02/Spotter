package com.josegarcia.appgym.ui.splits

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.database.InitialData
import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.data.tables.Routine
import com.josegarcia.appgym.data.tables.RoutineExercise
import com.josegarcia.appgym.ui.shared.SpotterConfirmDialog
import com.josegarcia.appgym.ui.shared.SpotterEmptyState
import com.josegarcia.appgym.ui.shared.SpotterInputDialog
import com.josegarcia.appgym.ui.shared.SpotterTopBar
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.util.Constants
import com.josegarcia.appgym.util.ExerciseUtils
import com.josegarcia.appgym.util.RoutineColor
import kotlinx.coroutines.launch

private val CardShape = RoundedCornerShape(16.dp)
private val ControlShape = RoundedCornerShape(10.dp)
private val SearchBarShape = RoundedCornerShape(24.dp)
private val ActionButtonShape = RoundedCornerShape(16.dp)

private const val PICKER_FILTER_ALL = "Todos"
private const val PICKER_DEFAULT_MUSCLE = "Otro"

val ROUTINE_TEMPLATE_LABELS: List<String> = listOf(
    "Arnold: Pecho / Espalda",
    "Arnold: Hombro / Brazos",
    "Arnold: Pierna",
    "Full Body (Var. A)",
    "Full Body (Var. B)",
    "Full Body (Var. C)",
    "Upper (Torso)",
    "Lower (Pierna)",
    "Push (Empuje)",
    "Pull (Tracción)",
    "Legs (PPL)"
)

val ROUTINE_TEMPLATE_VALUES: List<String> = listOf(
    Constants.ROUTINE_ARNOLD_CHEST_BACK_A,
    Constants.ROUTINE_ARNOLD_SHOULDERS_ARMS_A,
    Constants.ROUTINE_ARNOLD_LEGS_A,
    Constants.ROUTINE_FULLBODY_A,
    Constants.ROUTINE_FULLBODY_B,
    Constants.ROUTINE_FULLBODY_C,
    Constants.ROUTINE_UPPER_A,
    Constants.ROUTINE_LOWER_A,
    Constants.ROUTINE_PUSH_A,
    Constants.ROUTINE_PULL_A,
    Constants.ROUTINE_LEGS_A
)

val FALLBACK_EXERCISES: List<String> = ROUTINE_TEMPLATE_VALUES
    .flatMap { InitialData.getExercisesForRoutine(it).toList() }
    .distinct()
    .sorted()

fun determineTemplateBaseName(key: String): String {
    if (key.contains("Arnold") && key.contains("Chest")) return "Chest & Back"
    if (key.contains("Arnold") && key.contains("Shoulders")) return "Shoulders & Arms"
    if (key.contains("Arnold") && key.contains("Legs")) return "Legs"
    if (key.contains("Full Body")) return "Full Body"
    if (key.contains("Upper")) return "Upper"
    if (key.contains("Lower")) return "Lower"
    if (key.contains("Push")) return "Push"
    if (key.contains("Pull")) return "Pull"
    if (key.contains("Legs")) return "Legs"
    return "Rutina"
}

fun buildTemplateExercises(templateKey: String, existingCount: Int): List<RoutineExercise> {
    var order = existingCount + 1
    return InitialData.getExercisesForRoutine(templateKey).map { name ->
        RoutineExercise(
            0,
            name,
            order++,
            ExerciseUtils.DEFAULT_TARGET_SETS,
            ExerciseUtils.resolveDefaultUnit(name, null)
        )
    }
}

fun resolveTemplateRoutineNames(
    routines: List<Routine>,
    routineIndex: Int,
    baseName: String
): List<Routine> {
    if (routineIndex !in routines.indices) return routines
    val updated = routines.toMutableList()
    val current = updated[routineIndex]
    var finalName = baseName

    if (baseName == "Full Body") {
        var fbCount = 0
        for (i in updated.indices) {
            if (i != routineIndex && updated[i].name?.startsWith("Full Body") == true) {
                fbCount++
            }
        }
        val suffix = 'A' + fbCount
        finalName = "Full Body $suffix"
    } else {
        var taken = false
        for (i in updated.indices) {
            if (i != routineIndex && updated[i].name == baseName) {
                taken = true
                break
            }
        }
        if (taken) {
            var suffix = 'A'
            while (true) {
                val candidate = "$baseName $suffix"
                var candidateTaken = false
                for (i in updated.indices) {
                    if (i != routineIndex && updated[i].name == candidate) {
                        candidateTaken = true
                        break
                    }
                }
                if (!candidateTaken) {
                    finalName = candidate
                    if (suffix == 'B') {
                        for (i in updated.indices) {
                            if (i != routineIndex && updated[i].name == baseName) {
                                updated[i] = updated[i].copy(name = "$baseName A")
                                break
                            }
                        }
                    }
                    break
                }
                suffix++
            }
        }
    }

    updated[routineIndex] = current.copy(name = finalName)
    return updated
}

internal fun removeDayAt(
    routines: List<Routine>,
    exercisesByRoutine: Map<Int, List<RoutineExercise>>,
    dayIndex: Int
): Pair<List<Routine>, Map<Int, List<RoutineExercise>>> {
    if (routines.size <= 1 || dayIndex !in routines.indices) {
        return routines to exercisesByRoutine
    }
    val newRoutines = routines.filterIndexed { index, _ -> index != dayIndex }
    val newExercises = LinkedHashMap<Int, List<RoutineExercise>>(newRoutines.size)
    var targetIdx = 0
    for (oldIdx in routines.indices) {
        if (oldIdx == dayIndex) continue
        newExercises[targetIdx] = exercisesByRoutine[oldIdx].orEmpty()
        targetIdx++
    }
    return newRoutines to newExercises
}

@Immutable
private data class EditorExerciseUiModel(
    val key: String,
    val name: String,
    val targetSets: Int,
    val unitLabel: String
)

@Immutable
private data class EditorDayUiModel(
    val key: String,
    val name: String,
    val summaryText: String,
    val exercises: List<EditorExerciseUiModel>
)

@Immutable
private data class PickerExerciseItem(
    val name: String,
    val muscleTag: String,
    val unitLabel: String,
    val rawUnit: String?,
    val searchName: String,
    val searchMuscle: String
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun SplitEditorHost(
    initialData: SplitEditorData,
    isInitialSetup: Boolean,
    titlePrefix: String = "Configurar",
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val isExisting = initialData.splitId > 0
    val splitName = initialData.splitName
    var routines by remember { mutableStateOf(initialData.routines) }
    var exercisesByRoutine by remember { mutableStateOf(initialData.exercisesByRoutine) }
    var deletedExercises by remember { mutableStateOf<List<RoutineExercise>>(emptyList()) }
    var deletedRoutines by remember { mutableStateOf<List<Routine>>(emptyList()) }
    var showDiscardExitDialog by remember { mutableStateOf(false) }
    var showRevertDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val hasUnsavedChanges = remember(routines, exercisesByRoutine, deletedExercises, deletedRoutines) {
        routines != initialData.routines ||
            exercisesByRoutine != initialData.exercisesByRoutine ||
            deletedExercises.isNotEmpty() ||
            deletedRoutines.isNotEmpty()
    }

    LaunchedEffect(isExisting, splitName, routines, exercisesByRoutine) {
        if (!isExisting) {
            SplitWizardSupport.syncStateToDraft(splitName, routines, exercisesByRoutine)
        }
    }

    val handleBack: () -> Unit = {
        if (!isSaving) {
            if (hasUnsavedChanges) {
                showDiscardExitDialog = true
            } else {
                if (!isExisting) {
                    SplitDraftManager.getInstance().clear()
                }
                onBack()
            }
        }
    }

    BackHandler(enabled = !isSaving) {
        handleBack()
    }

    SplitEditorContent(
        title = splitName.ifBlank { "Rutina" },
        splitName = splitName,
        onSplitNameChange = {},
        routines = routines,
        exercisesByRoutine = exercisesByRoutine,
        onRoutineNameChange = { index, newName ->
            if (index in routines.indices) {
                routines = routines.toMutableList().also {
                    it[index] = it[index].copy(name = newName)
                }
            }
        },
        onRoutineColorChange = { index, colorKey ->
            if (index in routines.indices) {
                routines = routines.toMutableList().also {
                    it[index] = it[index].copy(colorKey = colorKey)
                }
            }
        },
        onAddExercises = { routineIndex, names ->
            if (routineIndex in routines.indices) {
                val current = exercisesByRoutine[routineIndex].orEmpty()
                var order = current.size + 1
                val added = names.map { name ->
                    val unit = ExerciseUtils.resolveDefaultUnit(name, null)
                    RoutineExercise(0, name, order++, ExerciseUtils.DEFAULT_TARGET_SETS, unit)
                }
                exercisesByRoutine = exercisesByRoutine + (routineIndex to (current + added))
            }
        },
        onAddExerciseItems = { routineIndex, items ->
            if (routineIndex in routines.indices) {
                val current = exercisesByRoutine[routineIndex].orEmpty()
                var order = current.size + 1
                val added = items.map { (name, defaultUnit) ->
                    val unit = ExerciseUtils.resolveDefaultUnit(name, defaultUnit)
                    RoutineExercise(0, name, order++, ExerciseUtils.DEFAULT_TARGET_SETS, unit)
                }
                exercisesByRoutine = exercisesByRoutine + (routineIndex to (current + added))
            }
        },
        onUpdateExercise = { routineIndex, exerciseIndex, updated ->
            val current = exercisesByRoutine[routineIndex].orEmpty().toMutableList()
            if (exerciseIndex in current.indices) {
                current[exerciseIndex] = updated
                exercisesByRoutine = exercisesByRoutine + (routineIndex to current.toList())
            }
        },
        onDeleteExercise = { routineIndex, exerciseIndex, exercise ->
            val current = exercisesByRoutine[routineIndex].orEmpty().toMutableList()
            if (exerciseIndex in current.indices) {
                current.removeAt(exerciseIndex)
            }
            exercisesByRoutine = exercisesByRoutine + (routineIndex to current.toList())
            if (isExisting && exercise.id > 0) {
                deletedExercises = deletedExercises + exercise
            }
        },
        onAddDay = {
            val newIndex = routines.size
            val newRoutine = Routine(
                splitId = initialData.splitId,
                name = "Día ${newIndex + 1}",
                colorKey = RoutineColor.PRIMARY_ACCENT,
                isSystem = false,
                orderIndex = newIndex + 1
            )
            routines = routines + newRoutine
            exercisesByRoutine = exercisesByRoutine + (newIndex to emptyList())
        },
        onDeleteDay = { dayIndex ->
            if (routines.size > 1 && dayIndex in routines.indices) {
                val removed = routines[dayIndex]
                val (updatedRoutines, updatedExercises) = removeDayAt(routines, exercisesByRoutine, dayIndex)
                routines = updatedRoutines
                exercisesByRoutine = updatedExercises
                if (isExisting && removed.id > 0) {
                    deletedRoutines = deletedRoutines + removed
                }
            }
        },
        hasUnsavedChanges = hasUnsavedChanges,
        onDiscardChanges = {
            if (!isSaving && hasUnsavedChanges) {
                showRevertDialog = true
            }
        },
        isSaving = isSaving,
        onBack = handleBack,
        onSave = {
            if (!isSaving) {
                isSaving = true
                if (isExisting) {
                    SplitWizardSupport.saveExistingSplit(
                        context = context,
                        splitId = initialData.splitId,
                        splitName = splitName,
                        routines = routines,
                        exercisesByRoutine = exercisesByRoutine,
                        isInitialSetup = isInitialSetup,
                        deletedExercises = deletedExercises,
                        deletedRoutines = deletedRoutines,
                        onSaved = onSaved
                    )
                } else {
                    SplitWizardSupport.commitDraftToRoom(
                        context = context,
                        splitName = splitName,
                        routines = routines,
                        exercisesByRoutine = exercisesByRoutine,
                        isInitialSetup = isInitialSetup,
                        onSaved = onSaved
                    )
                }
            }
        },
        saveLabel = if (isExisting) "Guardar cambios" else "Guardar rutina"
    )

    if (showDiscardExitDialog) {
        SpotterConfirmDialog(
            title = "Cambios sin guardar",
            message = "Tienes cambios sin guardar en esta rutina. ¿Deseas salir y descartarlos?",
            confirmText = "Descartar",
            isDestructive = true,
            onConfirm = {
                showDiscardExitDialog = false
                if (!isExisting) {
                    SplitDraftManager.getInstance().clear()
                }
                onBack()
            },
            onDismiss = { showDiscardExitDialog = false }
        )
    }

    if (showRevertDialog) {
        SpotterConfirmDialog(
            title = "Descartar cambios",
            message = "¿Seguro que deseas revertir todos los cambios sin guardar?",
            confirmText = "Descartar",
            isDestructive = true,
            onConfirm = {
                routines = initialData.routines
                exercisesByRoutine = initialData.exercisesByRoutine
                deletedExercises = emptyList()
                deletedRoutines = emptyList()
                showRevertDialog = false
            },
            onDismiss = { showRevertDialog = false }
        )
    }
}

private data class PendingExerciseDelete(
    val routineIndex: Int,
    val exerciseIndex: Int,
    val exercise: RoutineExercise
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun SplitEditorContent(
    title: String,
    splitName: String,
    onSplitNameChange: (String) -> Unit,
    routines: List<Routine>,
    exercisesByRoutine: Map<Int, List<RoutineExercise>>,
    onRoutineNameChange: (Int, String) -> Unit,
    onRoutineColorChange: (Int, String) -> Unit,
    onAddExercises: (Int, List<String>) -> Unit,
    onUpdateExercise: (Int, Int, RoutineExercise) -> Unit,
    onDeleteExercise: (Int, Int, RoutineExercise) -> Unit,
    onLoadTemplate: (Int, String) -> Unit = { _, _ -> },
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    saveLabel: String = "Guardar rutina",
    catalog: List<ExerciseCatalog> = emptyList(),
    onAddDay: () -> Unit = {},
    onDeleteDay: (Int) -> Unit = {},
    hasUnsavedChanges: Boolean = false,
    onDiscardChanges: () -> Unit = {},
    onAddExerciseItems: ((Int, List<Pair<String, String?>>) -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val selectedTabBg = MaterialTheme.colorScheme.primaryContainer
    val selectedTabText = MaterialTheme.colorScheme.onPrimaryContainer
    val unselectedTabBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val unselectedTabText = MaterialTheme.colorScheme.onSurfaceVariant

    val dayModels = remember(routines, exercisesByRoutine) {
        routines.mapIndexed { dayIndex, routine ->
            val rawExercises = exercisesByRoutine[dayIndex].orEmpty()
            var totalSets = 0
            val exerciseModels = rawExercises.mapIndexed { exIndex, ex ->
                val sets = ex.targetSets.coerceAtLeast(1)
                totalSets += sets
                EditorExerciseUiModel(
                    key = "${exIndex}_${ex.id}_${ex.exerciseName}",
                    name = ex.exerciseName ?: "",
                    targetSets = sets,
                    unitLabel = ExerciseUtils.formatUnitForEditor(ex.targetUnit)
                )
            }
            val exLabel = if (exerciseModels.size == 1) "1 ejercicio" else "${exerciseModels.size} ejercicios"
            val setLabel = if (totalSets == 1) "1 serie" else "$totalSets series"
            EditorDayUiModel(
                key = "${dayIndex}_${routine.id}",
                name = routine.name?.takeIf { it.isNotBlank() } ?: "Día ${dayIndex + 1}",
                summaryText = "$exLabel · $setLabel",
                exercises = exerciseModels
            )
        }
    }

    var pendingDelete by remember { mutableStateOf<PendingExerciseDelete?>(null) }
    var pendingDeleteDay by remember { mutableStateOf<Int?>(null) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var pendingScrollToDay by remember { mutableStateOf<Int?>(null) }
    var dialogDay by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        SpotterTopBar(
            title = title,
            onBack = onBack,
            actions = {
                FilledTonalButton(
                    onClick = {
                        val targetIndex = routines.size
                        onAddDay()
                        pendingScrollToDay = targetIndex
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Día",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )

        if (dayModels.isEmpty()) {
            SpotterEmptyState(
                icon = Icons.Default.FitnessCenter,
                title = "Sin días configurados",
                subtitle = "Agrega al menos un día para continuar",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
            val pagerState = rememberPagerState(
                initialPage = 0,
                pageCount = { dayModels.size }
            )
            val tabListState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            val currentDay = pagerState.currentPage.coerceIn(0, dayModels.lastIndex)

            LaunchedEffect(currentDay) {
                tabListState.animateScrollToItem(currentDay)
            }

            LaunchedEffect(pendingScrollToDay, dayModels.size) {
                val target = pendingScrollToDay
                if (target != null && target in dayModels.indices) {
                    pagerState.animateScrollToPage(target)
                    pendingScrollToDay = null
                }
            }

            LaunchedEffect(dayModels.size) {
                if (pagerState.currentPage > dayModels.lastIndex) {
                    pagerState.scrollToPage(dayModels.lastIndex)
                }
            }

            LazyRow(
                state = tabListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = dayModels,
                    key = { _, day -> day.key },
                    contentType = { _, _ -> "day_tab" }
                ) { index, day ->
                    val selected = index == currentDay
                    Box(
                        modifier = Modifier
                            .clip(ControlShape)
                            .background(if (selected) selectedTabBg else unselectedTabBg)
                            .clickable {
                                scope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) selectedTabText else unselectedTabText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val dayModel = dayModels.getOrNull(page)
                if (dayModel != null) {
                    val onDecrement: (Int) -> Unit = remember(page, exercisesByRoutine) {
                        { exIndex ->
                            exercisesByRoutine[page]?.getOrNull(exIndex)?.let { ex ->
                                val nextSets = (ex.targetSets.coerceAtLeast(1) - 1).coerceAtLeast(1)
                                if (nextSets != ex.targetSets) {
                                    onUpdateExercise(page, exIndex, ex.copy(targetSets = nextSets))
                                }
                            }
                        }
                    }
                    val onIncrement: (Int) -> Unit = remember(page, exercisesByRoutine) {
                        { exIndex ->
                            exercisesByRoutine[page]?.getOrNull(exIndex)?.let { ex ->
                                val nextSets = (ex.targetSets.coerceAtLeast(1) + 1).coerceAtMost(20)
                                if (nextSets != ex.targetSets) {
                                    onUpdateExercise(page, exIndex, ex.copy(targetSets = nextSets))
                                }
                            }
                        }
                    }
                    val onCycleUnit: (Int) -> Unit = remember(page, exercisesByRoutine) {
                        { exIndex ->
                            exercisesByRoutine[page]?.getOrNull(exIndex)?.let { ex ->
                                onUpdateExercise(
                                    page,
                                    exIndex,
                                    ex.copy(targetUnit = ExerciseUtils.nextEditorUnit(ex.targetUnit))
                                )
                            }
                        }
                    }
                    val onDeleteItem: (Int) -> Unit = remember(page, exercisesByRoutine) {
                        { exIndex ->
                            exercisesByRoutine[page]?.getOrNull(exIndex)?.let { ex ->
                                pendingDelete = PendingExerciseDelete(page, exIndex, ex)
                            }
                        }
                    }

                    DayEditorPage(
                        day = dayModel,
                        canDeleteDay = dayModels.size > 1,
                        cardColor = cardColor,
                        borderColor = borderColor,
                        onRenameDay = {
                            dialogDay = page
                            showRenameDialog = true
                        },
                        onDeleteDay = {
                            pendingDeleteDay = page
                        },
                        onDecrement = onDecrement,
                        onIncrement = onIncrement,
                        onCycleUnit = onCycleUnit,
                        onDeleteExercise = onDeleteItem,
                        onOpenExercisePicker = {
                            dialogDay = page
                            showExercisePicker = true
                        }
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (hasUnsavedChanges) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDiscardChanges,
                                enabled = !isSaving,
                                shape = ActionButtonShape,
                                modifier = Modifier
                                    .weight(0.4f)
                                    .height(52.dp)
                            ) {
                                Text(
                                    text = "Descartar",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                            Button(
                                onClick = onSave,
                                enabled = !isSaving && routines.isNotEmpty(),
                                shape = ActionButtonShape,
                                modifier = Modifier
                                    .weight(0.6f)
                                    .height(52.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = saveLabel,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = onSave,
                            enabled = !isSaving && routines.isNotEmpty(),
                            shape = ActionButtonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .height(52.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = saveLabel,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExercisePicker) {
        LazyExercisePickerDialog(
            providedCatalog = catalog,
            onDismiss = { showExercisePicker = false },
            onConfirm = { selectedItems ->
                if (selectedItems.isNotEmpty()) {
                    if (onAddExerciseItems != null) {
                        onAddExerciseItems(dialogDay, selectedItems.map { it.name to it.rawUnit })
                    } else {
                        onAddExercises(dialogDay, selectedItems.map { it.name })
                    }
                }
                showExercisePicker = false
            }
        )
    }

    if (showRenameDialog) {
        SpotterInputDialog(
            title = "Renombrar día",
            initialValue = routines.getOrNull(dialogDay)?.name ?: "",
            placeholder = "Ej. Upper A, Pierna...",
            confirmText = "Guardar",
            onConfirm = { newName ->
                onRoutineNameChange(dialogDay, newName)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    pendingDeleteDay?.let { dayIndex ->
        val dayName = dayModels.getOrNull(dayIndex)?.name ?: "Día ${dayIndex + 1}"
        SpotterConfirmDialog(
            title = "Eliminar día",
            message = "¿Seguro que deseas eliminar \"$dayName\" y todos sus ejercicios?",
            confirmText = "Eliminar",
            isDestructive = true,
            onConfirm = {
                onDeleteDay(dayIndex)
                pendingDeleteDay = null
            },
            onDismiss = { pendingDeleteDay = null }
        )
    }

    pendingDelete?.let { pending ->
        SpotterConfirmDialog(
            title = "Eliminar ejercicio",
            message = "¿Estás seguro de eliminar \"${pending.exercise.exerciseName}\"?",
            confirmText = "Eliminar",
            isDestructive = true,
            onConfirm = {
                onDeleteExercise(pending.routineIndex, pending.exerciseIndex, pending.exercise)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

private fun buildPickerItems(catalog: List<ExerciseCatalog>): List<PickerExerciseItem> {
    if (catalog.isEmpty()) {
        return FALLBACK_EXERCISES.map { name ->
            val unit = ExerciseUtils.formatUnitForEditor(ExerciseUtils.resolveDefaultUnit(name, null))
            PickerExerciseItem(
                name = name,
                muscleTag = PICKER_DEFAULT_MUSCLE,
                unitLabel = unit,
                rawUnit = null,
                searchName = name.lowercase(),
                searchMuscle = PICKER_DEFAULT_MUSCLE.lowercase()
            )
        }
    }
    val byName = LinkedHashMap<String, PickerExerciseItem>()
    catalog.forEach { entry ->
        val trimmed = entry.name.trim()
        if (trimmed.isEmpty()) return@forEach
        val key = trimmed.lowercase()
        if (key !in byName) {
            val muscle = entry.muscleTag.trim().ifBlank { PICKER_DEFAULT_MUSCLE }
            val unit = ExerciseUtils.formatUnitForEditor(ExerciseUtils.resolveDefaultUnit(trimmed, entry.defaultUnit))
            byName[key] = PickerExerciseItem(
                name = trimmed,
                muscleTag = muscle,
                unitLabel = unit,
                rawUnit = entry.defaultUnit,
                searchName = key,
                searchMuscle = muscle.lowercase()
            )
        }
    }
    return byName.values.sortedBy { it.searchName }
}

@Composable
private fun DayEditorPage(
    day: EditorDayUiModel,
    canDeleteDay: Boolean,
    cardColor: Color,
    borderColor: Color,
    onRenameDay: () -> Unit,
    onDeleteDay: () -> Unit,
    onDecrement: (Int) -> Unit,
    onIncrement: (Int) -> Unit,
    onCycleUnit: (Int) -> Unit,
    onDeleteExercise: (Int) -> Unit,
    onOpenExercisePicker: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(ControlShape)
                    .clickable(onClick = onRenameDay)
                    .padding(vertical = 4.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = day.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Cambiar nombre del día",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = day.summaryText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = if (canDeleteDay) 0.dp else 8.dp)
                )
                if (canDeleteDay) {
                    IconButton(
                        onClick = onDeleteDay,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Eliminar día",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (day.exercises.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                SpotterEmptyState(
                    icon = Icons.Default.FitnessCenter,
                    title = "Día sin ejercicios",
                    subtitle = "Añade los ejercicios que quieres entrenar este día."
                )
                FilledTonalButton(onClick = onOpenExercisePicker) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Añadir ejercicios")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = day.exercises,
                    key = { _, item -> item.key },
                    contentType = { _, _ -> "exercise" }
                ) { exerciseIndex, item ->
                    ExerciseEditorCard(
                        item = item,
                        exerciseIndex = exerciseIndex,
                        cardColor = cardColor,
                        borderColor = borderColor,
                        onDecrement = onDecrement,
                        onIncrement = onIncrement,
                        onCycleUnit = onCycleUnit,
                        onDelete = onDeleteExercise
                    )
                }
                item(key = "add_exercise_footer", contentType = "footer") {
                    FilledTonalButton(
                        onClick = onOpenExercisePicker,
                        shape = ControlShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Añadir ejercicios",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseEditorCard(
    item: EditorExerciseUiModel,
    exerciseIndex: Int,
    cardColor: Color,
    borderColor: Color,
    onDecrement: (Int) -> Unit,
    onIncrement: (Int) -> Unit,
    onCycleUnit: (Int) -> Unit,
    onDelete: (Int) -> Unit
) {
    val canDecrease = item.targetSets > 1
    val canIncrease = item.targetSets < 20

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(cardColor)
            .border(1.dp, borderColor, CardShape)
            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            modifier = Modifier
                .clip(ControlShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clickable(enabled = canDecrease) { onDecrement(exerciseIndex) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Menos series",
                    tint = if (canDecrease) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = "${item.targetSets}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 20.dp)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clickable(enabled = canIncrease) { onIncrement(exerciseIndex) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Más series",
                    tint = if (canIncrease) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .clip(ControlShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .clickable { onCycleUnit(exerciseIndex) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.unitLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        IconButton(
            onClick = { onDelete(exerciseIndex) },
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Eliminar ${item.name}",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LazyExercisePickerDialog(
    providedCatalog: List<ExerciseCatalog>,
    onDismiss: () -> Unit,
    onConfirm: (List<PickerExerciseItem>) -> Unit
) {
    val context = LocalContext.current
    val dbCatalog by if (providedCatalog.isEmpty()) {
        remember(context) {
            AppDatabase.getDatabase(context).exerciseCatalogDao().getAllActive()
        }.observeAsState(initial = emptyList())
    } else {
        rememberUpdatedState(providedCatalog)
    }
    val items = remember(dbCatalog) { buildPickerItems(dbCatalog) }

    val isDark = LocalIsDarkTheme.current
    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    var query by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf(PICKER_FILTER_ALL) }
    val selected = remember { mutableStateListOf<PickerExerciseItem>() }

    val muscleFilters = remember(items) {
        val seen = LinkedHashMap<String, String>()
        items.forEach { seen.putIfAbsent(it.searchMuscle, it.muscleTag) }
        val sorted = seen.values.sortedWith(
            compareBy<String> { it.equals(PICKER_DEFAULT_MUSCLE, ignoreCase = true) }
                .thenBy { it.lowercase() }
        )
        listOf(PICKER_FILTER_ALL) + sorted
    }

    val filtered = remember(items, query, selectedMuscle) {
        val search = query.trim().lowercase()
        val hasMuscle = selectedMuscle != PICKER_FILTER_ALL
        if (!hasMuscle && search.isEmpty()) {
            items
        } else {
            items.filter { item ->
                val matchesMuscle = !hasMuscle || item.searchMuscle.equals(selectedMuscle, ignoreCase = true)
                val matchesQuery = search.isEmpty() ||
                    item.searchName.contains(search) ||
                    item.searchMuscle.contains(search)
                matchesMuscle && matchesQuery
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = CardShape,
        containerColor = containerColor,
        title = {
            Text(
                text = "Añadir ejercicios",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .clip(SearchBarShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        decorationBox = { innerTextField ->
                            Box {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Buscar ejercicio...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = muscleFilters,
                        key = { it },
                        contentType = { "picker_muscle" }
                    ) { muscle ->
                        FilterChip(
                            selected = selectedMuscle == muscle,
                            onClick = { selectedMuscle = muscle },
                            label = { Text(muscle) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (filtered.isEmpty()) {
                    Text(
                        text = "Sin resultados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(
                            items = filtered,
                            key = { it.searchName },
                            contentType = { "picker_exercise" }
                        ) { item ->
                            val checked = selected.any { it.searchName == item.searchName }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(ControlShape)
                                    .clickable {
                                        if (checked) {
                                            selected.removeAll { it.searchName == item.searchName }
                                        } else {
                                            selected.add(item)
                                        }
                                    }
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.muscleTag} · ${item.unitLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected.toList()) },
                enabled = selected.isNotEmpty()
            ) {
                Text(if (selected.isEmpty()) "Añadir" else "Añadir (${selected.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
