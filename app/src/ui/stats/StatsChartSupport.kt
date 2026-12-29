package com.josegarcia.appgym.ui.stats

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.josegarcia.appgym.data.models.ExerciseProgressEntry
import com.josegarcia.appgym.util.Constants
import com.josegarcia.appgym.util.ExerciseUtils
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round

private const val MILLIS_PER_DAY = 86_400_000L
private const val AXIS_TARGET_INTERVALS = 5f
private const val MAX_TICKS = 100

internal enum class StatsTimeRange(val label: String, val days: Long?) {
    MONTH_1("1M", 30L),
    MONTH_3("3M", 90L),
    MONTH_6("6M", 180L),
    ALL("Todo", null)
}

/**
 * Estimación del 1RM máximo (fórmula de Epley).
 * - Sin carga ([weight] <= 0) -> 0.
 * - Una repetición o menos -> el propio peso.
 * - Resto -> weight * (1 + reps / 30).
 */
internal fun computeEstimated1RM(weight: Double, reps: Int): Double {
    if (weight <= 0.0) return 0.0
    if (reps <= 1) return weight
    return weight * (1.0 + reps / 30.0)
}

internal fun formatEstimated1RM(value: Double): String {
    val rounded = round(value * 10.0) / 10.0
    return formatStatsWeight(rounded)
}

@Immutable
internal data class SeriesPoint(
    val date: Long,
    val weight: Double,
    val reps: Int,
    val unit: String?,
    val estimated1RM: Double = computeEstimated1RM(weight, reps)
)

@Immutable
internal data class SeriesLine(
    val order: Int,
    val color: Color,
    val points: List<SeriesPoint>
)

@Immutable
internal data class ExerciseStatsSummary(
    val prWeightText: String,
    val prReps: Int,
    val prUnitLabel: String,
    val latestWeightText: String,
    val latestReps: Int,
    val latestUnitLabel: String,
    val latestDate: Long
)

/**
 * Filtra el progreso de un ejercicio según el rango temporal seleccionado.
 * El límite inferior es inclusivo; [StatsTimeRange.ALL] devuelve la lista original.
 */
internal fun filterProgressByRange(
    entries: List<ExerciseProgressEntry>,
    range: StatsTimeRange,
    nowMillis: Long = System.currentTimeMillis()
): List<ExerciseProgressEntry> {
    val days = range.days ?: return entries
    val cutoff = nowMillis - days * MILLIS_PER_DAY
    return entries.filter { it.date >= cutoff }
}

/**
 * Construye la línea (serie) de un gráfico para la serie [seriesOrder].
 * Los puntos se ordenan por fecha y se devuelve null si no hay puntos para esa serie.
 * Si [palette] está vacía, la línea se crea con [Color.Transparent] para evitar excepciones.
 */
internal fun buildSeriesLine(
    entries: List<ExerciseProgressEntry>,
    seriesOrder: Int,
    palette: List<Color>
): SeriesLine? {
    val points = entries
        .filter { it.setOrder == seriesOrder }
        .sortedBy { it.date }
        .map { SeriesPoint(it.date, it.weight, it.reps, it.unit) }
    if (points.isEmpty()) return null
    val color = if (palette.isEmpty()) {
        Color.Transparent
    } else {
        palette[(seriesOrder - 1).coerceAtLeast(0) % palette.size]
    }
    return SeriesLine(order = seriesOrder, color = color, points = points)
}

/**
 * Calcula el resumen de PR y último registro de un ejercicio.
 * - PR: mayor peso (desempate por repeticiones y después por fecha más reciente).
 * - Último: fecha más reciente (desempate por peso y después por repeticiones).
 */
internal fun computeExerciseSummary(entries: List<ExerciseProgressEntry>): ExerciseStatsSummary? {
    if (entries.isEmpty()) return null
    val pr = entries.maxWithOrNull(
        compareBy<ExerciseProgressEntry>({ it.weight }, { it.reps }, { it.date })
    ) ?: return null
    val latest = entries.maxWithOrNull(
        compareBy<ExerciseProgressEntry>({ it.date }, { it.weight }, { it.reps })
    ) ?: return null
    return ExerciseStatsSummary(
        prWeightText = formatStatsWeight(pr.weight),
        prReps = pr.reps,
        prUnitLabel = formatStatsUnit(pr.unit),
        latestWeightText = formatStatsWeight(latest.weight),
        latestReps = latest.reps,
        latestUnitLabel = formatStatsUnit(latest.unit),
        latestDate = latest.date
    )
}

internal fun formatStatsWeight(weight: Double): String {
    if (weight == 0.0 || weight == -0.0) return "0"
    return BigDecimal.valueOf(weight).stripTrailingZeros().toPlainString()
}

internal fun formatStatsUnit(unit: String?): String {
    return when (ExerciseUtils.normalizeUnitForStorage(unit)) {
        Constants.UNIT_PLACAS -> "pl"
        Constants.UNIT_LBS -> "lbs"
        else -> "kg"
    }
}

/**
 * Devuelve un paso "bonito" (1, 2, 2.5 o 5 × 10^n) para dividir el rango en ~5 intervalos.
 * Si el rango no es positivo o no es finito, devuelve un paso seguro de 1f.
 */
internal fun computeNiceStep(min: Float, max: Float): Float {
    val span = max - min
    if (!span.isFinite() || span <= 0f) return 1f
    val raw = span / AXIS_TARGET_INTERVALS
    if (!raw.isFinite() || raw <= 0f) return 1f
    val magnitude = 10.0.pow(floor(log10(raw.toDouble())))
    val normalized = raw / magnitude
    val nice = when {
        normalized <= 1.0 -> 1.0
        normalized <= 2.0 -> 2.0
        normalized <= 2.5 -> 2.5
        normalized <= 5.0 -> 5.0
        else -> 10.0
    }
    return (nice * magnitude).toFloat()
}

/**
 * Genera marcas de eje alineadas a múltiplos de [step] que cubren [min]..[max].
 * Si [step] no es válido (<= 0 o no finito), devuelve los extremos originales.
 */
internal fun buildTicks(min: Float, max: Float, step: Float): List<Float> {
    if (!step.isFinite() || step <= 0f) return listOf(min, max)
    val start = floor((min / step).toDouble()) * step
    val end = ceil((max / step).toDouble()) * step
    val ticks = ArrayList<Float>()
    var value = start
    var guard = 0
    while (value <= end + step * 0.001f && guard < MAX_TICKS) {
        ticks.add(value.toFloat())
        value += step
        guard++
    }
    return if (ticks.size >= 2) ticks else listOf(min, max)
}

internal fun formatAxisValue(value: Float): String {
    val safe = if (value == 0f) 0f else value
    return if (safe % 1f == 0f) {
        String.format(Locale.US, "%.0f", safe)
    } else {
        String.format(Locale.US, "%.1f", safe)
    }
}
