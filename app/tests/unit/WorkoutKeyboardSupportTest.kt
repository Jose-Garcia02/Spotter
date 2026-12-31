package com.josegarcia.appgym.ui.workout

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutKeyboardSupportTest {
    @Test
    fun weightFieldAlwaysReturnsNextOnLastSetOfLastExercise() {
        val imeAction = resolveNumericFieldImeAction(
            exerciseIndex = 2,
            exerciseCount = 3,
            setIndex = 4,
            setCount = 5,
            isRepsField = false
        )

        assertEquals(ImeAction.Next, imeAction)
    }

    @Test
    fun intermediateRepsFieldReturnsNext() {
        val imeAction = resolveNumericFieldImeAction(
            exerciseIndex = 0,
            exerciseCount = 3,
            setIndex = 1,
            setCount = 5,
            isRepsField = true
        )

        assertEquals(ImeAction.Next, imeAction)
    }

    @Test
    fun lastRepsOfNonLastExerciseReturnsNext() {
        val imeAction = resolveNumericFieldImeAction(
            exerciseIndex = 1,
            exerciseCount = 3,
            setIndex = 4,
            setCount = 5,
            isRepsField = true
        )

        assertEquals(ImeAction.Next, imeAction)
    }

    @Test
    fun lastRepsOfLastExerciseReturnsDone() {
        val imeAction = resolveNumericFieldImeAction(
            exerciseIndex = 2,
            exerciseCount = 3,
            setIndex = 4,
            setCount = 5,
            isRepsField = true
        )

        assertEquals(ImeAction.Done, imeAction)
    }

    @Test
    fun trackerListBottomPaddingIsSixteenDpWhenImeIsVisible() {
        assertEquals(16.dp, computeTrackerListBottomPadding(isImeVisible = true))
    }

    @Test
    fun trackerListBottomPaddingIsHundredDpWhenImeIsNotVisible() {
        assertEquals(100.dp, computeTrackerListBottomPadding(isImeVisible = false))
    }

    @Test
    fun nonUserInputScrollDoesNotDismissFocus() {
        var dismissFocusCalled = false
        val connection = createUserDragDismissFocusConnection {
            dismissFocusCalled = true
        }

        connection.onPreScroll(Offset(x = 0f, y = 10f), NestedScrollSource.SideEffect)

        assertFalse(dismissFocusCalled)
    }

    @Test
    fun userInputScrollAtOrBelowThresholdDoesNotDismissFocus() {
        var dismissFocusCalls = 0
        val connection = createUserDragDismissFocusConnection {
            dismissFocusCalls++
        }

        connection.onPreScroll(Offset(x = 0f, y = USER_DRAG_DISMISS_THRESHOLD_PX), NestedScrollSource.UserInput)
        connection.onPreScroll(Offset(x = 0f, y = -USER_DRAG_DISMISS_THRESHOLD_PX), NestedScrollSource.UserInput)

        assertEquals(0, dismissFocusCalls)
    }

    @Test
    fun userInputScrollAboveThresholdDismissesFocusAndReturnsZero() {
        var dismissFocusCalls = 0
        val connection = createUserDragDismissFocusConnection {
            dismissFocusCalls++
        }

        val positiveScrollResult = connection.onPreScroll(
            Offset(x = 0f, y = USER_DRAG_DISMISS_THRESHOLD_PX + 0.1f),
            NestedScrollSource.UserInput
        )
        val negativeScrollResult = connection.onPreScroll(
            Offset(x = 0f, y = -(USER_DRAG_DISMISS_THRESHOLD_PX + 0.1f)),
            NestedScrollSource.UserInput
        )

        assertEquals(2, dismissFocusCalls)
        assertTrue(positiveScrollResult == Offset.Zero)
        assertTrue(negativeScrollResult == Offset.Zero)
    }
}
