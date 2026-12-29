package com.josegarcia.appgym

import androidx.lifecycle.SavedStateHandle
import com.josegarcia.appgym.ui.splits.draftKeysForRoutines
import com.josegarcia.appgym.ui.workout.ExerciseEntry
import com.josegarcia.appgym.ui.workout.SetEntry
import com.josegarcia.appgym.ui.workout.WorkoutViewModel
import com.josegarcia.appgym.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitEditorAndDraftTest {

    @Test
    fun draftKeysForRoutines_generatesKeysForMultipleRoutines_deduplicatesAndSkipsBlanks() {
        val keys = draftKeysForRoutines(
            listOf("  Upper A ", "Lower B", "Upper A", "", "   ", "Pierna")
        )

        val expected = setOf(
            WorkoutViewModel.KEY_EXERCISES + "_Upper A",
            WorkoutViewModel.KEY_CACHE_SESSION_ID + "_Upper A",
            WorkoutViewModel.KEY_CACHE_TIMESTAMP + "_Upper A",
            WorkoutViewModel.KEY_EXERCISES + "_Lower B",
            WorkoutViewModel.KEY_CACHE_SESSION_ID + "_Lower B",
            WorkoutViewModel.KEY_CACHE_TIMESTAMP + "_Lower B",
            WorkoutViewModel.KEY_EXERCISES + "_Pierna",
            WorkoutViewModel.KEY_CACHE_SESSION_ID + "_Pierna",
            WorkoutViewModel.KEY_CACHE_TIMESTAMP + "_Pierna"
        )
        assertEquals(expected, keys)
        assertEquals(9, keys.size)
        assertTrue(keys.none { it.endsWith("_") })
    }

    @Test
    fun draftKeysForRoutines_returnsEmptySetWhenAllNamesBlank() {
        assertTrue(draftKeysForRoutines(listOf("", "  ", "\t")).isEmpty())
        assertTrue(draftKeysForRoutines(emptyList()).isEmpty())
    }

    @Test
    fun cycleUnit_withRestoredDraft_cyclesKgLbsPlacasKg() {
        val vm = WorkoutViewModel(SavedStateHandle())
        val entry = ExerciseEntry("Press Banca")
        entry.unit = Constants.UNIT_KG
        val set = SetEntry()
        set.weight = 80.0
        set.reps = 8
        entry.sets.add(set)

        vm.restoreFromDraft(listOf(entry))
        val exerciseId = vm.exercises.first().id

        assertEquals(Constants.UNIT_KG, vm.exercises.first().unit)
        assertEquals("Press Banca", vm.exercises.first().name)
        assertEquals(1, vm.exercises.first().sets.size)

        vm.cycleUnit(exerciseId)
        assertEquals(Constants.UNIT_LBS, vm.exercises.first().unit)

        vm.cycleUnit(exerciseId)
        assertEquals(Constants.UNIT_PLACAS, vm.exercises.first().unit)

        vm.cycleUnit(exerciseId)
        assertEquals(Constants.UNIT_KG, vm.exercises.first().unit)
    }
}
