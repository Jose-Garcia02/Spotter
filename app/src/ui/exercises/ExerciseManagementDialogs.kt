package com.josegarcia.appgym.ui.exercises

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.util.Constants
import com.josegarcia.appgym.util.ExerciseUtils

@Composable
internal fun ExerciseFormDialog(
    exercise: ExerciseCatalog?,
    initialName: String = "",
    muscleOptions: List<String>,
    validateName: (String) -> String?,
    onConfirm: (name: String, unit: String, muscleTag: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val containerColor =
        if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface

    var name by remember(exercise, initialName) {
        mutableStateOf(exercise?.name ?: initialName)
    }
    var unit by remember(exercise, initialName) {
        mutableStateOf(
            if (exercise == null) {
                if (ExerciseUtils.shouldUsePlacas(initialName)) Constants.UNIT_PLACAS else Constants.UNIT_KG
            } else {
                ExerciseUtils.normalizeUnitForStorage(exercise.defaultUnit)
            }
        )
    }
    var muscleTag by remember(exercise, muscleOptions) {
        val selectedMuscle = exercise?.muscleTag
        mutableStateOf(
            muscleOptions.firstOrNull { it.equals(selectedMuscle, ignoreCase = true) }
                ?: muscleOptions.firstOrNull()
                ?: "Otro"
        )
    }
    var errorMessage by remember(exercise, initialName) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = containerColor,
        title = {
            Row {
                Icon(
                    imageVector = if (exercise == null) Icons.Default.FitnessCenter else Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = if (exercise == null) "Nuevo ejercicio" else "Editar ejercicio",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text("Nombre del ejercicio") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = { errorMessage?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )

                Column {
                    Text(
                        text = "Unidad de medida",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Constants.UNIT_KG to "KG",
                            Constants.UNIT_LBS to "LBS",
                            Constants.UNIT_PLACAS to "Placas"
                        ).forEach { (value, label) ->
                            FilterChip(
                                selected = unit == value,
                                onClick = { unit = value },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = "Grupo muscular",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        muscleOptions.forEach { option ->
                            FilterChip(
                                selected = muscleTag == option,
                                onClick = { muscleTag = option },
                                label = { Text(option) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val validationError = validateName(trimmed)
                    if (validationError != null) {
                        errorMessage = validationError
                    } else {
                        onConfirm(trimmed, unit, muscleTag)
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
internal fun DeleteExerciseDialog(
    exerciseName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val containerColor =
        if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = containerColor,
        icon = {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Eliminar ejercicio", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "¿Seguro que deseas eliminar \"$exerciseName\" del catálogo? " +
                    "Tus registros anteriores en el historial se conservarán."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Eliminar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
