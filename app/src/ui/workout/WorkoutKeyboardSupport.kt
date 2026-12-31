package com.josegarcia.appgym.ui.workout

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

internal fun resolveNumericFieldImeAction(
    exerciseIndex: Int,
    exerciseCount: Int,
    setIndex: Int,
    setCount: Int,
    isRepsField: Boolean
): ImeAction {
    return if (
        isRepsField &&
        exerciseIndex == exerciseCount - 1 &&
        setIndex == setCount - 1
    ) {
        ImeAction.Done
    } else {
        ImeAction.Next
    }
}

internal const val USER_DRAG_DISMISS_THRESHOLD_PX = 24f

internal fun createUserDragDismissFocusConnection(
    onDismissFocus: () -> Unit
): NestedScrollConnection {
    return object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source == NestedScrollSource.UserInput && abs(available.y) > USER_DRAG_DISMISS_THRESHOLD_PX) {
                onDismissFocus()
            }
            return Offset.Zero
        }
    }
}

internal fun computeTrackerListBottomPadding(isImeVisible: Boolean): Dp {
    return if (isImeVisible) 16.dp else 100.dp
}
