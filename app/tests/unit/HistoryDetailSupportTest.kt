package com.josegarcia.appgym.ui.history

import com.josegarcia.appgym.data.tables.ExerciseSet
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryDetailSupportTest {

    @Test
    fun formatDetailWeight_formatsWholeAndDecimalValues() {
        assertEquals("65", formatDetailWeight(65.0))
        assertEquals("12.5", formatDetailWeight(12.5))
        assertEquals("12.25", formatDetailWeight(12.25))
        assertEquals("12.5", formatDetailWeight(12.50))
        assertEquals("0", formatDetailWeight(0.0))
        assertEquals("0", formatDetailWeight(-0.0))
    }

    @Test
    fun formatDetailUnit_normalizesKnownUnitsAndFallback() {
        assertEquals("pl", formatDetailUnit("placas"))
        assertEquals("pl", formatDetailUnit("PL"))
        assertEquals("lbs", formatDetailUnit("lbs"))
        assertEquals("lbs", formatDetailUnit("LBS"))
        assertEquals("kg", formatDetailUnit("kg"))
        assertEquals("kg", formatDetailUnit(null))
    }

    @Test
    fun buildSessionDetailSummary_emptyList() {
        val summary = buildSessionDetailSummary(emptyList())
        assertEquals(0, summary.exerciseCount)
        assertEquals(0, summary.totalSets)
        assertEquals(0, summary.totalReps)
        assertEquals(emptyList<SessionExerciseGroup>(), summary.groups)
    }

    @Test
    fun buildSessionDetailSummary_groupsAndTotals() {
        val sets = listOf(
            ExerciseSet(exerciseName = "Press banca", weight = 65.0, reps = 10, setOrder = 1, unit = "kg"),
            ExerciseSet(exerciseName = "Press banca", weight = 70.0, reps = 8, setOrder = 2, unit = "kg"),
            ExerciseSet(exerciseName = "Remo", weight = 12.5, reps = 12, setOrder = 3, unit = "lbs"),
            ExerciseSet(exerciseName = "Remo", weight = 40.0, reps = 10, setOrder = 4, unit = "placas")
        )

        val summary = buildSessionDetailSummary(sets)

        assertEquals(2, summary.exerciseCount)
        assertEquals(4, summary.totalSets)
        assertEquals(40, summary.totalReps)
        assertEquals(2, summary.groups.size)

        val first = summary.groups[0]
        assertEquals("Press banca", first.name)
        assertEquals(2, first.sets.size)
        assertEquals(SessionSetDisplay(1, "65", "kg", 10), first.sets[0])
        assertEquals(SessionSetDisplay(2, "70", "kg", 8), first.sets[1])

        val second = summary.groups[1]
        assertEquals("Remo", second.name)
        assertEquals(2, second.sets.size)
        assertEquals(SessionSetDisplay(3, "12.5", "lbs", 12), second.sets[0])
        assertEquals(SessionSetDisplay(4, "40", "pl", 10), second.sets[1])
    }

    @Test
    fun buildSessionDetailSummary_groupsConsecutiveRepeatsSeparately() {
        val sets = listOf(
            ExerciseSet(exerciseName = "Press banca", weight = 60.0, reps = 10, setOrder = 1, unit = "kg"),
            ExerciseSet(exerciseName = "Remo", weight = 40.0, reps = 12, setOrder = 2, unit = "kg"),
            ExerciseSet(exerciseName = "Press banca", weight = 65.0, reps = 8, setOrder = 3, unit = "kg")
        )

        val summary = buildSessionDetailSummary(sets)

        assertEquals(3, summary.exerciseCount)
        assertEquals(3, summary.totalSets)
        assertEquals(30, summary.totalReps)
        assertEquals(listOf("Press banca", "Remo", "Press banca"), summary.groups.map { it.name })
        assertEquals(1, summary.groups[0].sets.size)
        assertEquals(1, summary.groups[1].sets.size)
        assertEquals(1, summary.groups[2].sets.size)
    }

    @Test
    fun buildSessionDetailSummary_usesFallbackForMissingName() {
        val sets = listOf(
            ExerciseSet(exerciseName = null, weight = 10.0, reps = 5, setOrder = 1, unit = "kg"),
            ExerciseSet(exerciseName = "   ", weight = 10.0, reps = 5, setOrder = 2, unit = "kg"),
            ExerciseSet(exerciseName = "  Sentadilla  ", weight = 100.0, reps = 5, setOrder = 3, unit = "kg")
        )

        val summary = buildSessionDetailSummary(sets)

        assertEquals(2, summary.exerciseCount)
        assertEquals(listOf("Ejercicio", "Sentadilla"), summary.groups.map { it.name })
        assertEquals(2, summary.groups[0].sets.size)
        assertEquals(1, summary.groups[1].sets.size)
    }
}
