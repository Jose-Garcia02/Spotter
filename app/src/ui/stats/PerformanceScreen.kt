package com.josegarcia.appgym.ui.stats

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.ui.shared.SpotterEmptyState
import com.josegarcia.appgym.ui.shared.SpotterTopBar

private val ExerciseCardShape = RoundedCornerShape(16.dp)
private val TrendPillShape = RoundedCornerShape(10.dp)
private val SummaryBarShape = RoundedCornerShape(4.dp)

@Composable
fun PerformanceScreen(
    onBack: () -> Unit,
    viewModel: PerformanceViewModel = viewModel()
) {
    val routinesState by viewModel.getRoutinesWithHistory().observeAsState()
    val routines = routinesState.orEmpty()
    val header by viewModel.getComparisonHeader().observeAsState("")
    val results by viewModel.getComparisonResults().observeAsState(emptyList())
    val comparisonDates by viewModel.getComparisonDates().observeAsState(null)
    val isLoading by viewModel.getIsLoading().observeAsState(false)

    var currentRoutineName by rememberSaveable { mutableStateOf<String?>(null) }

    val summary = remember(results) { buildPerformanceSummary(results) }

    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        viewModel.loadRoutines()
    }

    LaunchedEffect(routinesState) {
        val list = routinesState ?: return@LaunchedEffect
        if (list.isEmpty()) return@LaunchedEffect
        val selected = currentRoutineName?.takeIf { it in list } ?: list.first()
        if (selected != currentRoutineName) {
            currentRoutineName = selected
        }
        viewModel.compareCurrentVsPrevious(selected)
    }

    val headerText = when {
        routinesState == null -> "No hay sesiones previas para comparar"
        routines.isEmpty() -> "Sin rutinas para comparar."
        header.isNotBlank() -> header
        else -> "No hay sesiones previas para comparar"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SpotterTopBar(
            title = "Rendimiento",
            onBack = onBack
        )

        if (routines.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(routines, key = { it }) { routine ->
                    val selected = routine == currentRoutineName
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (routine != currentRoutineName) {
                                currentRoutineName = routine
                                viewModel.compareCurrentVsPrevious(routine)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        label = {
                            Text(
                                text = routine,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            routines.isEmpty() || summary.groups.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    SpotterEmptyState(
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        title = "Sin comparativa",
                        subtitle = headerText
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "summary") {
                        PerformanceSummaryHeader(
                            dates = comparisonDates,
                            summary = summary
                        )
                    }
                    items(summary.groups, key = { it.exerciseName }) { group ->
                        ExercisePerformanceCard(group)
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformanceSummaryHeader(
    dates: PerformanceViewModel.PerformanceDates?,
    summary: PerformanceSummary
) {
    val improvedColor = MaterialTheme.colorScheme.secondary
    val maintainedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val declinedColor = MaterialTheme.colorScheme.error
    val total = summary.improvedCount + summary.maintainedCount + summary.declinedCount

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = dates?.currentDate.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "vs",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = dates?.previousDate.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(SummaryBarShape),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (total > 0) {
                if (summary.improvedCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(summary.improvedCount.toFloat())
                            .fillMaxHeight()
                            .background(improvedColor)
                    )
                }
                if (summary.maintainedCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(summary.maintainedCount.toFloat())
                            .fillMaxHeight()
                            .background(maintainedColor.copy(alpha = 0.45f))
                    )
                }
                if (summary.declinedCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(summary.declinedCount.toFloat())
                            .fillMaxHeight()
                            .background(declinedColor)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SummaryStatColumn(
                label = "Mejoraron",
                count = summary.improvedCount,
                color = improvedColor,
                modifier = Modifier.weight(1f)
            )
            SummaryStatColumn(
                label = "Igual",
                count = summary.maintainedCount,
                color = maintainedColor,
                modifier = Modifier.weight(1f)
            )
            SummaryStatColumn(
                label = "Bajaron",
                count = summary.declinedCount,
                color = declinedColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryStatColumn(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = count.toString(),
            color = color,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}

@Composable
private fun ExercisePerformanceCard(group: PerformanceExerciseGroup) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ExerciseCardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = group.exerciseName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (group.improvedCount > 0) {
                    "${group.improvedCount}/${group.totalSets} mejoraron"
                } else {
                    "${group.totalSets} series"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        group.sets.forEach { row ->
            PerformanceSetRowItem(row)
        }
    }
}

@Composable
private fun PerformanceSetRowItem(row: PerformanceSetRow) {
    val trendColor = trendColorFor(row.status)
    val previousColor = MaterialTheme.colorScheme.onSurfaceVariant
    val currentColor = MaterialTheme.colorScheme.onSurface
    val progression = buildAnnotatedString {
        if (row.previousText != null) {
            withStyle(SpanStyle(color = previousColor, fontSize = 13.sp)) {
                append("${row.previousText}  →  ")
            }
        }
        withStyle(
            SpanStyle(
                color = currentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        ) {
            append(row.currentText)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = row.setOrder.toString(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = progression,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(TrendPillShape)
                .background(trendColor.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = row.trendLabel,
                color = trendColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun trendColorFor(status: String): Color = when (status) {
    "MEJORA" -> MaterialTheme.colorScheme.secondary
    "MANTIENE" -> MaterialTheme.colorScheme.onSurfaceVariant
    "EMPEORA" -> MaterialTheme.colorScheme.error
    "NUEVO" -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
