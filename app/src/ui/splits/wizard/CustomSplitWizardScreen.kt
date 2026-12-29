package com.josegarcia.appgym.ui.splits.wizard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.tables.*
import com.josegarcia.appgym.ui.shared.SpotterEmptyState
import com.josegarcia.appgym.ui.splits.*
import com.josegarcia.appgym.util.RoutineColor

@Composable
fun CustomSplitWizardScreen(
    splitId: Long = -1L,
    isInitialSetup: Boolean,
    onBack: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val isExisting = splitId > 0L
    var isLoading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    var editorData by remember { mutableStateOf<SplitEditorData?>(null) }
    var showDaysStep by remember { mutableStateOf(!isExisting) }
    var daysInput by remember { mutableStateOf("") }
    var daysError by remember { mutableStateOf<String?>(null) }
    var wizardStarted by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(splitId) {
        if (isExisting) {
            AppDatabase.databaseWriteExecutor.execute {
                val loaded = SplitWizardSupport.loadExistingSplitForEdit(context, splitId.toInt())
                SplitWizardSupport.runOnMain {
                    if (loaded != null && loaded.routines.isNotEmpty()) {
                        editorData = loaded
                        showDaysStep = false
                    } else {
                        loadFailed = true
                    }
                    isLoading = false
                }
            }
        } else {
            val dm = SplitDraftManager.getInstance()
            if (wizardStarted && dm.hasDraft()) {
                val loaded = SplitWizardSupport.loadDraftForEdit()
                if (loaded != null && loaded.routines.isNotEmpty()) {
                    editorData = loaded
                    showDaysStep = false
                } else {
                    showDaysStep = true
                }
            } else {
                dm.clear()
                showDaysStep = true
            }
            isLoading = false
        }
    }

    val handleBack: () -> Unit = {
        if (!isExisting && editorData != null) {
            SplitDraftManager.getInstance().clear()
        }
        onBack()
    }

    BackHandler(enabled = showDaysStep || isLoading || loadFailed) {
        handleBack()
    }

    when {
        isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        loadFailed -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                SpotterEmptyState(
                    icon = Icons.Default.Warning,
                    title = "No se pudo cargar la rutina",
                    subtitle = "El plan seleccionado no existe o no tiene días.",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        showDaysStep && editorData == null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Rutina Personalizada",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                    Text(
                        text = "¿Cuántos días entrenas por semana?",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    DaysCountInput(
                        value = daysInput,
                        onValueChange = {
                            daysInput = it
                            daysError = null
                        },
                        hasError = daysError != null
                    )
                    if (daysError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = daysError ?: "",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    } else {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                    Button(
                        onClick = {
                            val input = daysInput.trim()
                            val error = when {
                                input.isEmpty() -> "Ingresa un número"
                                input.toIntOrNull() == null -> "Número inválido"
                                input.toInt() !in 1..7 -> "Entre 1 y 7 días"
                                else -> null
                            }
                            if (error != null) {
                                daysError = error
                            } else {
                                val days = input.toInt()
                                val isHybrid = SetupWizardState.isHybrid
                                val splitName = if (isHybrid) "Rutina Híbrida" else "Rutina Personalizada"
                                val splitType = if (isHybrid) "Hybrid" else "Custom"
                                val split = Split(splitName, "$days días por semana", false, splitType)
                                val routines = (1..days).map { day ->
                                    Routine(
                                        splitId = 0,
                                        name = "Día $day",
                                        colorKey = RoutineColor.PRIMARY_ACCENT,
                                        isSystem = false,
                                        orderIndex = day
                                    )
                                }
                                SplitDraftManager.getInstance().startDraft(split, routines)
                                editorData = SplitEditorData(
                                    splitId = 0,
                                    splitName = splitName,
                                    routines = routines,
                                    exercisesByRoutine = routines.indices.associateWith { emptyList<RoutineExercise>() }
                                )
                                SetupWizardState.isHybrid = false
                                wizardStarted = true
                                showDaysStep = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(text = "Crear Rutina")
                    }
                }
            }
        }
        else -> {
            editorData?.let { data ->
                SplitEditorHost(
                    initialData = data,
                    isInitialSetup = isInitialSetup,
                    onBack = onBack,
                    onSaved = onFinished
                )
            }
        }
    }
}

@Composable
private fun DaysCountInput(
    value: String,
    onValueChange: (String) -> Unit,
    hasError: Boolean
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val lineColor = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            fontSize = 16.sp,
            color = textColor,
            textAlign = TextAlign.Center
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { innerTextField ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = "Ej: 3, 4, 5...",
                            fontSize = 16.sp,
                            color = hintColor,
                            textAlign = TextAlign.Center
                        )
                    }
                    innerTextField()
                }
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(thickness = 1.dp, color = lineColor)
            }
        }
    )
}
