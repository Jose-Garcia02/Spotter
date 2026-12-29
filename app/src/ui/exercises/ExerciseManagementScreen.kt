package com.josegarcia.appgym.ui.exercises

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.ui.shared.SpotterEmptyState
import com.josegarcia.appgym.ui.shared.SpotterTopBar
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.ui.workout.buildCreateMuscleOptions

private val SearchBarShape = RoundedCornerShape(28.dp)
private val CardShape = RoundedCornerShape(16.dp)
private val BadgeShape = RoundedCornerShape(8.dp)

@Composable
fun ExerciseManagementScreen(
    onBack: () -> Unit,
    viewModel: ExerciseManagementViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val isDark = LocalIsDarkTheme.current
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    val exercises by viewModel.allExercises.observeAsState(emptyList())
    val allModels = remember(exercises) { buildExerciseCardModels(exercises) }
    val exercisesById = remember(exercises) { exercises.associateBy { it.id } }
    val muscleFilters = remember(exercises) { buildManagementMuscleFilters(exercises) }

    var query by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf(EXERCISE_MGMT_FILTER_ALL) }
    var showExerciseDialog by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<ExerciseCatalog?>(null) }
    var deletingExercise by remember { mutableStateOf<ExerciseCatalog?>(null) }

    LaunchedEffect(muscleFilters) {
        if (selectedMuscle != EXERCISE_MGMT_FILTER_ALL && selectedMuscle !in muscleFilters) {
            selectedMuscle = EXERCISE_MGMT_FILTER_ALL
        }
    }

    val isGroupedMode = selectedMuscle == EXERCISE_MGMT_FILTER_ALL && query.isBlank()
    val filteredModels = remember(allModels, query, selectedMuscle) {
        filterExerciseCardModels(allModels, query, selectedMuscle)
    }
    val sections = remember(filteredModels, isGroupedMode) {
        if (isGroupedMode) groupExerciseCardModels(filteredModels) else emptyList()
    }

    val onEditById: (Long) -> Unit = remember(exercisesById) {
        { id ->
            exercisesById[id]?.let {
                editingExercise = it
                showExerciseDialog = true
            }
        }
    }
    val onDeleteById: (Long) -> Unit = remember(exercisesById) {
        { id ->
            exercisesById[id]?.let {
                deletingExercise = it
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        SpotterTopBar(
            title = "Gestionar ejercicios",
            onBack = onBack,
            actions = {
                FilledTonalButton(
                    onClick = {
                        editingExercise = null
                        showExerciseDialog = true
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nuevo", fontWeight = FontWeight.SemiBold)
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(min = 52.dp)
                .clip(SearchBarShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = "Buscar ejercicio o músculo...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        innerTextField()
                    }
                }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpiar búsqueda",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = muscleFilters,
                key = { it },
                contentType = { "muscle_chip" }
            ) { muscle ->
                FilterChip(
                    selected = selectedMuscle == muscle,
                    onClick = { selectedMuscle = muscle },
                    label = { Text(muscle) }
                )
            }
        }

        val resultCount = filteredModels.size
        val summary = if (isGroupedMode) {
            if (resultCount == 1) "1 ejercicio" else "$resultCount ejercicios"
        } else {
            if (resultCount == 1) "1 resultado" else "$resultCount resultados"
        }
        Text(
            text = summary,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        if (filteredModels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (exercises.isEmpty()) {
                    SpotterEmptyState(
                        icon = Icons.Default.FitnessCenter,
                        title = "Sin ejercicios",
                        subtitle = "Crea tu primer ejercicio para empezar a armar tus rutinas."
                    )
                    FilledTonalButton(
                        onClick = {
                            editingExercise = null
                            showExerciseDialog = true
                        }
                    ) {
                        Text("Crear ejercicio")
                    }
                } else {
                    SpotterEmptyState(
                        icon = Icons.Default.SearchOff,
                        title = "Sin resultados",
                        subtitle = "No encontramos ejercicios que coincidan con tu búsqueda."
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val trimmedQuery = query.trim()
                        if (trimmedQuery.isNotBlank()) {
                            FilledTonalButton(
                                onClick = {
                                    editingExercise = null
                                    showExerciseDialog = true
                                }
                            ) {
                                Text("Crear \"$trimmedQuery\"")
                            }
                        }
                        TextButton(onClick = {
                            query = ""
                            selectedMuscle = EXERCISE_MGMT_FILTER_ALL
                        }) {
                            Text("Limpiar filtros")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isGroupedMode) {
                    sections.forEachIndexed { index, section ->
                        item(
                            key = section.key,
                            contentType = "header"
                        ) {
                            ExerciseSectionHeader(
                                headerText = section.headerText,
                                first = index == 0
                            )
                        }
                        items(
                            items = section.exercises,
                            key = { it.id },
                            contentType = { "exercise" }
                        ) { item ->
                            ExerciseCatalogCard(
                                item = item,
                                cardColor = cardColor,
                                borderColor = borderColor,
                                onEdit = onEditById,
                                onDelete = onDeleteById
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredModels,
                        key = { it.id },
                        contentType = { "exercise" }
                    ) { item ->
                        ExerciseCatalogCard(
                            item = item,
                            cardColor = cardColor,
                            borderColor = borderColor,
                            onEdit = onEditById,
                            onDelete = onDeleteById
                        )
                    }
                }
            }
        }
    }

    if (showExerciseDialog) {
        val editing = editingExercise
        val muscleOptions = remember(exercises) { buildCreateMuscleOptions(exercises) }
        ExerciseFormDialog(
            exercise = editing,
            initialName = if (editing == null) query.trim() else "",
            muscleOptions = muscleOptions,
            validateName = { candidate ->
                validateExerciseName(candidate, exercises, editing?.id)
            },
            onConfirm = { name, unit, muscleTag ->
                if (editing == null) {
                    viewModel.insertExercise(name, unit, muscleTag)
                } else {
                    viewModel.updateExercise(editing, name, unit, muscleTag)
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
private fun ExerciseSectionHeader(
    headerText: String,
    first: Boolean
) {
    Row(
        modifier = Modifier.padding(top = if (first) 2.dp else 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = headerText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExerciseCatalogCard(
    item: ExerciseCardUiModel,
    cardColor: Color,
    borderColor: Color,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(cardColor)
            .border(1.dp, borderColor, CardShape)
            .clickable { onEdit(item.id) }
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.muscleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.secondaryContainer, BadgeShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
                Text(
                    text = item.unitBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, BadgeShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        IconButton(onClick = { onEdit(item.id) }) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Editar ${item.name}",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = { onDelete(item.id) }) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Eliminar ${item.name}",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
