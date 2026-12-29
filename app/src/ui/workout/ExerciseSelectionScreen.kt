package com.josegarcia.appgym.ui.workout

import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.queries.ExerciseCatalogDao
import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.ui.shared.SpotterEmptyState
import com.josegarcia.appgym.ui.shared.SpotterTopBar
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.util.Constants
import com.josegarcia.appgym.util.ExerciseUtils

private val SearchBarShape = RoundedCornerShape(28.dp)
private val CardShape = RoundedCornerShape(16.dp)
private val ActionButtonShape = RoundedCornerShape(16.dp)

@Composable
fun ExerciseSelectionScreen(
    onBack: () -> Unit,
    onExerciseSelected: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    val catalogDao = remember(context) {
        AppDatabase.getDatabase(context).exerciseCatalogDao()
    }
    val catalog by catalogDao.getAllActive().observeAsState(initial = emptyList())

    var historyNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var createdItems by remember { mutableStateOf<List<SelectableExerciseItem>>(emptyList()) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedMuscle by rememberSaveable { mutableStateOf(MUSCLE_FILTER_ALL) }
    val selectedMap = remember { mutableStateMapOf<String, Boolean>() }
    val selectedCount by remember { derivedStateOf { selectedMap.size } }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        AppDatabase.databaseWriteExecutor.execute {
            val names = AppDatabase.getDatabase(context).workoutDao().getAllExerciseNames()
            Handler(Looper.getMainLooper()).post {
                historyNames = names
            }
        }
    }

    val allExercises = remember(catalog, historyNames, createdItems) {
        buildSelectableExercises(
            catalog = catalog,
            historyNames = historyNames,
            createdItems = createdItems
        )
    }

    val muscleFilters = remember(allExercises) {
        buildAvailableMuscleFilters(allExercises)
    }

    LaunchedEffect(muscleFilters) {
        if (selectedMuscle != MUSCLE_FILTER_ALL && selectedMuscle !in muscleFilters) {
            selectedMuscle = MUSCLE_FILTER_ALL
        }
    }

    val createMuscleOptions = remember(catalog) {
        buildCreateMuscleOptions(catalog)
    }

    val filteredExercises = remember(allExercises, query, selectedMuscle) {
        filterSelectableExercises(
            items = allExercises,
            query = query,
            selectedMuscle = selectedMuscle
        )
    }

    val onToggleExercise: (String) -> Unit = remember {
        { name ->
            if (selectedMap[name] == true) {
                selectedMap.remove(name)
            } else {
                selectedMap[name] = true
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
            title = "Seleccionar ejercicios",
            onBack = onBack,
            actions = {
                FilledTonalButton(
                    onClick = { showCreateDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Nuevo",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )

        SearchInput(
            query = query,
            onQueryChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = muscleFilters,
                key = { it }
            ) { muscle ->
                FilterChip(
                    selected = selectedMuscle == muscle,
                    onClick = { selectedMuscle = muscle },
                    label = { Text(text = muscle) }
                )
            }
        }

        if (filteredExercises.isEmpty()) {
            val trimmedQuery = query.trim()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                SpotterEmptyState(
                    icon = Icons.Default.SearchOff,
                    title = "Sin resultados",
                    subtitle = "No encontramos ejercicios que coincidan con tu búsqueda."
                )
                FilledTonalButton(
                    onClick = { showCreateDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (trimmedQuery.isNotBlank()) {
                            "Crear \"$trimmedQuery\""
                        } else {
                            "Crear nuevo ejercicio"
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = filteredExercises,
                    key = { it.name }
                ) { item ->
                    val isSelected = selectedMap[item.name] == true
                    ExerciseSelectionCard(
                        item = item,
                        checked = isSelected,
                        isDark = isDark,
                        onToggle = onToggleExercise
                    )
                }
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
                Button(
                    onClick = {
                        onExerciseSelected(formatSelectionResult(selectedMap.keys.toList()))
                    },
                    enabled = selectedCount > 0,
                    shape = ActionButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = if (selectedCount == 0) {
                            "Selecciona ejercicios"
                        } else {
                            "Agregar ejercicios ($selectedCount)"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateExerciseDialog(
            initialName = query.trim(),
            muscleOptions = createMuscleOptions,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, muscleTag, unit ->
                showCreateDialog = false
                val newItem = SelectableExerciseItem(
                    name = name,
                    muscleTag = muscleTag,
                    unit = unit
                )
                createdItems = createdItems
                    .filterNot { it.name.equals(name, ignoreCase = true) } + newItem
                if (selectedMap.keys.none { it.equals(name, ignoreCase = true) }) {
                    selectedMap[name] = true
                }
                createCatalogExercise(
                    catalogDao = catalogDao,
                    name = name,
                    unit = unit,
                    muscleTag = muscleTag
                )
            }
        )
    }
}

@Composable
private fun SearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(SearchBarShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "Buscar ejercicio...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Limpiar búsqueda",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(10.dp))
        }
    }
}

@Composable
private fun ExerciseSelectionCard(
    item: SelectableExerciseItem,
    checked: Boolean,
    isDark: Boolean,
    onToggle: (String) -> Unit
) {
    val containerColor = if (checked) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.7f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val border = if (checked) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(containerColor)
            .border(border, CardShape)
            .clickable { onToggle(item.name) }
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${item.muscleTag} · ${item.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle(item.name) }
        )
    }
}

@Composable
private fun CreateExerciseDialog(
    initialName: String,
    muscleOptions: List<String>,
    onDismiss: () -> Unit,
    onCreate: (name: String, muscleTag: String, unit: String) -> Unit
) {
    var text by remember(initialName) { mutableStateOf(initialName) }
    var selectedMuscle by remember(initialName, muscleOptions) {
        mutableStateOf(muscleOptions.firstOrNull() ?: DEFAULT_MUSCLE_TAG)
    }
    var selectedUnit by remember(initialName) {
        mutableStateOf(
            if (ExerciseUtils.shouldUsePlacas(initialName)) {
                Constants.UNIT_PLACAS
            } else {
                Constants.UNIT_KG
            }
        )
    }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Nuevo ejercicio",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        showError = false
                    },
                    label = { Text("Nombre del ejercicio") },
                    singleLine = true,
                    isError = showError,
                    supportingText = if (showError) {
                        { Text("Nombre requerido") }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth()
                )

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
                    muscleOptions.forEach { muscle ->
                        FilterChip(
                            selected = selectedMuscle == muscle,
                            onClick = { selectedMuscle = muscle },
                            label = { Text(muscle) }
                        )
                    }
                }

                Text(
                    text = "Unidad",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EXERCISE_CREATE_UNITS.forEach { unit ->
                        FilterChip(
                            selected = selectedUnit == unit,
                            onClick = { selectedUnit = unit },
                            label = { Text(unitLabel(unit)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isEmpty()) {
                        showError = true
                    } else {
                        onCreate(trimmed, selectedMuscle, selectedUnit)
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun unitLabel(unit: String): String = when (unit) {
    Constants.UNIT_KG -> "KG"
    Constants.UNIT_LBS -> "LBS"
    Constants.UNIT_PLACAS -> "Placas"
    else -> unit
}

private fun createCatalogExercise(
    catalogDao: ExerciseCatalogDao,
    name: String,
    unit: String,
    muscleTag: String
) {
    AppDatabase.databaseWriteExecutor.execute {
        try {
            if (catalogDao.getByName(name) == null) {
                catalogDao.insert(
                    ExerciseCatalog(
                        name = name,
                        defaultUnit = ExerciseUtils.normalizeUnitForStorage(unit),
                        muscleTag = muscleTag.ifBlank { DEFAULT_MUSCLE_TAG }
                    )
                )
            }
        } catch (_: Exception) {
            // If it already exists (unique constraint), ignore
        }
    }
}
