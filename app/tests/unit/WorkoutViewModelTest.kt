package com.josegarcia.appgym

import androidx.lifecycle.SavedStateHandle
import com.josegarcia.appgym.data.tables.ExerciseSet
import com.josegarcia.appgym.ui.workout.ExerciseEntry
import com.josegarcia.appgym.ui.workout.SetEntry
import com.josegarcia.appgym.ui.workout.WorkoutViewModel
import com.josegarcia.appgym.ui.workout.groupLatestSetsByExercise
import com.josegarcia.appgym.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutViewModelTest {

    private fun sampleEntry(
        name: String,
        unit: String = Constants.UNIT_KG,
        vararg sets: Triple<Double, Int, Pair<Double, Int>>
    ): ExerciseEntry {
        val entry = ExerciseEntry(name)
        entry.unit = unit
        for ((weight, reps, prev) in sets) {
            val s = SetEntry()
            s.weight = weight
            s.reps = reps
            s.prevWeight = prev.first
            s.prevReps = prev.second
            entry.sets.add(s)
        }
        return entry
    }

    @Test
    fun restoreFromDraft_and_toDraftEntries_roundTripPreservesDataAndAssignsUniqueIds() {
        val vm = WorkoutViewModel(SavedStateHandle())
        val drafts = listOf(
            sampleEntry(
                "Press Banca",
                Constants.UNIT_KG,
                Triple(80.0, 8, 77.5 to 8),
                Triple(82.5, 6, 80.0 to 6)
            ),
            sampleEntry(
                "Jalon al Pecho",
                Constants.UNIT_PLACAS,
                Triple(12.0, 10, 11.0 to 12)
            )
        )

        vm.restoreFromDraft(drafts)

        assertEquals(2, vm.exercises.size)
        val exerciseIds = vm.exercises.map { it.id }.toSet()
        assertEquals(2, exerciseIds.size)
        val setIds = vm.exercises.flatMap { it.sets }.map { it.id }.toSet()
        assertEquals(3, setIds.size)

        val exported = vm.toDraftEntries()
        assertEquals(2, exported.size)
        assertEquals("Press Banca", exported[0].name)
        assertEquals(Constants.UNIT_KG, exported[0].unit)
        assertEquals(80.0, exported[0].sets[0].weight, 0.0001)
        assertEquals(8, exported[0].sets[0].reps)
        assertEquals(77.5, exported[0].sets[0].prevWeight, 0.0001)
        assertEquals(8, exported[0].sets[0].prevReps)
        assertEquals("Jalon al Pecho", exported[1].name)
        assertEquals(Constants.UNIT_PLACAS, exported[1].unit)
        assertEquals(12.0, exported[1].sets[0].weight, 0.0001)
        assertEquals(10, exported[1].sets[0].reps)
    }

    @Test
    fun updateSetWeight_and_updateSetReps_onlyMutateTargetExerciseReference() {
        val vm = WorkoutViewModel(SavedStateHandle())
        vm.restoreFromDraft(
            listOf(
                sampleEntry("Press Banca", Constants.UNIT_KG, Triple(60.0, 10, 0.0 to 0)),
                sampleEntry("Remo", Constants.UNIT_KG, Triple(70.0, 8, 0.0 to 0))
            )
        )
        val first = vm.exercises[0]
        val second = vm.exercises[1]

        vm.updateSetWeight(first.id, first.sets[0].id, 65.0)
        assertEquals(65.0, vm.exercises[0].sets[0].weight, 0.0001)
        assertSame(second, vm.exercises[1])

        val secondAfterWeight = vm.exercises[1]
        vm.updateSetReps(first.id, first.sets[0].id, 12)
        assertEquals(12, vm.exercises[0].sets[0].reps)
        assertSame(secondAfterWeight, vm.exercises[1])
    }

    @Test
    fun cycleUnit_cyclesKgLbsPlacasKg_withoutTouchingOtherExercises() {
        val vm = WorkoutViewModel(SavedStateHandle())
        vm.restoreFromDraft(
            listOf(
                sampleEntry("Press", Constants.UNIT_KG, Triple(0.0, 0, 0.0 to 0)),
                sampleEntry("Curl", Constants.UNIT_KG, Triple(0.0, 0, 0.0 to 0))
            )
        )
        val targetId = vm.exercises[0].id
        val other = vm.exercises[1]

        vm.cycleUnit(targetId)
        assertEquals(Constants.UNIT_LBS, vm.exercises[0].unit)
        assertSame(other, vm.exercises[1])

        vm.cycleUnit(targetId)
        assertEquals(Constants.UNIT_PLACAS, vm.exercises[0].unit)
        assertSame(other, vm.exercises[1])

        vm.cycleUnit(targetId)
        assertEquals(Constants.UNIT_KG, vm.exercises[0].unit)
        assertSame(other, vm.exercises[1])
    }

    @Test
    fun addSet_autoFillsLastSetValues_and_assignsUniqueId() {
        val vm = WorkoutViewModel(SavedStateHandle())
        vm.restoreFromDraft(
            listOf(sampleEntry("Sentadilla", Constants.UNIT_KG, Triple(100.0, 5, 95.0 to 5)))
        )
        val ex = vm.exercises[0]

        vm.addSet(ex.id)

        val updated = vm.exercises[0]
        assertEquals(2, updated.sets.size)
        assertEquals(100.0, updated.sets[1].weight, 0.0001)
        assertEquals(5, updated.sets[1].reps)
        assertNotEquals(updated.sets[0].id, updated.sets[1].id)
    }

    @Test
    fun removeSet_removesSingleSet_and_removesExerciseWhenLastSetDeleted() {
        val vm = WorkoutViewModel(SavedStateHandle())
        vm.restoreFromDraft(
            listOf(
                sampleEntry(
                    "Press Militar",
                    Constants.UNIT_KG,
                    Triple(40.0, 8, 0.0 to 0),
                    Triple(45.0, 6, 0.0 to 0)
                )
            )
        )
        val ex = vm.exercises[0]

        val removedAfterFirst = vm.removeSet(ex.id, ex.sets[0].id)
        assertFalse(removedAfterFirst)
        assertEquals(1, vm.exercises.size)
        assertEquals(1, vm.exercises[0].sets.size)
        assertEquals(45.0, vm.exercises[0].sets[0].weight, 0.0001)

        val remainingSetId = vm.exercises[0].sets[0].id
        val removedAfterLast = vm.removeSet(ex.id, remainingSetId)
        assertTrue(removedAfterLast)
        assertTrue(vm.exercises.isEmpty())
    }

    @Test
    fun removeExercise_and_moveExercise_handleValidAndOutOfBoundsIndices() {
        val vm = WorkoutViewModel(SavedStateHandle())
        vm.restoreFromDraft(
            listOf(
                sampleEntry("A"),
                sampleEntry("B"),
                sampleEntry("C")
            )
        )

        vm.moveExercise(0, 2)
        assertEquals(listOf("B", "C", "A"), vm.exercises.map { it.name })

        vm.moveExercise(-1, 1)
        vm.moveExercise(0, 99)
        vm.moveExercise(1, 1)
        assertEquals(listOf("B", "C", "A"), vm.exercises.map { it.name })

        vm.removeExercise(vm.exercises[1].id)
        assertEquals(listOf("B", "A"), vm.exercises.map { it.name })
    }

    @Test
    fun hasData_reflectsWhetherAnySetHasWeightOrReps() {
        val vm = WorkoutViewModel(SavedStateHandle())
        assertFalse(vm.hasData())

        vm.restoreFromDraft(listOf(sampleEntry("Press", Constants.UNIT_KG, Triple(0.0, 0, 0.0 to 0))))
        assertFalse(vm.hasData())

        val ex = vm.exercises[0]
        vm.updateSetWeight(ex.id, ex.sets[0].id, 20.0)
        assertTrue(vm.hasData())

        vm.updateSetWeight(ex.id, ex.sets[0].id, 0.0)
        assertFalse(vm.hasData())

        vm.updateSetReps(ex.id, ex.sets[0].id, 10)
        assertTrue(vm.hasData())
    }

    @Test
    fun savedStateHandle_restoresSessionMetadataWithoutExerciseList() {
        val handle = SavedStateHandle(
            mapOf(
                "session_id" to 42L,
                "timestamp" to 123456789L,
                "routine_name" to "Upper A"
            )
        )
        val vm = WorkoutViewModel(handle)

        assertEquals(42L, vm.getEditingSessionId())
        assertEquals(123456789L, vm.getSessionTimestamp())
        assertEquals("Upper A", vm.currentRoutineName)
        assertTrue(vm.exercises.isEmpty())
        assertFalse(vm.isLoaded)
    }

    @Test
    fun groupLatestSetsByExercise_normalizesNames_keepsOnlyFirstSession_and_sortsBySetOrder() {
        val sets = listOf(
            ExerciseSet(sessionId = 10L, exerciseName = "  press banca ", weight = 80.0, reps = 6, setOrder = 2),
            ExerciseSet(sessionId = 10L, exerciseName = "PRESS BANCA", weight = 75.0, reps = 8, setOrder = 1),
            ExerciseSet(sessionId = 9L, exerciseName = "Press Banca", weight = 70.0, reps = 10, setOrder = 1),
            ExerciseSet(sessionId = 20L, exerciseName = "Remo", weight = 60.0, reps = 10, setOrder = 1),
            ExerciseSet(sessionId = 21L, exerciseName = null, weight = 10.0, reps = 10, setOrder = 1)
        )

        val grouped = groupLatestSetsByExercise(sets)

        assertEquals(setOf("PRESS BANCA", "REMO"), grouped.keys)
        val bench = grouped["PRESS BANCA"].orEmpty()
        assertEquals(2, bench.size)
        assertEquals(1, bench[0].setOrder)
        assertEquals(75.0, bench[0].weight, 0.0001)
        assertEquals(2, bench[1].setOrder)
        assertEquals(80.0, bench[1].weight, 0.0001)
        assertEquals(1, grouped["REMO"]?.size)
    }
}
