package com.josegarcia.appgym.ui.workout

import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal data class WorkoutFieldTarget(
    val exerciseIndex: Int,
    val setIndex: Int,
    val isRepsField: Boolean
)

internal fun findNextSameColumnTarget(
    setCountsByExercise: List<Int>,
    exerciseIndex: Int,
    setIndex: Int,
    isRepsField: Boolean
): WorkoutFieldTarget? {
    if (exerciseIndex !in setCountsByExercise.indices) return null
    if (setIndex + 1 < setCountsByExercise[exerciseIndex]) {
        return WorkoutFieldTarget(exerciseIndex, setIndex + 1, isRepsField)
    }
    for (nextExercise in (exerciseIndex + 1) until setCountsByExercise.size) {
        if (setCountsByExercise[nextExercise] > 0) {
            return WorkoutFieldTarget(nextExercise, 0, isRepsField)
        }
    }
    return null
}

internal fun resolveNumericFieldImeAction(
    setCountsByExercise: List<Int>,
    exerciseIndex: Int,
    setIndex: Int,
    isRepsField: Boolean
): ImeAction {
    return if (
        findNextSameColumnTarget(setCountsByExercise, exerciseIndex, setIndex, isRepsField) != null
    ) {
        ImeAction.Next
    } else {
        ImeAction.Done
    }
}

internal fun computeTrackerListBottomPadding(isImeVisible: Boolean): Dp {
    return if (isImeVisible) 16.dp else 100.dp
}
