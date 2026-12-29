package com.josegarcia.appgym.ui.stats

import androidx.compose.runtime.Immutable
import com.josegarcia.appgym.data.models.PerformanceComparison
import kotlin.math.abs

@Immutable
internal data class PerformanceSetRow(
    val setOrder: Int,
    val previousText: String?,
    val currentText: String,
    val trendLabel: String,
    val status: String
)

@Immutable
internal data class PerformanceExerciseGroup(
    val exerciseName: String,
    val improvedCount: Int,
    val totalSets: Int,
    val sets: List<PerformanceSetRow>
)

@Immutable
internal data class PerformanceSummary(
    val improvedCount: Int,
    val maintainedCount: Int,
    val declinedCount: Int,
    val newCount: Int,
    val groups: List<PerformanceExerciseGroup>
)

private const val STATUS_IMPROVED = "MEJORA"
private const val STATUS_MAINTAINED = "MANTIENE"
private const val STATUS_DECLINED = "EMPEORA"
private const val STATUS_NEW = "NUEVO"

internal fun formatPerformanceSet(weight: Double, reps: Int, unit: String?): String {
    return "${formatStatsWeight(weight)} ${formatStatsUnit(unit)} × $reps"
}

internal fun formatPerformanceTrend(item: PerformanceComparison): String {
    if (item.status == STATUS_NEW) return "Nuevo"
    if (item.currentWeight != item.previousWeight) {
        val diff = item.currentWeight - item.previousWeight
        val sign = if (diff > 0) "+" else ""
        return "$sign${formatStatsWeight(diff)} ${formatStatsUnit(item.unit)}"
    }
    if (item.currentReps != item.previousReps) {
        val diff = item.currentReps - item.previousReps
        val sign = if (diff > 0) "+" else ""
        val suffix = if (abs(diff) == 1) "rep" else "reps"
        return "$sign$diff $suffix"
    }
    return "="
}

internal fun buildPerformanceSummary(comparisons: List<PerformanceComparison>): PerformanceSummary {
    var improvedCount = 0
    var maintainedCount = 0
    var declinedCount = 0
    var newCount = 0
    val grouped = LinkedHashMap<String, MutableList<PerformanceSetRow>>()

    for (item in comparisons) {
        if (item.isHeader) continue
        val status = item.status ?: STATUS_MAINTAINED
        when (status) {
            STATUS_IMPROVED -> improvedCount++
            STATUS_NEW -> newCount++
            STATUS_DECLINED -> declinedCount++
            else -> maintainedCount++
        }
        val exerciseName = item.exerciseName.orEmpty()
        val row = PerformanceSetRow(
            setOrder = item.setOrder,
            previousText = if (status == STATUS_NEW) {
                null
            } else {
                formatPerformanceSet(item.previousWeight, item.previousReps, item.unit)
            },
            currentText = formatPerformanceSet(item.currentWeight, item.currentReps, item.unit),
            trendLabel = formatPerformanceTrend(item),
            status = status
        )
        grouped.getOrPut(exerciseName) { ArrayList() }.add(row)
    }

    val groups = grouped.map { (exerciseName, rows) ->
        PerformanceExerciseGroup(
            exerciseName = exerciseName,
            improvedCount = rows.count { it.status == STATUS_IMPROVED },
            totalSets = rows.size,
            sets = rows
        )
    }

    return PerformanceSummary(
        improvedCount = improvedCount,
        maintainedCount = maintainedCount,
        declinedCount = declinedCount,
        newCount = newCount,
        groups = groups
    )
}
