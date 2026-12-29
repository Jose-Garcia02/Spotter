package com.josegarcia.appgym.ui.exercises

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.ui.workout.buildCreateMuscleOptions
import com.josegarcia.appgym.util.ExerciseUtils
import com.josegarcia.appgym.util.RoutineColor

private val UNITS = listOf("kg", "lbs", "placas")

@Composable
fun ExerciseManagementScreen(
    onBack: () -> Unit,
    viewModel: ExerciseManagementViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val exercises by viewModel.allExercises.observeAsState(emptyList())
    val muscleOptions = remember(exercises) { buildCreateMuscleOptions(exercises) }
    var showExerciseDialog by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<ExerciseCatalog?>(null) }
    var deletingExercise by remember { mutableStateOf<ExerciseCatalog?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Button(
            onClick = {
                editingExercise = null
                showExerciseDialog = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "+ Crear ejercicio")
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(exercises, key = { it.id }) { exercise ->
                ExerciseCatalogItem(
                    exercise = exercise,
                    onEdit = {
                        editingExercise = exercise
                        showExerciseDialog = true
                    },
                    onDelete = { deletingExercise = exercise }
                )
            }
        }
    }

    if (showExerciseDialog) {
        ExerciseFormDialog(
            exercise = editingExercise,
            muscleOptions = muscleOptions,
            onConfirm = { name, unit, muscleTag ->
                val editing = editingExercise
                if (editing == null) {
                    viewModel.insertExercise(name, unit, muscleTag)
                } else {
                    viewModel.updateExercise(editing.id, name, unit, muscleTag)
                }
                showExerciseDialog = false
                editingExercise = null
            },
            onDismiss = {
                showExerciseDialog = false
                editingExercise = null
            }
        )
    }

    deletingExercise?.let { exercise ->
        DeleteExerciseDialog(
            exerciseName = exercise.name,
            onConfirm = {
                viewModel.deleteExercise(exercise.id)
                deletingExercise = null
            },
            onDismiss = { deletingExercise = null }
        )
    }
}

@Composable
private fun ExerciseCatalogItem(
    exercise: ExerciseCatalog,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val editColor = RoutineColor.resolveComposeColor(RoutineColor.VIVID_BLUE, isDark)
    val deleteColor = RoutineColor.resolveComposeColor(RoutineColor.VIVID_RED, isDark)
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = cardColor, shape = shape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.name,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ExerciseUtils.normalizeUnitForStorage(exercise.defaultUnit),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = exercise.muscleTag,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.secondary)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onEdit),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Editar",
                tint = editColor,
                modifier = Modifier.size(24.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Eliminar",
                tint = deleteColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun ExerciseFormDialog(
    exercise: ExerciseCatalog?,
    muscleOptions: List<String>,
    onConfirm: (name: String, unit: String, muscleTag: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    var name by remember(exercise) { mutableStateOf(exercise?.name ?: "") }
    var unit by remember(exercise) {
        mutableStateOf(
            if (exercise == null) UNITS.first()
            else ExerciseUtils.normalizeUnitForStorage(exercise.defaultUnit).takeIf { it in UNITS } ?: UNITS.first()
        )
    }
    var muscleTag by remember(exercise, muscleOptions) {
        mutableStateOf(
            exercise?.muscleTag?.takeIf { tag -> muscleOptions.any { it.equals(tag, ignoreCase = true) } }
                ?: muscleOptions.firstOrNull()
                ?: "Otro"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .background(color = cardColor, shape = RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Text(
                text = if (exercise == null) "Crear ejercicio" else "Editar ejercicio",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            if (name.isEmpty()) {
                                Text(
                                    text = "Nombre del ejercicio",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 16.sp
                                )
                            }
                            innerTextField()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Unidad de medida",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            SpinnerField(
                value = unit,
                options = UNITS,
                onSelect = { unit = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Grupo muscular",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            SpinnerField(
                value = muscleTag,
                options = muscleOptions,
                onSelect = { muscleTag = it }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Cancelar",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        if (trimmedName.isEmpty()) {
                            Toast.makeText(context, "El nombre es obligatorio", Toast.LENGTH_SHORT).show()
                        } else {
                            onConfirm(trimmedName, unit, muscleTag)
                        }
                    }
                ) {
                    Text(text = "Guardar")
                }
            }
        }
    }
}

@Composable
private fun SpinnerField(
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { expanded = true }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DeleteExerciseDialog(
    exerciseName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val deleteColor = RoutineColor.resolveComposeColor(RoutineColor.VIVID_RED, isDark)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .background(color = cardColor, shape = RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Text(
                text = "Eliminar ejercicio",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "¿Estás seguro de que deseas eliminar $exerciseName?",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Cancelar",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = deleteColor,
                        contentColor = Color.White
                    )
                ) {
                    Text(text = "Eliminar")
                }
            }
        }
    }
}
