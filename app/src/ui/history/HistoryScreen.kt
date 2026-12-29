package com.josegarcia.appgym.ui.history

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.R
import com.josegarcia.appgym.data.tables.*
import com.josegarcia.appgym.ui.home.HomeViewModel
import com.josegarcia.appgym.ui.shared.SpotterConfirmDialog
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.util.RoutineColor

private fun historyTextStyle(
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = Color.Unspecified
): TextStyle = TextStyle(
    color = color,
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontWeight = fontWeight,
    letterSpacing = 0.sp
)

private val SessionCardShape = RoundedCornerShape(16.dp)
private val SheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private val MetricPillShape = RoundedCornerShape(14.dp)
private val ExerciseGroupShape = RoundedCornerShape(16.dp)
private val ActionButtonShape = RoundedCornerShape(16.dp)
private val DayTextStyle = TextStyle(
    color = Color.Black,
    fontSize = 20.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.sp
)
private val MonthTextStyle = TextStyle(
    color = Color.Black,
    fontSize = 12.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.sp
)
private val RoutineTitleTextStyle = TextStyle(
    fontSize = 18.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.sp
)
private val FullDateTextStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 18.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.sp
)

@Composable
fun HistoryScreen(
    onEditSession: (routineId: Long, routineName: String, sessionId: Long) -> Unit = { _, _, _ -> },
    viewModel: HomeViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiItemsState by viewModel.getHistoryUiItems().observeAsState()
    val sessionDetailState by viewModel.getSessionDetailState().observeAsState(HomeViewModel.SessionDetailState())
    val activeRoutines by viewModel.getActiveRoutines().observeAsState(emptyList())

    var filterWeek by rememberSaveable { mutableStateOf(false) }
    var detailItem by remember { mutableStateOf<HomeViewModel.HistorySessionUi?>(null) }
    var sessionToDelete by remember { mutableStateOf<WorkoutSession?>(null) }

    val loaded = uiItemsState != null
    val allItems = uiItemsState ?: emptyList()
    val filteredItems = remember(allItems, filterWeek) {
        if (filterWeek) allItems.filter { it.isCurrentWeek } else allItems
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp, start = 8.dp, end = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.history_title),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = historyTextStyle(
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HistoryFilterChip(
                    text = stringResource(R.string.filter_all),
                    selected = !filterWeek,
                    onClick = { filterWeek = false }
                )
                Spacer(Modifier.width(8.dp))
                HistoryFilterChip(
                    text = stringResource(R.string.filter_week),
                    selected = filterWeek,
                    onClick = { filterWeek = true }
                )
            }
            Spacer(Modifier.height(16.dp))

            if (!loaded) {
                // Legacy screen showed an empty list until the initial load completed.
            } else if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No hay entrenamientos registrados aún.",
                        textAlign = TextAlign.Center,
                        style = historyTextStyle(
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 80.dp
                    )
                ) {
                    items(
                        items = filteredItems,
                        key = { it.session.id },
                        contentType = { "session" }
                    ) { item ->
                        SessionCard(
                            item = item,
                            onClick = {
                                viewModel.loadSessionSets(item.session.id)
                                detailItem = item
                            }
                        )
                    }
                }
            }
        }
    }

    val detail = detailItem
    if (detail != null) {
        SessionDetailBottomSheet(
            item = detail,
            detailState = sessionDetailState,
            activeRoutines = activeRoutines,
            onDismiss = {
                detailItem = null
                viewModel.clearSessionDetail()
            },
            onDelete = {
                detailItem = null
                viewModel.clearSessionDetail()
                sessionToDelete = detail.session
            },
            onEdit = {
                val routineId = activeRoutines
                    .firstOrNull { it.name == detail.session.routineName }
                    ?.id
                    ?.toLong() ?: -1L
                detailItem = null
                viewModel.clearSessionDetail()
                onEditSession(routineId, detail.session.routineName ?: "", detail.session.id)
            }
        )
    }

    val pendingDelete = sessionToDelete
    if (pendingDelete != null) {
        SpotterConfirmDialog(
            title = "Eliminar sesión",
            message = "¿Seguro que deseas eliminar esta sesión de ${pendingDelete.routineName.orEmpty()}?",
            confirmText = "Eliminar",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteSession(pendingDelete)
                sessionToDelete = null
                Toast.makeText(context, "Sesión eliminada", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { sessionToDelete = null }
        )
    }
}

@Composable
private fun HistoryFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .selectable(selected = selected, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = historyTextStyle(
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        )
    }
}

@Composable
private fun SessionCard(
    item: HomeViewModel.HistorySessionUi,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val dateCircleBackground = if (isDark) Color.White else Color(0xFF0F172A)
    val dateTextColor = if (isDark) Color.Black else Color.White
    val dateCircleBorder = if (isDark) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SessionCardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(dateCircleBackground)
                .border(1.dp, dateCircleBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = item.day, style = DayTextStyle.copy(color = dateTextColor))
                Text(text = item.month, style = MonthTextStyle.copy(color = dateTextColor))
            }
        }

        Spacer(Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.session.routineName.orEmpty(),
                color = MaterialTheme.colorScheme.onSurface,
                style = RoutineTitleTextStyle
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.fullDate,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = FullDateTextStyle
            )
        }

        Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = "Ver detalle",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionDetailBottomSheet(
    item: HomeViewModel.HistorySessionUi,
    detailState: HomeViewModel.SessionDetailState,
    activeRoutines: List<Routine>,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val colorKey = activeRoutines
        .firstOrNull { it.name == item.session.routineName }
        ?.colorKey
    val routineAccent = if (colorKey != null) {
        RoutineColor.resolveComposeColor(colorKey, isDark)
    } else {
        MaterialTheme.colorScheme.primary
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = SheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(routineAccent)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.session.routineName.orEmpty(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.fullDate,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Eliminar sesión",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            val isLoading = detailState.sessionId != item.session.id || detailState.isLoading
            val summary = remember(detailState.sets) {
                buildSessionDetailSummary(detailState.sets)
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = routineAccent)
                }
            } else if (summary.groups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_details),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricPill(
                        label = "Ejercicios",
                        value = summary.exerciseCount,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        label = "Series",
                        value = summary.totalSets,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(summary.groups) { group ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ExerciseGroupShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${group.sets.size} ${if (group.sets.size == 1) "serie" else "series"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            group.sets.forEach { set ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(routineAccent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${set.order}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = routineAccent
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = "${set.weightText} ${set.unitLabel}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = "× ${set.reps} reps",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = ActionButtonShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Editar")
                }
                Button(
                    onClick = onDismiss,
                    shape = ActionButtonShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(text = stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MetricPillShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
