package com.josegarcia.appgym.ui.workout

import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutKeyboardSupportTest {
    @Test
    fun weightFieldMovesDownSameColumnWithinExercise() {
        val counts = listOf(3, 2, 3)

        val next = findNextSameColumnTarget(counts, exerciseIndex = 0, setIndex = 0, isRepsField = false)

        assertEquals(WorkoutFieldTarget(0, 1, isRepsField = false), next)
        assertEquals(ImeAction.Next, resolveNumericFieldImeAction(counts, 0, 0, isRepsField = false))
    }

    @Test
    fun weightFieldJumpsToNextExerciseFirstSetSameColumn() {
        val counts = listOf(3, 2, 3)

        val next = findNextSameColumnTarget(counts, exerciseIndex = 0, setIndex = 2, isRepsField = false)

        assertEquals(WorkoutFieldTarget(1, 0, isRepsField = false), next)
        assertEquals(ImeAction.Next, resolveNumericFieldImeAction(counts, 0, 2, isRepsField = false))
    }

    @Test
    fun weightFieldOnLastSetOfLastExerciseReturnsNullAndDone() {
        val counts = listOf(3, 2, 3)

        val next = findNextSameColumnTarget(counts, exerciseIndex = 2, setIndex = 2, isRepsField = false)

        assertNull(next)
        assertEquals(ImeAction.Done, resolveNumericFieldImeAction(counts, 2, 2, isRepsField = false))
    }

    @Test
    fun repsFieldMovesDownSameColumnAndAcrossExercises() {
        val counts = listOf(2, 3)

        assertEquals(
            WorkoutFieldTarget(0, 1, isRepsField = true),
            findNextSameColumnTarget(counts, exerciseIndex = 0, setIndex = 0, isRepsField = true)
        )
        assertEquals(
            WorkoutFieldTarget(1, 0, isRepsField = true),
            findNextSameColumnTarget(counts, exerciseIndex = 0, setIndex = 1, isRepsField = true)
        )
        assertNull(findNextSameColumnTarget(counts, exerciseIndex = 1, setIndex = 2, isRepsField = true))
        assertEquals(ImeAction.Done, resolveNumericFieldImeAction(counts, 1, 2, isRepsField = true))
    }

    @Test
    fun skipsIntermediateExerciseWithZeroSets() {
        val counts = listOf(2, 0, 1)

        val next = findNextSameColumnTarget(counts, exerciseIndex = 0, setIndex = 1, isRepsField = false)

        assertEquals(WorkoutFieldTarget(2, 0, isRepsField = false), next)
        assertEquals(ImeAction.Next, resolveNumericFieldImeAction(counts, 0, 1, isRepsField = false))
    }

    @Test
    fun trackerListBottomPaddingIsSixteenDpWhenImeIsVisible() {
        assertEquals(16.dp, computeTrackerListBottomPadding(isImeVisible = true))
    }

    @Test
    fun trackerListBottomPaddingIsHundredDpWhenImeIsNotVisible() {
        assertEquals(100.dp, computeTrackerListBottomPadding(isImeVisible = false))
    }
}
