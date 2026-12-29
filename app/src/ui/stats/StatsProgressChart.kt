package com.josegarcia.appgym.ui.stats

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun StatsProgressChart(
    line: SeriesLine,
    showPointDots: Boolean = true,
    modifier: Modifier = Modifier
) {
    val points = line.points
    if (points.isEmpty()) return
    val renderAllDots = (showPointDots && points.size <= 16) || points.size == 1

    val minDate = remember(points) { points.minOf { it.date } }
    val maxDate = remember(points) { points.maxOf { it.date } }
    val minValue = remember(points) { points.minOf { it.estimated1RM.toFloat() } }
    val maxValue = remember(points) { points.maxOf { it.estimated1RM.toFloat() } }
    val flatRange = maxValue - minValue < 0.001f
    val yMin = if (flatRange) minValue - 1f else minValue
    val yMax = if (flatRange) maxValue + 1f else maxValue
    val yTicks = remember(yMin, yMax) {
        buildTicks(yMin, yMax, computeNiceStep(yMin, yMax))
    }
    val axisMin = yTicks.first()
    val axisMax = yTicks.last()
    val axisRange = (axisMax - axisMin).coerceAtLeast(0.001f)
    val yTickLabels = remember(yTicks) { yTicks.map { formatAxisValue(it) } }

    val density = LocalDensity.current
    val padLeft = with(density) { 36.dp.toPx() }
    val padRight = with(density) { 12.dp.toPx() }
    val padTop = with(density) { 10.dp.toPx() }
    val padBottom = with(density) { 22.dp.toPx() }

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val axisTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val axisTextArgb = axisTextColor.toArgb()
    val guideColor = axisTextColor.copy(alpha = 0.45f)
    val pointInnerColor = MaterialTheme.colorScheme.surface

    val yLabelPaint = remember(density, axisTextArgb) {
        Paint().apply {
            color = axisTextArgb
            textSize = with(density) { 10.sp.toPx() }
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
    }
    val xLabelPaint = remember(density, axisTextArgb) {
        Paint().apply {
            color = axisTextArgb
            textSize = with(density) { 10.sp.toPx() }
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
    }

    val xDateFormat = remember { SimpleDateFormat("dd/MM", Locale.getDefault()) }
    val fullDateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val xLabels = remember(minDate, maxDate, xDateFormat) {
        if (minDate == maxDate) {
            listOf(0.5f to xDateFormat.format(Date(minDate)))
        } else {
            val count = 5
            List(count) { index ->
                val fraction = index / (count - 1f)
                val timestamp = minDate + ((maxDate - minDate).toDouble() * fraction).toLong()
                fraction to xDateFormat.format(Date(timestamp))
            }
        }
    }

    var selection by remember(line) { mutableStateOf<SeriesPoint?>(null) }
    val defaultSelection = remember(points) { points.maxByOrNull { it.date } }
    val activePoint = selection ?: defaultSelection
    val activeDateText = remember(activePoint?.date, fullDateFormat) {
        activePoint?.let { fullDateFormat.format(Date(it.date)) }.orEmpty()
    }

    val lineFill = remember(line) {
        Brush.verticalGradient(
            colors = listOf(line.color.copy(alpha = 0.22f), Color.Transparent)
        )
    }
    val lineStroke = remember(density) {
        Stroke(
            width = with(density) { 2.dp.toPx() },
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    }

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(line) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 450,
                easing = FastOutSlowInEasing
            )
        )
    }

    Column(modifier = modifier) {
        activePoint?.let { current ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(line.color)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Serie ${line.order}",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = activeDateText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatStatsWeight(current.weight)} ${formatStatsUnit(current.unit)} × ${current.reps} reps",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "1RM est. ${formatEstimated1RM(current.estimated1RM)} ${formatStatsUnit(current.unit)}",
                        color = line.color,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(
                    line, minDate, maxDate, axisMin, axisRange,
                    padLeft, padRight, padTop, padBottom
                ) {
                    detectTapGestures { tap ->
                        val found = findNearestSelection(
                            touch = tap,
                            width = size.width.toFloat(),
                            height = size.height.toFloat(),
                            points = points,
                            minDate = minDate,
                            maxDate = maxDate,
                            axisMin = axisMin,
                            axisRange = axisRange,
                            padLeft = padLeft,
                            padRight = padRight,
                            padTop = padTop,
                            padBottom = padBottom
                        )
                        if (found != null) selection = found
                    }
                }
                .pointerInput(
                    line, minDate, maxDate, axisMin, axisRange,
                    padLeft, padRight, padTop, padBottom
                ) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            val found = findNearestSelection(
                                touch = start,
                                width = size.width.toFloat(),
                                height = size.height.toFloat(),
                                points = points,
                                minDate = minDate,
                                maxDate = maxDate,
                                axisMin = axisMin,
                                axisRange = axisRange,
                                padLeft = padLeft,
                                padRight = padRight,
                                padTop = padTop,
                                padBottom = padBottom
                            )
                            if (found != null) selection = found
                        },
                        onHorizontalDrag = { change, _ ->
                            val found = findNearestSelection(
                                touch = change.position,
                                width = size.width.toFloat(),
                                height = size.height.toFloat(),
                                points = points,
                                minDate = minDate,
                                maxDate = maxDate,
                                axisMin = axisMin,
                                axisRange = axisRange,
                                padLeft = padLeft,
                                padRight = padRight,
                                padTop = padTop,
                                padBottom = padBottom
                            )
                            if (found != null) selection = found
                        }
                    )
                }
        ) {
            val plotWidth = (size.width - padLeft - padRight).coerceAtLeast(1f)
            val plotHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val plotBottom = padTop + plotHeight
            val plotRight = padLeft + plotWidth
            val nativeCanvas = drawContext.canvas.nativeCanvas

            yTicks.forEachIndexed { index, tick ->
                val y = pointY(tick, axisMin, axisRange, padTop, plotHeight)
                drawLine(
                    color = gridColor,
                    start = Offset(padLeft, y),
                    end = Offset(plotRight, y),
                    strokeWidth = 1f
                )
                nativeCanvas.drawText(
                    yTickLabels[index],
                    padLeft - 6.dp.toPx(),
                    y + 3.dp.toPx(),
                    yLabelPaint
                )
            }

            drawLine(
                color = gridColor,
                start = Offset(padLeft, padTop),
                end = Offset(padLeft, plotBottom),
                strokeWidth = 1f
            )
            drawLine(
                color = gridColor,
                start = Offset(padLeft, plotBottom),
                end = Offset(plotRight, plotBottom),
                strokeWidth = 1f
            )

            xLabels.forEach { (fraction, label) ->
                val half = xLabelPaint.measureText(label) / 2f
                val minX = half + 2.dp.toPx()
                val maxX = (size.width - half - 2.dp.toPx()).coerceAtLeast(minX)
                val x = (padLeft + plotWidth * fraction).coerceIn(minX, maxX)
                nativeCanvas.drawText(
                    label,
                    x,
                    plotBottom + 14.dp.toPx(),
                    xLabelPaint
                )
            }

            val revealRight = padLeft + plotWidth * animProgress.value + 6.dp.toPx()
            clipRect(right = revealRight) {
                val linePath = buildLinePath(
                    points = points,
                    minDate = minDate,
                    maxDate = maxDate,
                    axisMin = axisMin,
                    axisRange = axisRange,
                    padLeft = padLeft,
                    padTop = padTop,
                    plotWidth = plotWidth,
                    plotHeight = plotHeight
                )
                if (points.size >= 2) {
                    val firstX = pointX(points.first().date, minDate, maxDate, padLeft, plotWidth)
                    val lastX = pointX(points.last().date, minDate, maxDate, padLeft, plotWidth)
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(lastX, plotBottom)
                        lineTo(firstX, plotBottom)
                        close()
                    }
                    drawPath(path = fillPath, brush = lineFill)
                    drawPath(
                        path = linePath,
                        color = line.color,
                        style = lineStroke
                    )
                }
                if (renderAllDots) {
                    points.forEach { point ->
                        val x = pointX(point.date, minDate, maxDate, padLeft, plotWidth)
                        val y = pointY(
                            point.estimated1RM.toFloat(),
                            axisMin,
                            axisRange,
                            padTop,
                            plotHeight
                        )
                        drawCircle(
                            color = line.color,
                            radius = 4.dp.toPx(),
                            center = Offset(x, y)
                        )
                        drawCircle(
                            color = pointInnerColor,
                            radius = 2.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
            }

            activePoint?.let { current ->
                val x = pointX(current.date, minDate, maxDate, padLeft, plotWidth)
                val y = pointY(
                    current.estimated1RM.toFloat(),
                    axisMin,
                    axisRange,
                    padTop,
                    plotHeight
                )
                drawLine(
                    color = guideColor,
                    start = Offset(x, padTop),
                    end = Offset(x, plotBottom),
                    strokeWidth = 1.dp.toPx()
                )
                drawCircle(
                    color = line.color.copy(alpha = 0.22f),
                    radius = 9.dp.toPx(),
                    center = Offset(x, y)
                )
                drawCircle(
                    color = line.color,
                    radius = 5.dp.toPx(),
                    center = Offset(x, y)
                )
                drawCircle(
                    color = pointInnerColor,
                    radius = 2.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
    }
}

private fun pointX(
    date: Long,
    minDate: Long,
    maxDate: Long,
    padLeft: Float,
    plotWidth: Float
): Float {
    val span = maxDate - minDate
    return if (span <= 0L) {
        padLeft + plotWidth / 2f
    } else {
        padLeft + ((date - minDate).toFloat() / span.toFloat()) * plotWidth
    }
}

private fun pointY(
    value: Float,
    axisMin: Float,
    axisRange: Float,
    padTop: Float,
    plotHeight: Float
): Float = padTop + plotHeight * (1f - (value - axisMin) / axisRange)

private fun buildLinePath(
    points: List<SeriesPoint>,
    minDate: Long,
    maxDate: Long,
    axisMin: Float,
    axisRange: Float,
    padLeft: Float,
    padTop: Float,
    plotWidth: Float,
    plotHeight: Float
): Path {
    val path = Path()
    if (points.isEmpty()) return path

    points.forEachIndexed { index, point ->
        val x = pointX(point.date, minDate, maxDate, padLeft, plotWidth)
        val y = pointY(
            point.estimated1RM.toFloat(),
            axisMin,
            axisRange,
            padTop,
            plotHeight
        )
        if (index == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    return path
}

private fun findNearestSelection(
    touch: Offset,
    width: Float,
    height: Float,
    points: List<SeriesPoint>,
    minDate: Long,
    maxDate: Long,
    axisMin: Float,
    axisRange: Float,
    padLeft: Float,
    padRight: Float,
    padTop: Float,
    padBottom: Float
): SeriesPoint? {
    val plotWidth = (width - padLeft - padRight).coerceAtLeast(1f)
    val plotHeight = (height - padTop - padBottom).coerceAtLeast(1f)
    var best: SeriesPoint? = null
    var bestDistance = Float.MAX_VALUE

    points.forEach { point ->
        val x = pointX(point.date, minDate, maxDate, padLeft, plotWidth)
        val distance = kotlin.math.abs(touch.x - x)
        if (distance < bestDistance) {
            bestDistance = distance
            best = point
        }
    }
    return best
}
