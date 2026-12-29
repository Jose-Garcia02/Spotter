package com.josegarcia.appgym.ui.stats

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.data.tables.BodyWeightLog
import com.josegarcia.appgym.ui.shared.ChartPoint
import com.josegarcia.appgym.ui.shared.SpotterConfirmDialog
import com.josegarcia.appgym.ui.shared.SpotterEmptyState
import com.josegarcia.appgym.ui.shared.SpotterLineChart
import com.josegarcia.appgym.ui.shared.SpotterTopBar
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.util.RoutineColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

private val ChartCardShape = RoundedCornerShape(16.dp)
private val LogCardShape = RoundedCornerShape(16.dp)
private val FabShape = RoundedCornerShape(16.dp)

@Composable
fun BodyWeightScreen(
    onBack: () -> Unit,
    viewModel: BodyWeightViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val logs by viewModel.getAllLogs().observeAsState(emptyList())
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingLog by remember { mutableStateOf<BodyWeightLog?>(null) }

    val isDark = LocalIsDarkTheme.current
    val chartColor = RoutineColor.resolveComposeColor(RoutineColor.VIVID_BLUE, isDark)
    val deleteColor = RoutineColor.resolveComposeColor(RoutineColor.VIVID_RED, isDark)
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    // Logs are DESC from DAO; chart must be chronological (ASC)
    val ascLogs = remember(logs) { logs.reversed() }
    val chartPoints = remember(ascLogs) {
        val labelFormat = SimpleDateFormat("dd/MM", Locale.getDefault())
        ascLogs.map { log ->
            val rounded = round(log.weight.toDouble() * 10.0) / 10.0
            ChartPoint(
                label = labelFormat.format(Date(log.timestamp)),
                value = log.weight,
                detail = "${formatStatsWeight(rounded)} kg"
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SpotterTopBar(
                title = "Peso corporal",
                onBack = onBack
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(ChartCardShape)
                    .background(cardColor)
                    .padding(16.dp)
            ) {
                SpotterLineChart(
                    points = chartPoints,
                    lineColor = chartColor,
                    height = 200.dp,
                    valueSuffix = "kg",
                    emptyText = "Registra tu primer pesaje",
                    showPointDots = logs.size <= 16
                )
            }

            if (logs.isEmpty()) {
                SpotterEmptyState(
                    icon = Icons.Default.MonitorWeight,
                    title = "Sin pesajes registrados",
                    subtitle = "Toca \"Nuevo pesaje\" para comenzar tu seguimiento.",
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding()
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(logs, key = { it.id }) { log ->
                        BodyWeightLogItem(
                            log = log,
                            cardColor = cardColor,
                            deleteColor = deleteColor,
                            onDeleteClick = { deletingLog = log }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp),
            shape = FabShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 2.dp,
                pressedElevation = 4.dp
            ),
            icon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            text = {
                Text(
                    text = "Nuevo pesaje",
                    fontWeight = FontWeight.SemiBold
                )
            }
        )
    }

    if (showAddDialog) {
        AddWeightDialog(
            onConfirm = { value ->
                viewModel.insert(BodyWeightLog(System.currentTimeMillis(), value, null))
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    deletingLog?.let { log ->
        SpotterConfirmDialog(
            title = "Eliminar registro",
            message = "¿Estás seguro de que deseas eliminar este registro de peso?",
            confirmText = "Eliminar",
            isDestructive = true,
            onConfirm = {
                viewModel.delete(log)
                deletingLog = null
            },
            onDismiss = { deletingLog = null }
        )
    }
}

@Composable
private fun BodyWeightLogItem(
    log: BodyWeightLog,
    cardColor: Color,
    deleteColor: Color,
    onDeleteClick: () -> Unit
) {
    val rounded = round(log.weight.toDouble() * 10.0) / 10.0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(LogCardShape)
            .background(color = cardColor)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatLogDate(log.timestamp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${formatStatsWeight(rounded)} kg",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onDeleteClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Eliminar registro",
                tint = deleteColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AddWeightDialog(
    onConfirm: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf("") }
    val parsedValue = text.trim().replace(',', '.').toFloatOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Nuevo registro",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Peso en kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedValue != null) {
                        onConfirm(parsedValue)
                    }
                },
                enabled = parsedValue != null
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

private fun formatLogDate(timestamp: Long): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(timestamp))
}
