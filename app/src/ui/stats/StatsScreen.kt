package com.josegarcia.appgym.ui.stats

import android.app.Application
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.models.ExerciseProgressEntry
import com.josegarcia.appgym.ui.shared.SpotterEmptyState
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.ui.theme.SpotterColors
import com.josegarcia.appgym.util.RoutineColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_SERIES = 6
private const val EMPTY_SELECT_TITLE = "Selecciona un ejercicio"
private const val EMPTY_SELECT_SUBTITLE = "Elige un ejercicio para ver su progreso."
private const val EMPTY_RANGE_TITLE = "Sin datos en este rango"
private const val EMPTY_RANGE_SUBTITLE = "Prueba con otro rango o registra más entrenamientos."

private enum class StatsSubScreen {
    WEIGHT,
    PERFORMANCE
}

private val SeriesColors = listOf(
    SpotterColors.VividBlue,
    SpotterColors.VividRed,
    SpotterColors.VividGreen,
    SpotterColors.VividYellow,
    Color.Magenta,
    Color.Cyan
)

@Composable
fun StatsScreen() {
    var subScreen by remember { mutableStateOf<StatsSubScreen?>(null) }

    BackHandler(enabled = subScreen != null) { subScreen = null }

    Crossfade(
        targetState = subScreen,
        animationSpec = tween(180),
        label = "stats_subscreen"
    ) { current ->
        when (current) {
            StatsSubScreen.WEIGHT -> BodyWeightScreen(onBack = { subScreen = null })
            StatsSubScreen.PERFORMANCE -> PerformanceScreen(onBack = { subScreen = null })
            null -> StatsContent(
                onOpenWeight = { subScreen = StatsSubScreen.WEIGHT },
                onOpenPerformance = { subScreen = StatsSubScreen.PERFORMANCE }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatsContent(
    onOpenWeight: () -> Unit,
    onOpenPerformance: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val scope = rememberCoroutineScope()

    val activityOwner = (context as? ViewModelStoreOwner)
        ?: checkNotNull(LocalViewModelStoreOwner.current)
    val viewModel: StatsViewModel = viewModel(
        viewModelStoreOwner = activityOwner,
        factory = remember(application) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StatsViewModel(application) as T
                }
            }
        }
    )

    val exercisesState by viewModel.exercises.observeAsState()
    val exerciseProgress by viewModel.exerciseProgress.observeAsState(emptyList())
    val loadedExercise by viewModel.loadedExercise.observeAsState()
    val exercises = exercisesState.orEmpty()

    var selectedExercise by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRange by remember { mutableStateOf(StatsTimeRange.MONTH_1) }
    var showExercisePicker by remember { mutableStateOf(false) }

    LaunchedEffect(exercisesState) {
        val list = exercisesState ?: return@LaunchedEffect
        if (selectedExercise == null || selectedExercise !in list) {
            selectedExercise = list.firstOrNull()
        }
    }

    LaunchedEffect(selectedExercise) {
        val exercise = selectedExercise ?: return@LaunchedEffect
        viewModel.loadExerciseProgress(exercise)
    }

    val currentProgress = if (loadedExercise != null && loadedExercise == selectedExercise) {
        exerciseProgress
    } else {
        emptyList()
    }
    val filteredProgress = remember(currentProgress, selectedRange) {
        filterProgressByRange(currentProgress, selectedRange)
    }
    val allSeries = remember(filteredProgress) {
        val maxSeries = (filteredProgress.maxOfOrNull { it.setOrder } ?: 0)
            .coerceAtMost(MAX_SERIES)
        if (maxSeries > 0) (1..maxSeries).toList() else emptyList()
    }
    var selectedSeries by remember(selectedExercise) { mutableIntStateOf(1) }
    LaunchedEffect(allSeries) {
        if (allSeries.isNotEmpty() && selectedSeries !in allSeries) {
            selectedSeries = allSeries.first()
        }
    }
    val seriesLine = remember(filteredProgress, selectedSeries) {
        buildSeriesLine(filteredProgress, selectedSeries, SeriesColors)
    }
    val summary = remember(filteredProgress) {
        computeExerciseSummary(filteredProgress)
    }

    val isDark = LocalIsDarkTheme.current
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceContainer
    val weightIconTint = RoutineColor.resolveComposeColor(RoutineColor.VIVID_GREEN, isDark)
    val performanceIconTint = RoutineColor.resolveComposeColor(RoutineColor.VIVID_BLUE, isDark)

    val summaryDateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val latestDateText = remember(summary?.latestDate, summaryDateFormat) {
        summary?.let { summaryDateFormat.format(Date(it.latestDate)) }.orEmpty()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = 24.dp)
        ) {
            Text(
                text = "Progreso",
                color = textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatsQuickCard(
                    title = "Peso corporal",
                    icon = Icons.Default.Assessment,
                    iconTint = weightIconTint,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        scope.launch {
                            val logs = withContext(Dispatchers.IO) {
                                AppDatabase.getDatabase(application).bodyWeightDao().getAllLogsSync()
                            }
                            if (!logs.isNullOrEmpty()) {
                                onOpenWeight()
                            } else {
                                Toast.makeText(
                                    context,
                                    "No hay datos de peso registrados aún.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
                StatsQuickCard(
                    title = "Rendimiento",
                    icon = Icons.Default.FitnessCenter,
                    iconTint = performanceIconTint,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPerformance
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            Card(
                onClick = { showExercisePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ejercicio",
                            color = textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = selectedExercise ?: EMPTY_SELECT_TITLE,
                            color = textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Cambiar ejercicio",
                        tint = textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsTimeRange.entries.forEach { range ->
                    val selected = selectedRange == range
                    FilterChip(
                        selected = selected,
                        onClick = { selectedRange = range },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = cardColor,
                            labelColor = textSecondary,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        label = {
                            Text(
                                text = range.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryCard(
                    title = "Mejor marca (PR)",
                    value = summary?.let { "${it.prWeightText} ${it.prUnitLabel}" } ?: "—",
                    detail = summary?.let { "${it.prReps} reps" } ?: "Sin datos",
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = "Último registro",
                    value = summary?.let { "${it.latestWeightText} ${it.latestUnitLabel}" } ?: "—",
                    detail = summary?.let { "${it.latestReps} reps · $latestDateText" } ?: "Sin datos",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    if (seriesLine != null) {
                        StatsProgressChart(
                            line = seriesLine,
                            showPointDots = selectedRange != StatsTimeRange.ALL,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                        )
                    } else {
                        SpotterEmptyState(
                            icon = Icons.AutoMirrored.Filled.ShowChart,
                            title = if (selectedExercise == null) {
                                EMPTY_SELECT_TITLE
                            } else {
                                EMPTY_RANGE_TITLE
                            },
                            subtitle = if (selectedExercise == null) {
                                EMPTY_SELECT_SUBTITLE
                            } else {
                                EMPTY_RANGE_SUBTITLE
                            },
                            modifier = Modifier.height(260.dp)
                        )
                    }

                    if (allSeries.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allSeries.forEach { order ->
                                val dotColor = SeriesColors[(order - 1).coerceAtLeast(0) % SeriesColors.size]
                                FilterChip(
                                    selected = order == selectedSeries,
                                    onClick = { selectedSeries = order },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = cardColor,
                                        labelColor = textSecondary,
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    label = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Serie $order",
                                                fontSize = 13.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showExercisePicker) {
            ExercisePickerSheet(
                exercises = exercises,
                selectedExercise = selectedExercise,
                onSelect = { item ->
                    if (item != selectedExercise) {
                        selectedExercise = item
                    }
                    showExercisePicker = false
                },
                onDismiss = { showExercisePicker = false }
            )
        }
    }
}

@Composable
private fun StatsQuickCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExercisePickerSheet(
    exercises: List<String>,
    selectedExercise: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(exercises, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            exercises
        } else {
            exercises.filter { it.contains(trimmed, ignoreCase = true) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Text(
                text = "Selecciona un ejercicio",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            ExerciseSearchField(
                query = query,
                onQueryChange = { query = it }
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sin resultados",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                ) {
                    items(filtered, key = { it }) { item ->
                        val isSelected = item == selectedExercise
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable { onSelect(item) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseSearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "Buscar ejercicio...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp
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
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }
    }
}

private class StatsViewModel(application: Application) : AndroidViewModel(application) {

    private val workoutDao = AppDatabase.getDatabase(application).workoutDao()

    private val _exercises = MutableLiveData<List<String>>()
    val exercises: LiveData<List<String>> get() = _exercises

    private val _exerciseProgress = MutableLiveData<List<ExerciseProgressEntry>>()
    val exerciseProgress: LiveData<List<ExerciseProgressEntry>> get() = _exerciseProgress

    private val _loadedExercise = MutableLiveData<String?>()
    val loadedExercise: LiveData<String?> get() = _loadedExercise

    @Volatile
    private var requestedExercise: String? = null

    init {
        AppDatabase.databaseWriteExecutor.execute {
            val exercises = workoutDao.getExercisesWithHistory()
            _exercises.postValue(exercises)
        }
    }

    fun loadExerciseProgress(exerciseName: String) {
        requestedExercise = exerciseName
        AppDatabase.databaseWriteExecutor.execute {
            val data = workoutDao.getDetailedProgressForExercise(exerciseName)
            if (requestedExercise == exerciseName) {
                _exerciseProgress.postValue(data)
                _loadedExercise.postValue(exerciseName)
            }
        }
    }
}
