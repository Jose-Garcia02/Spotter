package com.josegarcia.appgym.ui.shared

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.util.Locale
import kotlin.math.abs

data class ChartPoint(
    val label: String,
    val value: Float,
    val detail: String? = null
)

@Composable
fun SpotterLineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 200.dp,
    valueSuffix: String = "",
    emptyText: String = "Sin datos suficientes",
    showPointDots: Boolean = true
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var selectedIndex by remember(points) { mutableStateOf<Int?>(points.lastIndex) }
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(points) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
        )
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val minVal = remember(points) { points.minOf { it.value } }
    val maxVal = remember(points) { points.maxOf { it.value } }
    val range = remember(minVal, maxVal) {
        val diff = maxVal - minVal
        if (diff < 0.001f) 1f else diff
    }

    Column(modifier = modifier.fillMaxWidth()) {
        val selected = selectedIndex?.let { points.getOrNull(it) }
        if (selected != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selected.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .background(surfaceColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    val formatted = selected.detail ?: formatChartValue(selected.value, valueSuffix)
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = lineColor
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(points) {
                    detectTapGestures { tapOffset ->
                        selectedIndex = closestPointIndex(tapOffset.x, size.width.toFloat(), points.size)
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        selectedIndex = closestPointIndex(change.position.x, size.width.toFloat(), points.size)
                    }
                }
        ) {
            val padX = 24f
            val padTop = 20f
            val padBottom = 20f
            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
            val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            // Horizontal guide lines
            for (i in 0..3) {
                val y = padTop + usableH * (i / 3f)
                drawLine(
                    color = gridColor.copy(alpha = 0.5f),
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.5f
                )
            }

            val coords = points.mapIndexed { i, p ->
                val x = if (points.size == 1) size.width / 2f else padX + (i.toFloat() / (points.size - 1)) * usableW
                val normY = if (maxVal - minVal < 0.001f) 0.5f else (p.value - minVal) / range
                val y = padTop + usableH * (1f - normY)
                Offset(x, y)
            }

            val revealRight = padX + usableW * animProgress.value + 14f
            clipRect(right = revealRight) {
                val selectedPoint = selectedIndex?.let { coords.getOrNull(it) }
                if (selectedPoint != null) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.3f),
                        start = Offset(selectedPoint.x, padTop),
                        end = Offset(selectedPoint.x, size.height - padBottom),
                        strokeWidth = 2f
                    )
                }

                if (coords.size >= 2) {
                    val strokePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            lineTo(coords[i].x, coords[i].y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(strokePath)
                        lineTo(coords.last().x, size.height - padBottom)
                        lineTo(coords.first().x, size.height - padBottom)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                            startY = padTop,
                            endY = size.height - padBottom
                        )
                    )
                    drawPath(
                        path = strokePath,
                        color = lineColor,
                        style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                val renderAllDots = (showPointDots && points.size <= 16) || points.size == 1
                if (renderAllDots) {
                    coords.forEachIndexed { i, pt ->
                        if (i != selectedIndex) {
                            drawCircle(
                                color = lineColor,
                                radius = 6f,
                                center = pt
                            )
                        }
                    }
                }
                if (selectedPoint != null) {
                    drawCircle(
                        color = lineColor,
                        radius = 11f,
                        center = selectedPoint
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 5f,
                        center = selectedPoint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
            if (points.size > 2) {
                Text(
                    text = points[points.size / 2].label,
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant
                )
            }
            if (points.size > 1) {
                Text(
                    text = points.last().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant
                )
            }
        }
    }
}

private fun closestPointIndex(x: Float, width: Float, count: Int): Int {
    if (count <= 1) return 0
    val padX = 24f
    val usableW = (width - padX * 2).coerceAtLeast(1f)
    val stepX = usableW / (count - 1)
    var closestIdx = 0
    var bestDist = Float.MAX_VALUE
    for (i in 0 until count) {
        val px = padX + i * stepX
        val d = abs(x - px)
        if (d < bestDist) {
            bestDist = d
            closestIdx = i
        }
    }
    return closestIdx
}

private fun formatChartValue(value: Float, suffix: String): String {
    val num = if (value % 1f == 0f) {
        String.format(Locale.getDefault(), "%.0f", value)
    } else {
        String.format(Locale.getDefault(), "%.1f", value)
    }
    return if (suffix.isBlank()) num else "$num $suffix"
}
