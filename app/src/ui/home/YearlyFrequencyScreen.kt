package com.josegarcia.appgym.ui.home

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import java.text.SimpleDateFormat
import java.util.*

private const val PREFS_NAME = "app_prefs"
private const val KEY_VIEW_MODE = "freq_view_mode"
private const val KEY_HIDE_EMPTY = "freq_hide_empty"
private const val KEY_HIGHLIGHT_TODAY = "freq_highlight_today"
private val DayInitials = listOf("L", "M", "X", "J", "V", "S", "D")

enum class FrequencyViewMode(val label: String, val description: String) {
    ANNUAL("Anual", "Los 12 meses del año en una vista compacta"),
    QUARTERLY("Trimestral", "Paquetes de 3 meses con puntos más grandes"),
    MONTHLY("Mensual", "Calendarios grandes con días de la semana")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearlyFrequencyScreen(
    onBack: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    var viewMode by remember {
        val saved = prefs.getString(KEY_VIEW_MODE, FrequencyViewMode.ANNUAL.name)
        val parsed = runCatching { FrequencyViewMode.valueOf(saved ?: "") }
            .getOrDefault(FrequencyViewMode.ANNUAL)
        mutableStateOf(parsed)
    }
    var hideEmpty by remember {
        mutableStateOf(prefs.getBoolean(KEY_HIDE_EMPTY, false))
    }
    var highlightToday by remember {
        mutableStateOf(prefs.getBoolean(KEY_HIGHLIGHT_TODAY, true))
    }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val years by viewModel.getYearlyFrequency().observeAsState(emptyList())
    val isDark = LocalIsDarkTheme.current
    val restColor = if (isDark) Color(0xFF262626) else Color(0xFFE5E7EB)
    val activeColor = MaterialTheme.colorScheme.primary
    val todayHighlightColor = if (isDark) Color(0xFFFFD700) else Color(0xFFD97706)

    val (todayStart, todayEnd) = remember {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        start to (cal.timeInMillis - 1L)
    }

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val onCellTap: (HomeViewModel.YearDayCell) -> Unit = remember(context, dateFormat, todayStart, todayEnd) {
        { cell ->
            val dateText = dateFormat.format(Date(cell.dateMillis))
            val todayTag = if (cell.dateMillis in todayStart..todayEnd) " (Hoy)" else ""
            val detail = when {
                !cell.active -> "Descanso"
                cell.routineNames.isNotEmpty() -> cell.routineNames
                else -> "Entrenamiento"
            }
            Toast.makeText(
                context,
                "$dateText$todayTag · $detail",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.loadYearlyFrequency()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Barra superior
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Frecuencia",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showSettingsSheet = true }) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Personalizar vista",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Contenido principal
        if (years.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aún no tienes entrenamientos registrados",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                items(
                    items = years,
                    key = { it.year }
                ) { yearData ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        YearHeader(yearData = yearData)
                        Spacer(Modifier.height(10.dp))

                        when (viewMode) {
                            FrequencyViewMode.ANNUAL -> {
                                AnnualHeatmapGrid(
                                    monthStartColumns = yearData.monthStartColumns,
                                    weeks = yearData.weeks,
                                    restColor = restColor,
                                    activeColor = activeColor,
                                    highlightToday = highlightToday,
                                    todayHighlightColor = todayHighlightColor,
                                    todayStart = todayStart,
                                    todayEnd = todayEnd,
                                    onCellTap = onCellTap
                                )
                            }

                            FrequencyViewMode.QUARTERLY -> {
                                val visibleQuarters = remember(yearData.quarters, hideEmpty) {
                                    val base = if (hideEmpty) yearData.quarters.filter { it.activeDaysCount > 0 }
                                    else yearData.quarters
                                    base.asReversed()
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    visibleQuarters.forEach { quarter ->
                                        QuarterCard(
                                            quarter = quarter,
                                            restColor = restColor,
                                            activeColor = activeColor,
                                            highlightToday = highlightToday,
                                            todayHighlightColor = todayHighlightColor,
                                            todayStart = todayStart,
                                            todayEnd = todayEnd,
                                            onCellTap = onCellTap
                                        )
                                    }
                                }
                            }

                            FrequencyViewMode.MONTHLY -> {
                                val visibleMonths = remember(yearData.months, hideEmpty) {
                                    val base = if (hideEmpty) yearData.months.filter { it.activeDaysCount > 0 }
                                    else yearData.months
                                    base.asReversed()
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    visibleMonths.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            pair.forEach { month ->
                                                MonthCard(
                                                    month = month,
                                                    restColor = restColor,
                                                    activeColor = activeColor,
                                                    highlightToday = highlightToday,
                                                    todayHighlightColor = todayHighlightColor,
                                                    todayStart = todayStart,
                                                    todayEnd = todayEnd,
                                                    onCellTap = onCellTap,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Leyenda fija compacta al pie
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDotItem(color = activeColor, label = "Entrenamiento")
                    LegendDotItem(color = restColor, label = "Descanso")
                    if (highlightToday) {
                        LegendRingItem(color = todayHighlightColor, label = "Hoy")
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Personalizar vista",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(14.dp))

                FrequencyViewMode.entries.forEach { mode ->
                    val selected = viewMode == mode
                    Surface(
                        onClick = {
                            viewMode = mode
                            prefs.edit().putString(KEY_VIEW_MODE, mode.name).apply()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (selected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = mode.description,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                Spacer(Modifier.height(10.dp))

                SettingSwitchRow(
                    title = "Ocultar meses vacíos",
                    subtitle = "Aplica en vista trimestral y mensual",
                    checked = hideEmpty,
                    onCheckedChange = { checked ->
                        hideEmpty = checked
                        prefs.edit().putBoolean(KEY_HIDE_EMPTY, checked).apply()
                    }
                )
                Spacer(Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "Resaltar día de hoy",
                    subtitle = "Muestra un aro dorado en la fecha actual",
                    checked = highlightToday,
                    onCheckedChange = { checked ->
                        highlightToday = checked
                        prefs.edit().putBoolean(KEY_HIGHLIGHT_TODAY, checked).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun YearHeader(yearData: HomeViewModel.YearlyHeatmap) {
    val avgFormatted = remember(yearData.weeklyAverage) {
        String.format(Locale.getDefault(), "%.1f", yearData.weeklyAverage)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = yearData.year.toString(),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "${yearData.totalActiveDays} días · $avgFormatted/sem",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 3.dp)
        )
    }
}

@Composable
private fun AnnualHeatmapGrid(
    monthStartColumns: List<Pair<Int, String>>,
    weeks: List<List<HomeViewModel.YearDayCell?>>,
    restColor: Color,
    activeColor: Color,
    highlightToday: Boolean,
    todayHighlightColor: Color,
    todayStart: Long,
    todayEnd: Long,
    onCellTap: (HomeViewModel.YearDayCell) -> Unit
) {
    val totalCols = weeks.size.coerceAtLeast(1)

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stepDp = maxWidth / totalCols
        val gridHeightDp = stepDp * 7

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
            ) {
                monthStartColumns.forEach { (col, label) ->
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.offset(x = stepDp * col)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeightDp)
                    .pointerInput(weeks, onCellTap) {
                        detectTapGestures { offset ->
                            val stepPx = size.width.toFloat() / totalCols
                            val col = (offset.x / stepPx).toInt()
                            val row = (offset.y / stepPx).toInt()
                            if (col !in weeks.indices || row !in 0 until 7) {
                                return@detectTapGestures
                            }
                            val cell = weeks[col].getOrNull(row) ?: return@detectTapGestures
                            onCellTap(cell)
                        }
                    }
            ) {
                val stepPx = size.width / totalCols
                val radius = stepPx * 0.36f
                val strokePx = (stepPx * 0.16f).coerceAtLeast(1.2.dp.toPx())

                weeks.forEachIndexed { colIndex, column ->
                    val cx = colIndex * stepPx + stepPx / 2f
                    column.forEachIndexed { rowIndex, cell ->
                        if (cell != null) {
                            val cy = rowIndex * stepPx + stepPx / 2f
                            val center = Offset(cx, cy)
                            drawCircle(
                                color = if (cell.active) activeColor else restColor,
                                radius = radius,
                                center = center
                            )
                            if (highlightToday && cell.dateMillis in todayStart..todayEnd) {
                                drawCircle(
                                    color = todayHighlightColor,
                                    radius = radius + strokePx * 0.5f,
                                    center = center,
                                    style = Stroke(width = strokePx)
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
private fun QuarterCard(
    quarter: HomeViewModel.QuarterHeatmapData,
    restColor: Color,
    activeColor: Color,
    highlightToday: Boolean,
    todayHighlightColor: Color,
    todayStart: Long,
    todayEnd: Long,
    onCellTap: (HomeViewModel.YearDayCell) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = quarter.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${quarter.activeDaysCount} días",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))

            val totalCols = quarter.weeks.size.coerceAtLeast(1)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stepDp = maxWidth / totalCols
                val gridHeightDp = stepDp * 7

                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                    ) {
                        quarter.monthStartColumns.forEach { (col, label) ->
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.offset(x = stepDp * col)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(gridHeightDp)
                            .pointerInput(quarter, onCellTap) {
                                detectTapGestures { offset ->
                                    val stepPx = size.width.toFloat() / totalCols
                                    val col = (offset.x / stepPx).toInt()
                                    val row = (offset.y / stepPx).toInt()
                                    if (col !in quarter.weeks.indices || row !in 0 until 7) {
                                        return@detectTapGestures
                                    }
                                    val cell = quarter.weeks[col].getOrNull(row)
                                        ?: return@detectTapGestures
                                    onCellTap(cell)
                                }
                            }
                    ) {
                        val stepPx = size.width / totalCols
                        val radius = stepPx * 0.36f
                        val strokePx = 1.8.dp.toPx()

                        quarter.weeks.forEachIndexed { colIndex, column ->
                            val cx = colIndex * stepPx + stepPx / 2f
                            column.forEachIndexed { rowIndex, cell ->
                                if (cell != null) {
                                    val cy = rowIndex * stepPx + stepPx / 2f
                                    val center = Offset(cx, cy)
                                    drawCircle(
                                        color = if (cell.active) activeColor else restColor,
                                        radius = radius,
                                        center = center
                                    )
                                    if (highlightToday && cell.dateMillis in todayStart..todayEnd) {
                                        drawCircle(
                                            color = todayHighlightColor,
                                            radius = radius + strokePx * 0.45f,
                                            center = center,
                                            style = Stroke(width = strokePx)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCard(
    month: HomeViewModel.MonthCalendarData,
    restColor: Color,
    activeColor: Color,
    highlightToday: Boolean,
    todayHighlightColor: Color,
    todayStart: Long,
    todayEnd: Long,
    onCellTap: (HomeViewModel.YearDayCell) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = month.monthName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${month.activeDaysCount}d",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                DayInitials.forEach { initial ->
                    Text(
                        text = initial,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            val rows = month.weeks.size.coerceAtLeast(1)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stepDp = maxWidth / 7
                val gridHeightDp = stepDp * rows

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gridHeightDp)
                        .pointerInput(month, onCellTap) {
                            detectTapGestures { offset ->
                                val stepPx = size.width.toFloat() / 7f
                                val col = (offset.x / stepPx).toInt()
                                val row = (offset.y / stepPx).toInt()
                                if (row !in month.weeks.indices || col !in 0 until 7) {
                                    return@detectTapGestures
                                }
                                val cell = month.weeks[row].getOrNull(col)
                                    ?: return@detectTapGestures
                                onCellTap(cell)
                            }
                        }
                ) {
                    val stepPx = size.width / 7f
                    val radius = stepPx * 0.34f
                    val strokePx = 1.8.dp.toPx()

                    month.weeks.forEachIndexed { rowIndex, weekRow ->
                        val cy = rowIndex * stepPx + stepPx / 2f
                        weekRow.forEachIndexed { colIndex, cell ->
                            if (cell != null) {
                                val cx = colIndex * stepPx + stepPx / 2f
                                val center = Offset(cx, cy)
                                drawCircle(
                                    color = if (cell.active) activeColor else restColor,
                                    radius = radius,
                                    center = center
                                )
                                if (highlightToday && cell.dateMillis in todayStart..todayEnd) {
                                    drawCircle(
                                        color = todayHighlightColor,
                                        radius = radius + strokePx * 0.45f,
                                        center = center,
                                        style = Stroke(width = strokePx)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color = color, shape = CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendRingItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .border(width = 1.8.dp, color = color, shape = CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
