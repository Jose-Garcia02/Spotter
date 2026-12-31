package com.josegarcia.appgym.ui.workout

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.josegarcia.appgym.R
import com.josegarcia.appgym.ui.shared.SpotterConfirmDialog
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.util.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import java.util.Locale

private val draftGson = Gson()
private val ExerciseCardShape = RoundedCornerShape(12.dp)
private val FieldShape = RoundedCornerShape(8.dp)

@Composable
fun TrackerScreen(
    routineId: Long,
    routineName: String,
    sessionId: Long = -1L,
    selectedExerciseResult: String? = null,
    onConsumeSelectedExercise: () -> Unit = {},
    onOpenExerciseSelection: () -> Unit,
    onBack: () -> Unit,
    viewModel: WorkoutViewModel = viewModel()
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val accentColor = RoutineColor.resolveComposeColor(RoutineColor.PRIMARY_ACCENT, isDark)

    val exercises = viewModel.exercises
    val isLoaded = viewModel.isLoaded
    val currentRoutineName =
        viewModel.currentRoutineName ?: routineName.ifBlank { "General" }

    var showRestoreDialog by rememberSaveable { mutableStateOf(false) }
    var showSaveConfirm by rememberSaveable { mutableStateOf(false) }
    var showBackDialog by rememberSaveable { mutableStateOf(false) }
    var draftChecked by rememberSaveable { mutableStateOf(false) }
    var exerciseToDelete by remember { mutableStateOf<ExerciseUiState?>(null) }
    val isFinished = remember { mutableStateOf(false) }

    var transitionReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(180)
        transitionReady = true
    }

    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val imeInsets = WindowInsets.ime
    val density = LocalDensity.current
    val isImeVisible by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    val bottomSpacerHeight by animateDpAsState(
        targetValue = computeTrackerListBottomPadding(isImeVisible),
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "trackerBottomSpacer"
    )
    val fieldRequesters = remember { mutableMapOf<WorkoutFieldTarget, FocusRequester>() }
    val setCountsByExercise = exercises.map { it.sets.size }
    val getFieldRequester: (WorkoutFieldTarget) -> FocusRequester = remember {
        { target -> fieldRequesters.getOrPut(target) { FocusRequester() } }
    }
    val moveToNextInColumn: (Int, Int, Boolean) -> Unit = { exIdx, setIdx, isReps ->
        val next = findNextSameColumnTarget(setCountsByExercise, exIdx, setIdx, isReps)
        if (next != null) {
            fieldRequesters[next]?.requestFocus()
        } else {
            focusManager.clearFocus()
        }
    }

    // Initialize tracker (routine template or existing session)
    LaunchedEffect(routineId, routineName, sessionId) {
        viewModel.initialize(context.applicationContext, routineId, routineName, sessionId)
    }

    // Consume the exercise(s) returned from ExerciseSelectionScreen
    var lastConsumedResult by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(selectedExerciseResult, isLoaded) {
        val result = selectedExerciseResult
        if (result.isNullOrBlank()) {
            lastConsumedResult = null
        } else if (isLoaded && result != lastConsumedResult) {
            lastConsumedResult = result
            result.split(EXERCISE_SELECTION_SEPARATOR)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { viewModel.addExercise(it) }
            onConsumeSelectedExercise()
        }
    }

    // Offer to restore a pending draft once initial data has loaded
    LaunchedEffect(isLoaded) {
        if (!draftChecked && isLoaded) {
            draftChecked = true
            if (viewModel.getEditingSessionId() == -1L && !viewModel.hasData()) {
                val prefs = context.getSharedPreferences(
                    WorkoutViewModel.PREFS_NAME,
                    Context.MODE_PRIVATE
                )
                val suffix = "_" + viewModel.currentRoutineName
                if (prefs.contains(WorkoutViewModel.KEY_EXERCISES + suffix)) {
                    showRestoreDialog = true
                }
            }
        }
    }

    // Auto-save draft on pause (same behavior as TrackerActivity.onPause)
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleObserver = remember(lifecycleOwner) {
        LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && !isFinished.value && !showRestoreDialog) {
                saveDraft(context, viewModel)
            }
        }
    }
    DisposableEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    fun handleBack() {
        if (viewModel.hasData()) {
            showBackDialog = true
        } else {
            saveDraft(context, viewModel)
            isFinished.value = true
            onBack()
        }
    }

    BackHandler(enabled = true) {
        handleBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            // Header "Entrenando: <rutina>" (activity_tracker.xml -> tvRoutineTitle)
            Text(
                text = stringResource(R.string.tracker_title_format, currentRoutineName),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(16.dp)
            )

            Crossfade(
                targetState = isLoaded && transitionReady,
                animationSpec = tween(180),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { ready ->
                if (ready) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                    ) {
                        exercises.forEachIndexed { exerciseIndex, exercise ->
                            key(exercise.id) {
                                ExerciseCard(
                                    exercise = exercise,
                                    exerciseIndex = exerciseIndex,
                                    setCountsByExercise = setCountsByExercise,
                                    getFieldRequester = getFieldRequester,
                                    onMoveNextInColumn = moveToNextInColumn,
                                    accentColor = accentColor,
                                    onCycleUnit = {
                                        val nextUnit = when (exercise.unit) {
                                            Constants.UNIT_KG -> Constants.UNIT_LBS
                                            Constants.UNIT_LBS -> Constants.UNIT_PLACAS
                                            else -> Constants.UNIT_KG
                                        }
                                        viewModel.cycleUnit(exercise.id)
                                        Toast.makeText(
                                            context,
                                            "Unidad cambiada a $nextUnit",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onAddSet = { viewModel.addSet(exercise.id) },
                                    onUpdateWeight = { setId, weight ->
                                        viewModel.updateSetWeight(exercise.id, setId, weight)
                                    },
                                    onUpdateReps = { setId, reps ->
                                        viewModel.updateSetReps(exercise.id, setId, reps)
                                    },
                                    onDeleteSet = { setId ->
                                        val removedExercise =
                                            viewModel.removeSet(exercise.id, setId)
                                        if (removedExercise) {
                                            Toast.makeText(
                                                context,
                                                "Ejercicio eliminado de la sesión",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    onDeleteExercise = { exerciseToDelete = exercise },
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        Spacer(
                            modifier = Modifier.height(bottomSpacerHeight)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            strokeWidth = 3.dp
                        )
                    }
                }
            }
        }

        // FABs (activity_tracker.xml -> btnAddExercise / btnFinishWorkout)
        AnimatedVisibility(
            visible = !isImeVisible,
            enter = fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)) +
                slideInVertically(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffsetY = { it }
                ),
            exit = fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                slideOutVertically(
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    targetOffsetY = { it }
                ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                saveDraft(context, viewModel)
                                onOpenExerciseSelection()
                            },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.add_exercise),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { showSaveConfirm = true },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.finish_workout),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // Restore pending draft dialog (dialog_restore_session.xml)
    if (showRestoreDialog) {
        RestoreSessionDialog(
            title = stringResource(R.string.cache_session_title),
            message = stringResource(R.string.cache_session_message, currentRoutineName),
            recoverText = stringResource(R.string.recover),
            discardText = stringResource(R.string.discard),
            accentColor = accentColor,
            onRecover = {
                showRestoreDialog = false
                restoreDraft(context, viewModel)
            },
            onDiscard = {
                showRestoreDialog = false
                clearDraft(context, viewModel)
            },
            onDismiss = { showRestoreDialog = false }
        )
    }

    // Save workout confirmation
    if (showSaveConfirm) {
        SpotterConfirmDialog(
            title = "Guardar Entrenamiento",
            message = "¿Deseas guardar el entrenamiento actual?",
            confirmText = "Guardar",
            dismissText = "Cancelar",
            onConfirm = {
                showSaveConfirm = false
                viewModel.saveWorkout {
                    clearDraft(context, viewModel)
                    isFinished.value = true
                    Toast.makeText(
                        context,
                        context.getString(R.string.workout_saved),
                        Toast.LENGTH_SHORT
                    ).show()
                    onBack()
                }
            },
            onDismiss = { showSaveConfirm = false }
        )
    }

    // Back with unsaved changes dialog
    if (showBackDialog) {
        AlertDialog(
            onDismissRequest = { showBackDialog = false },
            title = {
                Text(
                    text = "Salir del entrenamiento",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Tienes cambios sin guardar. Puedes guardarlos como borrador para continuar más tarde."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBackDialog = false
                        saveDraft(context, viewModel)
                        isFinished.value = true
                        onBack()
                    }
                ) {
                    Text("Guardar borrador")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showBackDialog = false
                            clearDraft(context, viewModel)
                            isFinished.value = true
                            onBack()
                        }
                    ) {
                        Text(
                            text = "Descartar",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    TextButton(onClick = { showBackDialog = false }) {
                        Text("Cancelar")
                    }
                }
            }
        )
    }

    // Delete exercise confirmation (TrackerAdapter long click)
    exerciseToDelete?.let { exercise ->
        AlertDialog(
            onDismissRequest = { exerciseToDelete = null },
            title = {
                Text(
                    text = "Eliminar Ejercicio",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = "¿Eliminar ${exercise.name} de la sesión actual?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeExercise(exercise.id)
                        exerciseToDelete = null
                    }
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { exerciseToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExerciseCard(
    exercise: ExerciseUiState,
    exerciseIndex: Int,
    setCountsByExercise: List<Int>,
    getFieldRequester: (WorkoutFieldTarget) -> FocusRequester,
    onMoveNextInColumn: (Int, Int, Boolean) -> Unit,
    accentColor: Color,
    onCycleUnit: () -> Unit,
    onAddSet: () -> Unit,
    onUpdateWeight: (setId: Long, weight: Double) -> Unit,
    onUpdateReps: (setId: Long, reps: Int) -> Unit,
    onDeleteSet: (setId: Long) -> Unit,
    onDeleteExercise: () -> Unit,
    modifier: Modifier = Modifier
) {
    val headerKg = stringResource(R.string.header_kg)
    val headerLbs = stringResource(R.string.header_lbs)
    val headerPlates = stringResource(R.string.header_plates)
    val weightHeader = remember(exercise.unit) {
        when (exercise.unit) {
            Constants.UNIT_PLACAS -> headerPlates
            Constants.UNIT_LBS -> headerLbs
            else -> headerKg
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExerciseCardShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Nombre del ejercicio + selector de unidad (item_exercise_card.xml)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = exercise.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .focusProperties { canFocus = false }
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onDeleteExercise
                        )
                        .padding(bottom = 8.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(FieldShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .focusProperties { canFocus = false }
                        .clickable(onClick = onCycleUnit)
                ) {
                    Text(
                        text = exercise.unit.uppercase(Locale.getDefault()),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#",
                    modifier = Modifier.width(30.dp),
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.prev_label),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = weightHeader,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.reps_label),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(32.dp))
            }

            // Series
            exercise.sets.forEachIndexed { setIndex, set ->
                key(set.id) {
                    SetRow(
                        exercise = exercise,
                        exerciseIndex = exerciseIndex,
                        setCountsByExercise = setCountsByExercise,
                        getFieldRequester = getFieldRequester,
                        onMoveNextInColumn = onMoveNextInColumn,
                        setIndex = setIndex,
                        set = set,
                        accentColor = accentColor,
                        onWeightChange = { weight -> onUpdateWeight(set.id, weight) },
                        onRepsChange = { reps -> onUpdateReps(set.id, reps) },
                        onDelete = { onDeleteSet(set.id) }
                    )
                }
            }

            // Botón agregar serie
            TextButton(
                onClick = onAddSet,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .focusProperties { canFocus = false },
                colors = ButtonDefaults.textButtonColors(contentColor = accentColor)
            ) {
                Text("+ Agregar Serie")
            }
        }
    }
}

@Composable
private fun SetRow(
    exercise: ExerciseUiState,
    exerciseIndex: Int,
    setCountsByExercise: List<Int>,
    getFieldRequester: (WorkoutFieldTarget) -> FocusRequester,
    onMoveNextInColumn: (Int, Int, Boolean) -> Unit,
    setIndex: Int,
    set: SetUiState,
    accentColor: Color,
    onWeightChange: (Double) -> Unit,
    onRepsChange: (Int) -> Unit,
    onDelete: () -> Unit
) {
    var weightText by remember(set.id) {
        mutableStateOf(if (set.weight > 0) set.weight.toString() else "")
    }
    var repsText by remember(set.id) {
        mutableStateOf(if (set.reps > 0) set.reps.toString() else "")
    }
    val focusManager = LocalFocusManager.current

    val headerKg = stringResource(R.string.header_kg)
    val headerLbs = stringResource(R.string.header_lbs)
    val headerPlates = stringResource(R.string.header_plates)
    val unitLabel = remember(exercise.unit) {
        when (exercise.unit) {
            Constants.UNIT_PLACAS -> "pl"
            Constants.UNIT_LBS -> "lbs"
            else -> "kg"
        }
    }
    val weightHint = remember(exercise.unit) {
        when (exercise.unit) {
            Constants.UNIT_PLACAS -> headerPlates.lowercase()
            Constants.UNIT_LBS -> headerLbs.lowercase()
            else -> headerKg.lowercase()
        }
    }
    val previousText = remember(set.prevWeight, set.prevReps, unitLabel) {
        if (set.prevWeight > 0 || set.prevReps > 0) {
            String.format(Locale.US, "%.1f%s x %d", set.prevWeight, unitLabel, set.prevReps)
        } else {
            "-"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = (setIndex + 1).toString(),
            modifier = Modifier.width(30.dp),
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = previousText,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val weightTarget = WorkoutFieldTarget(exerciseIndex, setIndex, isRepsField = false)
        NumericField(
            value = weightText,
            onValueChange = { newValue ->
                weightText = newValue
                onWeightChange(newValue.toDoubleOrNull() ?: 0.0)
            },
            placeholder = weightHint,
            keyboardType = KeyboardType.Decimal,
            accentColor = accentColor,
            imeAction = resolveNumericFieldImeAction(
                setCountsByExercise,
                exerciseIndex,
                setIndex,
                isRepsField = false
            ),
            keyboardActions = KeyboardActions(
                onNext = { onMoveNextInColumn(exerciseIndex, setIndex, false) },
                onDone = { focusManager.clearFocus() }
            ),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
                .focusRequester(getFieldRequester(weightTarget))
        )
        val repsTarget = WorkoutFieldTarget(exerciseIndex, setIndex, isRepsField = true)
        NumericField(
            value = repsText,
            onValueChange = { newValue ->
                val filtered = newValue.filter { it.isDigit() }
                repsText = filtered
                onRepsChange(filtered.toIntOrNull() ?: 0)
            },
            placeholder = "0",
            keyboardType = KeyboardType.Number,
            accentColor = accentColor,
            imeAction = resolveNumericFieldImeAction(
                setCountsByExercise,
                exerciseIndex,
                setIndex,
                isRepsField = true
            ),
            keyboardActions = KeyboardActions(
                onNext = { onMoveNextInColumn(exerciseIndex, setIndex, true) },
                onDone = { focusManager.clearFocus() }
            ),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
                .focusRequester(getFieldRequester(repsTarget))
        )
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(32.dp)
                .focusProperties { canFocus = false }
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.close),
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun NumericField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    accentColor: Color,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    val imeInsets = WindowInsets.ime
    val density = LocalDensity.current

    LaunchedEffect(isFocused) {
        if (!isFocused) return@LaunchedEffect
        snapshotFlow { imeInsets.getBottom(density) }
            .filter { it > 0 }
            .collectLatest {
                delay(60)
                bringIntoViewRequester.bringIntoView()
            }
    }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = keyboardActions,
        cursorBrush = SolidColor(accentColor),
        modifier = modifier
            .height(40.dp)
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { isFocused = it.isFocused },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        FieldShape
                    )
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                innerTextField()
            }
        }
    )
}

@Composable
private fun RestoreSessionDialog(
    title: String,
    message: String,
    recoverText: String,
    discardText: String,
    accentColor: Color,
    onRecover: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .widthIn(min = 300.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
                Text(
                    text = message,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDiscard,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = discardText,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRecover,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        )
                    ) {
                        Text(recoverText)
                    }
                }
            }
        }
    }
}

private fun saveDraft(context: Context, viewModel: WorkoutViewModel) {
    val list = viewModel.toDraftEntries()
    if (list.isEmpty()) return

    val hasData = list.any { exercise ->
        exercise.sets.any { it.weight > 0 || it.reps > 0 }
    }

    val prefs = context.getSharedPreferences(
        WorkoutViewModel.PREFS_NAME,
        Context.MODE_PRIVATE
    )
    val editor = prefs.edit()
    val suffix = "_" + viewModel.currentRoutineName

    if (hasData) {
        val jsonExercises = draftGson.toJson(list)
        editor.putString(WorkoutViewModel.KEY_EXERCISES + suffix, jsonExercises)
        editor.putLong(
            WorkoutViewModel.KEY_CACHE_SESSION_ID + suffix,
            viewModel.getEditingSessionId()
        )
        editor.putLong(
            WorkoutViewModel.KEY_CACHE_TIMESTAMP + suffix,
            viewModel.getSessionTimestamp()
        )
    } else {
        editor.remove(WorkoutViewModel.KEY_EXERCISES + suffix)
        editor.remove(WorkoutViewModel.KEY_CACHE_SESSION_ID + suffix)
        editor.remove(WorkoutViewModel.KEY_CACHE_TIMESTAMP + suffix)
    }
    editor.apply()
}

private fun restoreDraft(context: Context, viewModel: WorkoutViewModel) {
    val prefs = context.getSharedPreferences(
        WorkoutViewModel.PREFS_NAME,
        Context.MODE_PRIVATE
    )
    val suffix = "_" + viewModel.currentRoutineName
    val json = prefs.getString(WorkoutViewModel.KEY_EXERCISES + suffix, "[]")
    // La rutina es implícita
    val restoredId = prefs.getLong(
        WorkoutViewModel.KEY_CACHE_SESSION_ID + suffix,
        -1
    )
    val restoredTs = prefs.getLong(
        WorkoutViewModel.KEY_CACHE_TIMESTAMP + suffix,
        -1
    )

    viewModel.setEditingSessionId(restoredId)
    viewModel.setSessionTimestamp(restoredTs)

    val type = object : TypeToken<List<ExerciseEntry>>() {}.type
    val restoredList: List<ExerciseEntry> =
        draftGson.fromJson(json, type) ?: emptyList()
    viewModel.restoreFromDraft(restoredList)
}

private fun clearDraft(context: Context, viewModel: WorkoutViewModel) {
    val prefs = context.getSharedPreferences(
        WorkoutViewModel.PREFS_NAME,
        Context.MODE_PRIVATE
    )
    val suffix = "_" + viewModel.currentRoutineName
    val editor = prefs.edit()
    editor.remove(WorkoutViewModel.KEY_EXERCISES + suffix)
    editor.remove(WorkoutViewModel.KEY_CACHE_SESSION_ID + suffix)
    editor.remove(WorkoutViewModel.KEY_CACHE_TIMESTAMP + suffix)
    editor.apply()
}
