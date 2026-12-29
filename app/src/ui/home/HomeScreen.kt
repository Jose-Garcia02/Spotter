package com.josegarcia.appgym.ui.home

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.data.models.RoutineVolumeEntry
import com.josegarcia.appgym.data.tables.BodyWeightLog
import com.josegarcia.appgym.ui.shared.SpotterCard
import com.josegarcia.appgym.ui.theme.LocalIsDarkTheme
import com.josegarcia.appgym.ui.theme.SpotterColors
import java.text.*
import java.util.*
import kotlin.math.*

private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L
private const val RECENT_WEIGHT_THRESHOLD_MS = 7 * MILLIS_PER_DAY

// Original MPAndroidChart slice colors in HomeFragment.updateDonutChart()
private val VolumePalette = listOf(
    SpotterColors.VividBlue,
    SpotterColors.VividRed,
    SpotterColors.VividGreen,
    SpotterColors.VividYellow,
    SpotterColors.VividPurple
)

private fun spotterTextStyle(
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

@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenWeight: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenMySplits: () -> Unit,
    onOpenRoutine: (routineId: Long, routineName: String) -> Unit,
    onOpenFrequency: () -> Unit = {},
    viewModel: HomeViewModel = viewModel()
) {
    val lastWeight by viewModel.getLastWeight().observeAsState()
    val weeklyVolume by viewModel.getWeeklyVolume().observeAsState(emptyList())
    val heatmapData by viewModel.getHeatmapData().observeAsState()
    val isHomeReady by viewModel.isHomeReady().observeAsState(false)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Title Header
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Dashboard",
                modifier = Modifier.weight(1f),
                style = spotterTextStyle(
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
        }
        Spacer(Modifier.height(16.dp))

        Crossfade(
            targetState = isHomeReady,
            animationSpec = tween(durationMillis = 220),
            label = "homeReadyFade"
        ) { ready ->
            if (!ready) {
                HomeLoadingSkeleton()
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. Volume Donut Chart Container
                    VolumeSummaryCard(data = weeklyVolume)

                    // 2. Weight Tracker Summary
                    WeightTrackerCard(lastWeight = lastWeight, onClick = onOpenWeight)

                    // 3. Heatmap Container
                    HeatmapCard(data = heatmapData, onClick = onOpenFrequency)
                }
            }
        }
    }
}

@Composable
private fun HomeLoadingSkeleton() {
    val cardColor = MaterialTheme.colorScheme.surfaceContainer
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(258.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(cardColor)
        )
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(cardColor)
        )
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(cardColor)
        )
        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun VolumeSummaryCard(data: List<RoutineVolumeEntry>) {
    val positiveEntries = remember(data) { data.filter { it.volume > 0f } }
    val total = remember(positiveEntries) { positiveEntries.sumOf { it.volume.toDouble() } }

    SpotterCard(modifier = Modifier.padding(bottom = 16.dp)) {
        Text(
            text = "Volumen Semanal",
            style = spotterTextStyle(
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Spacer(Modifier.height(8.dp))

        if (positiveEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sin datos esta semana",
                    style = spotterTextStyle(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    DonutChart(entries = positiveEntries, total = total)
                }
                VolumeLegend(entries = positiveEntries)
            }
        }
    }
}

@Composable
private fun DonutChart(entries: List<RoutineVolumeEntry>, total: Double) {
    val textMeasurer = rememberTextMeasurer()
    val centerColor = MaterialTheme.colorScheme.onSurface
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(entries, total) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    val progress = animProgress.value
    val labelAlpha = ((progress - 0.65f) / 0.35f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (total <= 0.0 || progress <= 0f) return@Canvas

            val outerRadius = (min(size.width, size.height) / 2f - 16.dp.toPx())
                .coerceAtLeast(1f)
            val holeRatio = 0.58f // chart.setHoleRadius(58f)
            val strokeWidth = outerRadius * (1f - holeRatio)
            val ringRadius = outerRadius - strokeWidth / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            var startAngle = -90f

            entries.forEachIndexed { index, entry ->
                val fullSweep = ((entry.volume / total) * 360.0).toFloat()
                val sweep = fullSweep * progress
                if (sweep > 0f) {
                    drawArc(
                        color = VolumePalette[index % VolumePalette.size],
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    if (labelAlpha > 0.01f && fullSweep >= 18f) {
                        val midAngle = Math.toRadians((startAngle + sweep / 2f).toDouble())
                        val labelX = center.x + (cos(midAngle) * ringRadius).toFloat()
                        val labelY = center.y + (sin(midAngle) * ringRadius).toFloat()
                        val textColor = Color.White.copy(alpha = labelAlpha)

                        val valueLayout = textMeasurer.measure(
                            text = AnnotatedString(formatVolume(entry.volume)),
                            style = spotterTextStyle(
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                color = textColor
                            )
                        )
                        val nameLayout = textMeasurer.measure(
                            text = AnnotatedString(entry.routineName ?: ""),
                            style = spotterTextStyle(
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                color = textColor
                            )
                        )
                        val totalHeight = valueLayout.size.height + nameLayout.size.height
                        drawText(
                            textLayoutResult = valueLayout,
                            topLeft = Offset(
                                labelX - valueLayout.size.width / 2f,
                                labelY - totalHeight / 2f
                            )
                        )
                        drawText(
                            textLayoutResult = nameLayout,
                            topLeft = Offset(
                                labelX - nameLayout.size.width / 2f,
                                labelY - totalHeight / 2f + valueLayout.size.height
                            )
                        )
                    }
                }
                startAngle += sweep
            }
        }

        Text(
            text = "${(total * progress).toInt()} Kg\nSemanal",
            textAlign = TextAlign.Center,
            style = spotterTextStyle(
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = centerColor
            )
        )
    }
}

@Composable
private fun VolumeLegend(entries: List<RoutineVolumeEntry>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        entries.forEachIndexed { index, entry ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(VolumePalette[index % VolumePalette.size])
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = entry.routineName ?: "",
                    style = spotterTextStyle(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

private fun formatVolume(value: Float): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(value.toLong())

@Composable
private fun WeightTrackerCard(
    lastWeight: BodyWeightLog?,
    onClick: () -> Unit
) {
    val now = System.currentTimeMillis()
    val diff = lastWeight?.let { now - it.timestamp } ?: 0L
    val isRecent = lastWeight != null && diff < RECENT_WEIGHT_THRESHOLD_MS
    val strokeColor = if (isRecent) SpotterColors.VividBlue else SpotterColors.VividYellow

    val weightText = if (lastWeight != null) {
        String.format(Locale.getDefault(), "%.1f kg", lastWeight.weight)
    } else {
        "Registrar Peso"
    }
    val subtitle = when {
        lastWeight == null -> "Toca para añadir"
        isRecent -> "Actualizado hace ${diff / MILLIS_PER_DAY} días"
        else -> "Hace tiempo que no te pesas"
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(2.dp, strokeColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Peso Corporal",
                style = spotterTextStyle(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = weightText,
                style = spotterTextStyle(
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = spotterTextStyle(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
private fun HeatmapCard(
    data: HomeViewModel.HeatmapResult?,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 80.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Text(
                text = "Frecuencia Semanal",
                style = spotterTextStyle(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Spacer(Modifier.height(14.dp))
            if (data != null) {
                HeatmapGrid(weeks = data.weeks)
            }
        }
    }
}

@Composable
private fun HeatmapGrid(weeks: List<HomeViewModel.WeekData>) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val heatmapEmptyColor = if (isDark) Color(0xFF262626) else Color(0xFFE2E8F0)
    val heatmapTodayColor = if (isDark) Color(0xFFFFD700) else Color(0xFFD97706)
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
    val scrollState = rememberScrollState()
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    LaunchedEffect(weeks.size) {
        if (weeks.isNotEmpty()) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    val cols = weeks.size.coerceAtLeast(1)
    val cellSizeDp = 17.dp

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val computedGapDp = if (cols > 1) (maxWidth - cellSizeDp * cols) / (cols - 1) else 6.dp
        val gapDp = computedGapDp.coerceAtLeast(4.dp)
        val stepDp = cellSizeDp + gapDp
        val gridWidthDp = if (computedGapDp >= 4.dp) maxWidth else cellSizeDp * cols + gapDp * (cols - 1)
        val gridHeightDp = cellSizeDp * 7 + gapDp * 6

        val canvas: @Composable () -> Unit = {
            Canvas(
                modifier = Modifier
                    .width(gridWidthDp)
                    .height(gridHeightDp)
            ) {
                val cellSizePx = cellSizeDp.toPx()
                val radius = cellSizePx / 2f
                val stepPx = stepDp.toPx()
                val strokePx = 2.dp.toPx()

                weeks.forEachIndexed { weekIndex, week ->
                    val cx = weekIndex * stepPx + radius
                    for (dayIndex in 0 until 7) {
                        val day = week.days.getOrNull(dayIndex) ?: continue
                        val cy = dayIndex * stepPx + radius
                        val center = Offset(cx, cy)
                        drawCircle(
                            color = if (day.active) primaryColor else heatmapEmptyColor,
                            radius = radius,
                            center = center
                        )
                        if (day.date in todayStart..todayEnd) {
                            drawCircle(
                                color = heatmapTodayColor,
                                radius = radius - strokePx / 2f,
                                center = center,
                                style = Stroke(width = strokePx)
                            )
                        }
                    }
                }
            }
        }

        if (computedGapDp >= 4.dp) {
            canvas()
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
            ) {
                canvas()
            }
        }
    }
}
