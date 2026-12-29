package com.josegarcia.appgym.ui.history

import androidx.compose.runtime.Immutable
import com.josegarcia.appgym.data.tables.ExerciseSet
import com.josegarcia.appgym.util.Constants
import com.josegarcia.appgym.util.ExerciseUtils
import java.math.BigDecimal

@Immutable
internal data class SessionSetDisplay(
    val order: Int,
    val weightText: String,
    val unitLabel: String,
    val reps: Int
)

@Immutable
internal data class SessionExerciseGroup(
    val name: String,
    val sets: List<SessionSetDisplay>
)

@Immutable
internal data class SessionDetailSummary(
    val exerciseCount: Int,
    val totalSets: Int,
    val totalReps: Int,
    val groups: List<SessionExerciseGroup>
)

internal fun formatDetailWeight(weight: Double): String {
    if (weight == 0.0) return "0"
    return BigDecimal.valueOf(weight).stripTrailingZeros().toPlainString()
}

internal fun formatDetailUnit(unit: String?): String {
    return when (ExerciseUtils.normalizeUnitForStorage(unit)) {
        Constants.UNIT_PLACAS -> "pl"
        Constants.UNIT_LBS -> "lbs"
        else -> "kg"
    }
}

internal fun buildSessionDetailSummary(sets: List<ExerciseSet>): SessionDetailSummary {
    val groups = mutableListOf<SessionExerciseGroup>()
    var currentName: String? = null
    var currentSets = mutableListOf<SessionSetDisplay>()

    fun flushGroup() {
        val name = currentName ?: return
        groups.add(SessionExerciseGroup(name = name, sets = currentSets))
    }

    for (set in sets) {
        val name = set.exerciseName?.trim().orEmpty().ifEmpty { "Ejercicio" }
        if (name != currentName) {
            flushGroup()
            currentName = name
            currentSets = mutableListOf()
        }
        currentSets.add(
            SessionSetDisplay(
                order = set.setOrder,
                weightText = formatDetailWeight(set.weight),
                unitLabel = formatDetailUnit(set.unit),
                reps = set.reps
            )
        )
    }
    flushGroup()

    return SessionDetailSummary(
        exerciseCount = groups.size,
        totalSets = sets.size,
        totalReps = sets.sumOf { it.reps },
        groups = groups
    )
}
