package com.josegarcia.appgym.ui.splits

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.josegarcia.appgym.data.database.*
import com.josegarcia.appgym.data.tables.*
import com.josegarcia.appgym.ui.shared.*
import com.josegarcia.appgym.ui.splits.*
import com.josegarcia.appgym.util.Constants
import com.josegarcia.appgym.util.ExerciseUtils
import kotlinx.coroutines.launch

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
    var showDiscardDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val catalog by remember {
        AppDatabase.getDatabase(context).exerciseCatalogDao().getAllActive()
    }.observeAsState(initial = emptyList())
    val catalogUnits = remember(catalog) {
        catalog.associate { it.name.trim().lowercase() to it.defaultUnit }
    }

    val hasUnsavedChanges =
        routines != initialData.routines ||
            exercisesByRoutine != initialData.exercisesByRoutine ||
            deletedExercises.isNotEmpty()

    LaunchedEffect(isExisting, splitName, routines, exercisesByRoutine) {
        if (!isExisting) {
            SplitWizardSupport.syncStateToDraft(splitName, routines, exercisesByRoutine)
        }
    }

    val handleBack: () -> Unit = {
        if (!isSaving) {
            if (hasUnsavedChanges) {
                showDiscardDialog = true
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
        title = "$titlePrefix ${splitName.ifBlank { "Rutina" }}",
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
                    val catalogUnit = catalogUnits[name.trim().lowercase()]
                    val unit = ExerciseUtils.resolveDefaultUnit(name, catalogUnit)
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
        onLoadTemplate = { routineIndex, templateKey ->
            if (routineIndex in routines.indices) {
                val currentExercises = exercisesByRoutine[routineIndex].orEmpty()
                val added = buildTemplateExercises(templateKey, currentExercises.size)
                exercisesByRoutine = exercisesByRoutine + (routineIndex to (currentExercises + added))
                val baseName = determineTemplateBaseName(templateKey)
                routines = resolveTemplateRoutineNames(routines, routineIndex, baseName)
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
                        onSaved = onSaved,
                        deletedExercises = deletedExercises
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
        }
    )

    if (showDiscardDialog) {
        SpotterConfirmDialog(
            title = "Cambios sin guardar",
            message = "Tienes cambios sin guardar en esta rutina. ¿Deseas salir y descartarlos?",
            confirmText = "Descartar",
            isDestructive = true,
            onConfirm = {
                showDiscardDialog = false
                if (!isExisting) {
                    SplitDraftManager.getInstance().clear()
                }
                onBack()
            },
            onDismiss = { showDiscardDialog = false }
        )
    }
}

private data class PendingExerciseDelete(
    val routineIndex: Int,
    val exerciseIndex: Int,
    val exercise: RoutineExercise
)

@OptIn(ExperimentalMaterial3Api::class)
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
    onLoadTemplate: (Int, String) -> Unit,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    saveLabel: String = "Guardar Rutina Final"
) {
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<PendingExerciseDelete?>(null) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var dialogDay by remember { mutableStateOf(0) }

    val catalog by remember {
        AppDatabase.getDatabase(context).exerciseCatalogDao().getAllActive()
    }.observeAsState(initial = emptyList())
    val exerciseCatalogNames = remember(catalog) {
        val names = catalog.map { it.name }.filter { it.isNotBlank() }.distinct()
        if (names.isNotEmpty()) names else FALLBACK_EXERCISES
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Legacy activity_configure_split: 20sp bold title, 16dp padding, surface_dark background
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        )

        if (routines.isEmpty()) {
            SpotterEmptyState(
                icon = Icons.Default.FitnessCenter,
                title = "Sin días configurados",
                subtitle = "Agrega al menos un día para continuar",
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val pagerState = rememberPagerState(
                initialPage = 0,
                pageCount = { routines.size }
            )
            val scope = rememberCoroutineScope()
            val currentDay = pagerState.currentPage.coerceIn(0, routines.size - 1)

            ScrollableTabRow(
                selectedTabIndex = currentDay,
                edgePadding = 0.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (currentDay < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[currentDay]),
                            height = 3.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                divider = {}
            ) {
                routines.forEachIndexed { index, routine ->
                    Tab(
                        selected = index == currentDay,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        text = {
                            Text(
                                text = routine.name?.takeIf { it.isNotBlank() } ?: "Día ${index + 1}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val routine = routines.getOrNull(page)
                if (routine != null) {
                    val exercises = exercisesByRoutine[page].orEmpty()
                    DayEditorPage(
                        routine = routine,
                        exercises = exercises,
                        onRoutineNameChange = { newName -> onRoutineNameChange(page, newName) },
                        onUpdateExercise = { exerciseIndex, updated ->
                            onUpdateExercise(page, exerciseIndex, updated)
                        },
                        onDeleteExercise = { exerciseIndex, exercise ->
                            pendingDelete = PendingExerciseDelete(page, exerciseIndex, exercise)
                        },
                        onOpenTemplatePicker = {
                            dialogDay = page
                            showTemplatePicker = true
                        },
                        onOpenExercisePicker = {
                            dialogDay = page
                            showExercisePicker = true
                        }
                    )
                }
            }

            // Legacy activity_configure_split: "Guardar Rutina Final", 16dp margin, primary background
            Button(
                onClick = onSave,
                enabled = !isSaving && routines.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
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
                Text(text = saveLabel)
            }
        }
    }

    if (showExercisePicker) {
        ExercisePickerDialog(
            items = exerciseCatalogNames,
            onDismiss = { showExercisePicker = false },
            onConfirm = { selected ->
                if (selected.isNotEmpty()) {
                    onAddExercises(dialogDay, selected)
                }
                showExercisePicker = false
            }
        )
    }

    if (showTemplatePicker) {
        TemplatePickerDialog(
            onSelect = { index ->
                val templateKey = ROUTINE_TEMPLATE_VALUES.getOrNull(index)
                if (templateKey != null) {
                    onLoadTemplate(dialogDay, templateKey)
                }
            },
            onDismiss = { showTemplatePicker = false }
        )
    }

    pendingDelete?.let { pending ->
        SpotterConfirmDialog(
            title = "Eliminar Ejercicio",
            message = "¿Estás seguro de eliminar ${pending.exercise.exerciseName}?",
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

@Composable
private fun DayEditorPage(
    routine: Routine,
    exercises: List<RoutineExercise>,
    onRoutineNameChange: (String) -> Unit,
    onUpdateExercise: (Int, RoutineExercise) -> Unit,
    onDeleteExercise: (Int, RoutineExercise) -> Unit,
    onOpenTemplatePicker: () -> Unit,
    onOpenExercisePicker: () -> Unit
) {
    val routineName = routine.name ?: ""

    Column(modifier = Modifier.fillMaxSize()) {
        // Legacy fragment_day_editor: routine name row, 16dp padding, 18sp bold name editor
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = routineName,
                onValueChange = onRoutineNameChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    Box {
                        if (routineName.isEmpty()) {
                            Text(
                                text = "Nombre del Día (ej. Brazo)",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                }
            )
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (exercises.isEmpty()) {
                // Legacy layoutEmptyState: centered text + "Cargar Plantilla (Híbrido)" button
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Día sin ejercicios",
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onOpenTemplatePicker,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(text = "Cargar Plantilla (Híbrido)")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 8.dp,
                        top = 8.dp,
                        end = 8.dp,
                        bottom = 80.dp
                    )
                ) {
                    itemsIndexed(
                        items = exercises,
                        key = { index, exercise -> "${index}_${exercise.id}_${exercise.exerciseName}" }
                    ) { exerciseIndex, exercise ->
                        ExerciseEditorRow(
                            exercise = exercise,
                            onUpdate = { updated -> onUpdateExercise(exerciseIndex, updated) },
                            onDelete = { onDeleteExercise(exerciseIndex, exercise) }
                        )
                    }
                }
            }

            // Legacy fabAddExercise: bottom|end, 16dp margin, vivid_green background, white add icon
            FloatingActionButton(
                onClick = onOpenExercisePicker,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Agregar Ejercicio"
                )
            }
        }
    }
}

@Composable
private fun ExerciseEditorRow(
    exercise: RoutineExercise,
    onUpdate: (RoutineExercise) -> Unit,
    onDelete: () -> Unit
) {
    var setsText by remember(exercise.id, exercise.exerciseName, exercise.order) {
        mutableStateOf(exercise.targetSets.toString())
    }

    // Legacy item_edit_routine_exercise: 16dp padding, card background, 12dp corners
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = setupCardColor(),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = "Icono Ejercicio",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = exercise.exerciseName ?: "",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier.padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = setsText,
                    onValueChange = { value ->
                        val digits = value.filter { it.isDigit() }
                        if (digits.length <= 2) {
                            setsText = digits
                            val parsed = digits.toIntOrNull()
                            if (parsed != null && parsed > 0 && parsed != exercise.targetSets) {
                                onUpdate(exercise.copy(targetSets = parsed))
                            }
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.width(40.dp),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.width(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (setsText.isEmpty()) {
                                Text(
                                    text = "#",
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    }
                )
                Text(
                    text = "x",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Button(
                    onClick = {
                        onUpdate(exercise.copy(targetUnit = ExerciseUtils.nextEditorUnit(exercise.targetUnit)))
                    },
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .width(48.dp)
                        .height(32.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = setupCardColor(),
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = ExerciseUtils.formatUnitForEditor(exercise.targetUnit),
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Eliminar Ejercicio",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun TemplatePickerDialog(
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Seleccionar Plantilla Base",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                itemsIndexed(ROUTINE_TEMPLATE_LABELS) { index, item ->
                    Text(
                        text = item,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(index)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                    )
                    if (index < ROUTINE_TEMPLATE_LABELS.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancelar",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
private fun ExercisePickerDialog(
    items: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    val filtered = remember(items, query) {
        if (query.isBlank()) items else items.filter { it.contains(query.trim(), ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Seleccionar Ejercicios", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar ejercicio...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (filtered.isEmpty()) {
                    Text(
                        text = "Sin resultados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(filtered) { name ->
                            val checked = selected.contains(name)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selected.remove(name) else selected.add(name)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = name, style = MaterialTheme.typography.bodyMedium)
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
