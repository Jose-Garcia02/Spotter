package com.josegarcia.appgym.ui.stats

import androidx.compose.ui.graphics.Color
import com.josegarcia.appgym.data.models.ExerciseProgressEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsChartSupportTest {

    private val dayMs = 86_400_000L
    private val now = 1_700_000_000_000L

    private fun entry(
        date: Long = now,
        setOrder: Int = 1,
        weight: Double = 0.0,
        reps: Int = 0,
        unit: String? = "kg"
    ): ExerciseProgressEntry = ExerciseProgressEntry(
        date = date,
        setOrder = setOrder,
        weight = weight,
        reps = reps,
        unit = unit
    )

    @Test
    fun filterProgressByRange_filtersEachPresetWithInclusiveCutoff() {
        val entries = listOf(
            entry(date = now),
            entry(date = now - 10 * dayMs),
            entry(date = now - 30 * dayMs),
            entry(date = now - 31 * dayMs),
            entry(date = now - 89 * dayMs),
            entry(date = now - 90 * dayMs),
            entry(date = now - 180 * dayMs),
            entry(date = now - 181 * dayMs)
        )

        assertEquals(entries, filterProgressByRange(entries, StatsTimeRange.ALL, now))
        assertEquals(
            listOf(entries[0], entries[1], entries[2]),
            filterProgressByRange(entries, StatsTimeRange.MONTH_1, now)
        )
        assertEquals(
            listOf(entries[0], entries[1], entries[2], entries[3], entries[4], entries[5]),
            filterProgressByRange(entries, StatsTimeRange.MONTH_3, now)
        )
        assertEquals(
            listOf(entries[0], entries[1], entries[2], entries[3], entries[4], entries[5], entries[6]),
            filterProgressByRange(entries, StatsTimeRange.MONTH_6, now)
        )
    }

    @Test
    fun filterProgressByRange_emptyListStaysEmpty() {
        for (range in StatsTimeRange.entries) {
            assertTrue(filterProgressByRange(emptyList(), range, now).isEmpty())
        }
    }

    @Test
    fun computeExerciseSummary_emptyReturnsNull() {
        assertNull(computeExerciseSummary(emptyList()))
    }

    @Test
    fun computeExerciseSummary_picksPrByWeightThenRepsThenDate() {
        val entries = listOf(
            entry(date = now - 3 * dayMs, weight = 80.0, reps = 5, unit = "kg"),
            entry(date = now - 2 * dayMs, weight = 80.0, reps = 7, unit = "kg"),
            entry(date = now - dayMs, weight = 70.0, reps = 12, unit = "lbs")
        )

        val summary = computeExerciseSummary(entries)!!

        assertEquals("80", summary.prWeightText)
        assertEquals(7, summary.prReps)
        assertEquals("kg", summary.prUnitLabel)
        assertEquals("70", summary.latestWeightText)
        assertEquals(12, summary.latestReps)
        assertEquals("lbs", summary.latestUnitLabel)
        assertEquals(now - dayMs, summary.latestDate)
    }

    @Test
    fun computeExerciseSummary_breaksPrTieByDateAndLatestTieByWeightThenReps() {
        val prTie = computeExerciseSummary(
            listOf(
                entry(date = now - dayMs, weight = 100.0, reps = 5, unit = "kg"),
                entry(date = now, weight = 100.0, reps = 5, unit = "lbs")
            )
        )!!
        assertEquals("100", prTie.prWeightText)
        assertEquals(5, prTie.prReps)
        assertEquals("lbs", prTie.prUnitLabel)
        assertEquals(now, prTie.latestDate)

        val latestTie = computeExerciseSummary(
            listOf(
                entry(date = now, weight = 60.0, reps = 10, unit = "kg"),
                entry(date = now, weight = 70.0, reps = 8, unit = "kg"),
                entry(date = now, weight = 70.0, reps = 9, unit = "lbs")
            )
        )!!
        assertEquals("70", latestTie.prWeightText)
        assertEquals(9, latestTie.prReps)
        assertEquals("lbs", latestTie.prUnitLabel)
        assertEquals("70", latestTie.latestWeightText)
        assertEquals(9, latestTie.latestReps)
        assertEquals("lbs", latestTie.latestUnitLabel)
        assertEquals(now, latestTie.latestDate)
    }

    @Test
    fun computeExerciseSummary_usesLatestUnitForLatestAndPrUnitForPr() {
        val summary = computeExerciseSummary(
            listOf(
                entry(date = now - dayMs, weight = 90.0, reps = 3, unit = "PL"),
                entry(date = now, weight = 40.0, reps = 10, unit = "lbs")
            )
        )!!

        assertEquals("90", summary.prWeightText)
        assertEquals(3, summary.prReps)
        assertEquals("pl", summary.prUnitLabel)
        assertEquals("40", summary.latestWeightText)
        assertEquals(10, summary.latestReps)
        assertEquals("lbs", summary.latestUnitLabel)
    }

    @Test
    fun formatStatsWeight_formatsWholeAndDecimals() {
        assertEquals("65", formatStatsWeight(65.0))
        assertEquals("12.5", formatStatsWeight(12.5))
        assertEquals("0", formatStatsWeight(0.0))
        assertEquals("0", formatStatsWeight(-0.0))
        assertEquals("12.25", formatStatsWeight(12.25))
        assertEquals("12.5", formatStatsWeight(12.50))
    }

    @Test
    fun formatStatsUnit_normalizesKnownUnitsAndFallback() {
        assertEquals("pl", formatStatsUnit("placas"))
        assertEquals("pl", formatStatsUnit("PL"))
        assertEquals("lbs", formatStatsUnit("lbs"))
        assertEquals("lbs", formatStatsUnit("LBS"))
        assertEquals("kg", formatStatsUnit("kg"))
        assertEquals("kg", formatStatsUnit(null))
        assertEquals("kg", formatStatsUnit(""))
    }

    @Test
    fun computeEstimated1RM_usesEpleyFormulaAndEdgeCases() {
        assertEquals(82.3333, computeEstimated1RM(65.0, 8), 0.001)
        assertEquals(86.6667, computeEstimated1RM(65.0, 10), 0.001)
        assertEquals(85.5, computeEstimated1RM(67.5, 8), 0.001)
        assertEquals(100.0, computeEstimated1RM(100.0, 1), 0.0)
        assertEquals(75.0, computeEstimated1RM(75.0, 0), 0.0)
        assertEquals(0.0, computeEstimated1RM(0.0, 10), 0.0)
        assertEquals(0.0, computeEstimated1RM(-10.0, 5), 0.0)
    }

    @Test
    fun formatEstimated1RM_roundsToOneDecimal() {
        assertEquals("82.3", formatEstimated1RM(82.333))
        assertEquals("80", formatEstimated1RM(80.0))
        assertEquals("0", formatEstimated1RM(0.0))
    }

    @Test
    fun buildSeriesLine_filtersSortsAndPicksColorByOrder() {
        val entries = listOf(
            entry(date = now - 2 * dayMs, setOrder = 1, weight = 60.0, reps = 8, unit = "kg"),
            entry(date = now - dayMs, setOrder = 3, weight = 40.0, reps = 10, unit = "pl"),
            entry(date = now, setOrder = 1, weight = 65.0, reps = 6, unit = "kg"),
            entry(date = now, setOrder = 2, weight = 50.0, reps = 9, unit = "kg")
        )
        val palette = listOf(Color(0xFFEF4444), Color(0xFF22C55E), Color(0xFF3B82F6))

        val line = buildSeriesLine(entries = entries, seriesOrder = 1, palette = palette)!!

        assertEquals(1, line.order)
        assertEquals(palette[0], line.color)
        assertEquals(listOf(now - 2 * dayMs, now), line.points.map { it.date })
        assertEquals(65.0, line.points[1].weight, 0.0)
        assertEquals(6, line.points[1].reps)
        assertEquals("kg", line.points[1].unit)
        assertEquals(computeEstimated1RM(65.0, 6), line.points[1].estimated1RM, 0.0)

        val thirdLine = buildSeriesLine(entries = entries, seriesOrder = 3, palette = palette)!!
        assertEquals(3, thirdLine.order)
        assertEquals(palette[2], thirdLine.color)
    }

    @Test
    fun buildSeriesLine_returnsNullWhenNoPointsForOrder() {
        val entries = listOf(
            entry(date = now, setOrder = 2, weight = 30.0, reps = 12, unit = "kg")
        )

        assertNull(buildSeriesLine(entries = entries, seriesOrder = 1, palette = emptyList()))
        assertNull(buildSeriesLine(entries = emptyList(), seriesOrder = 1, palette = emptyList()))
    }

    @Test
    fun buildSeriesLine_handlesEmptyPalette() {
        val entries = listOf(
            entry(date = now, setOrder = 2, weight = 30.0, reps = 12, unit = "kg")
        )

        val line = buildSeriesLine(entries = entries, seriesOrder = 2, palette = emptyList())!!

        assertEquals(2, line.order)
        assertEquals(Color.Transparent, line.color)
        assertEquals(1, line.points.size)
    }

    @Test
    fun computeNiceStep_producesNiceStepsAndHandlesDegenerateRange() {
        assertEquals(2f, computeNiceStep(0f, 10f), 0.0001f)
        assertEquals(20f, computeNiceStep(0f, 100f), 0.0001f)
        assertEquals(0.5f, computeNiceStep(64f, 66f), 0.0001f)
        assertEquals(1f, computeNiceStep(0f, 3f), 0.0001f)

        val equalStep = computeNiceStep(5f, 5f)
        assertTrue(equalStep > 0f)
        assertTrue(equalStep.isFinite())
        val invertedStep = computeNiceStep(10f, 2f)
        assertTrue(invertedStep > 0f)
        assertTrue(invertedStep.isFinite())
    }

    @Test
    fun buildTicks_generatesAlignedTicksCoveringRange() {
        val ticks = buildTicks(64f, 66f, 0.5f)
        assertEquals(5, ticks.size)
        assertEquals(64f, ticks[0], 0.0001f)
        assertEquals(64.5f, ticks[1], 0.0001f)
        assertEquals(65f, ticks[2], 0.0001f)
        assertEquals(65.5f, ticks[3], 0.0001f)
        assertEquals(66f, ticks[4], 0.0001f)

        assertEquals(
            listOf(0f, 2f, 4f, 6f, 8f, 10f),
            buildTicks(1.2f, 8.8f, 2f)
        )
    }

    @Test
    fun buildTicks_invalidStepFallsBackToBoundsAndGuardsTinyStep() {
        assertEquals(listOf(1f, 5f), buildTicks(1f, 5f, 0f))
        assertEquals(listOf(1f, 5f), buildTicks(1f, 5f, -2f))
        assertEquals(listOf(1f, 5f), buildTicks(1f, 5f, Float.NaN))

        val tinyStepTicks = buildTicks(0f, 1000f, 0.001f)
        assertTrue(tinyStepTicks.isNotEmpty())
        assertTrue(tinyStepTicks.size <= 100)
    }

    @Test
    fun formatAxisValue_removesUnnecessaryDecimals() {
        assertEquals("65", formatAxisValue(65.0f))
        assertEquals("12.5", formatAxisValue(12.5f))
        assertEquals("0", formatAxisValue(0f))
        assertEquals("0", formatAxisValue(-0.0f))
    }

    @Test
    fun timeRangeAndMetric_exposeExpectedLabelsAndDays() {
        assertEquals("1M", StatsTimeRange.MONTH_1.label)
        assertEquals(30L, StatsTimeRange.MONTH_1.days)
        assertEquals("3M", StatsTimeRange.MONTH_3.label)
        assertEquals(90L, StatsTimeRange.MONTH_3.days)
        assertEquals("6M", StatsTimeRange.MONTH_6.label)
        assertEquals(180L, StatsTimeRange.MONTH_6.days)
        assertEquals("Todo", StatsTimeRange.ALL.label)
        assertNull(StatsTimeRange.ALL.days)
    }
}
