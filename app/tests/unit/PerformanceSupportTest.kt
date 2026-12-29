package com.josegarcia.appgym.ui.stats

import com.josegarcia.appgym.data.models.PerformanceComparison
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceSupportTest {

    private fun comparison(
        isHeader: Boolean = false,
        exerciseName: String? = "Press banca",
        setOrder: Int = 1,
        status: String? = null,
        currentWeight: Double = 0.0,
        currentReps: Int = 0,
        previousWeight: Double = 0.0,
        previousReps: Int = 0,
        unit: String? = "kg"
    ): PerformanceComparison = PerformanceComparison(
        isHeader = isHeader,
        exerciseName = exerciseName,
        setOrder = setOrder,
        status = status,
        currentWeight = currentWeight,
        currentReps = currentReps,
        previousWeight = previousWeight,
        previousReps = previousReps,
        unit = unit
    )

    @Test
    fun formatPerformanceSet_formatsWeightUnitAndReps() {
        assertEquals("65 kg × 8", formatPerformanceSet(65.0, 8, "kg"))
        assertEquals("12.5 pl × 10", formatPerformanceSet(12.5, 10, "PL"))
        assertEquals("40 kg × 12", formatPerformanceSet(40.0, 12, null))
        assertEquals("0 kg × 0", formatPerformanceSet(0.0, 0, "kg"))
    }

    @Test
    fun formatPerformanceTrend_handlesNewItem() {
        val item = comparison(
            status = "NUEVO",
            currentWeight = 50.0,
            currentReps = 10,
            previousWeight = 0.0,
            previousReps = 0
        )
        assertEquals("Nuevo", formatPerformanceTrend(item))
    }

    @Test
    fun formatPerformanceTrend_formatsWeightDiffs() {
        val up = comparison(
            status = "MEJORA",
            currentWeight = 67.5,
            previousWeight = 65.0,
            currentReps = 8,
            previousReps = 8
        )
        assertEquals("+2.5 kg", formatPerformanceTrend(up))

        val down = comparison(
            status = "EMPEORA",
            currentWeight = 60.0,
            previousWeight = 65.0,
            unit = "PL"
        )
        assertEquals("-5 pl", formatPerformanceTrend(down))
    }

    @Test
    fun formatPerformanceTrend_formatsRepDiffsIncludingSingular() {
        val upOne = comparison(
            status = "MEJORA",
            currentWeight = 65.0,
            previousWeight = 65.0,
            currentReps = 9,
            previousReps = 8
        )
        assertEquals("+1 rep", formatPerformanceTrend(upOne))

        val upMany = comparison(
            status = "MEJORA",
            currentWeight = 65.0,
            previousWeight = 65.0,
            currentReps = 10,
            previousReps = 8
        )
        assertEquals("+2 reps", formatPerformanceTrend(upMany))

        val downOne = comparison(
            status = "EMPEORA",
            currentWeight = 65.0,
            previousWeight = 65.0,
            currentReps = 7,
            previousReps = 8
        )
        assertEquals("-1 rep", formatPerformanceTrend(downOne))
    }

    @Test
    fun formatPerformanceTrend_returnsEqualsWhenNoChange() {
        val same = comparison(
            status = "MANTIENE",
            currentWeight = 65.0,
            previousWeight = 65.0,
            currentReps = 8,
            previousReps = 8
        )
        assertEquals("=", formatPerformanceTrend(same))
    }

    @Test
    fun buildPerformanceSummary_emptyListReturnsZeroCountsAndNoGroups() {
        val summary = buildPerformanceSummary(emptyList())

        assertEquals(0, summary.improvedCount)
        assertEquals(0, summary.maintainedCount)
        assertEquals(0, summary.declinedCount)
        assertEquals(0, summary.newCount)
        assertTrue(summary.groups.isEmpty())
    }

    @Test
    fun buildPerformanceSummary_ignoresHeadersAndPreservesFirstSeenOrder() {
        val comparisons = listOf(
            comparison(isHeader = true, exerciseName = "Press banca", status = "MEJORA"),
            comparison(exerciseName = "Press banca", setOrder = 1, status = "MEJORA", currentWeight = 65.0, currentReps = 8, previousWeight = 60.0, previousReps = 8),
            comparison(exerciseName = "Sentadilla", setOrder = 1, status = "NUEVO", currentWeight = 80.0, currentReps = 5),
            comparison(exerciseName = "Press banca", setOrder = 2, status = "MANTIENE", currentWeight = 65.0, currentReps = 8, previousWeight = 65.0, previousReps = 8),
            comparison(exerciseName = "Peso muerto", setOrder = 1, status = "EMPEORA", currentWeight = 90.0, currentReps = 5, previousWeight = 95.0, previousReps = 5)
        )

        val summary = buildPerformanceSummary(comparisons)

        assertEquals(listOf("Press banca", "Sentadilla", "Peso muerto"), summary.groups.map { it.exerciseName })
        assertEquals(2, summary.groups[0].totalSets)
        assertEquals(listOf(1, 2), summary.groups[0].sets.map { it.setOrder })
        assertEquals(3, summary.groups.size)
    }

    @Test
    fun buildPerformanceSummary_computesGlobalAndPerGroupCounts() {
        val comparisons = listOf(
            comparison(exerciseName = "Press banca", setOrder = 1, status = "MEJORA", currentWeight = 65.0, currentReps = 8, previousWeight = 60.0, previousReps = 8),
            comparison(exerciseName = "Press banca", setOrder = 2, status = "MEJORA", currentWeight = 65.0, currentReps = 9, previousWeight = 65.0, previousReps = 8),
            comparison(exerciseName = "Press banca", setOrder = 3, status = "MANTIENE", currentWeight = 65.0, currentReps = 8, previousWeight = 65.0, previousReps = 8),
            comparison(exerciseName = "Sentadilla", setOrder = 1, status = "EMPEORA", currentWeight = 90.0, currentReps = 5, previousWeight = 95.0, previousReps = 5),
            comparison(exerciseName = "Sentadilla", setOrder = 2, status = "NUEVO", currentWeight = 90.0, currentReps = 5),
            comparison(exerciseName = "Remo", setOrder = 1, status = null, currentWeight = 50.0, currentReps = 10, previousWeight = 50.0, previousReps = 10)
        )

        val summary = buildPerformanceSummary(comparisons)

        assertEquals(2, summary.improvedCount)
        assertEquals(2, summary.maintainedCount)
        assertEquals(1, summary.declinedCount)
        assertEquals(1, summary.newCount)

        val bench = summary.groups[0]
        assertEquals("Press banca", bench.exerciseName)
        assertEquals(2, bench.improvedCount)
        assertEquals(3, bench.totalSets)
        assertEquals("MEJORA", bench.sets[0].status)
        assertEquals("60 kg × 8", bench.sets[0].previousText)
        assertEquals("65 kg × 8", bench.sets[0].currentText)
        assertEquals("+5 kg", bench.sets[0].trendLabel)
        assertEquals("+1 rep", bench.sets[1].trendLabel)
        assertEquals("=", bench.sets[2].trendLabel)

        val squat = summary.groups[1]
        assertEquals(0, squat.improvedCount)
        assertEquals(2, squat.totalSets)
        assertEquals("Sentadilla", squat.exerciseName)
        assertEquals("-5 kg", squat.sets[0].trendLabel)
        assertNull(squat.sets[1].previousText)
        assertEquals("Nuevo", squat.sets[1].trendLabel)
        assertEquals("NUEVO", squat.sets[1].status)

        val row = summary.groups[2].sets[0]
        assertEquals("MANTIENE", row.status)
        assertEquals("50 kg × 10", row.previousText)
    }
}
